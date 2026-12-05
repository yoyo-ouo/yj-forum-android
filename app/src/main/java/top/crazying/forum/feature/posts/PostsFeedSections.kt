package top.crazying.forum.feature.posts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjGuildLogo
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.guildLogoUrl
import top.crazying.forum.data.remote.dto.GuildItemDto
import top.crazying.forum.data.remote.dto.PostItemDto

// ---------- 推荐 ----------

internal fun LazyListScope.recommendedSection(
    state: PostsState,
    onMore: (PostItemDto) -> Unit,
    onRetry: () -> Unit,
) {
    val posts = state.recommendedPosts
    when {
        posts.isEmpty() && state.recommendedError != null -> item(key = "recommended-error") {
            ErrorBlock(message = state.recommendedError ?: "加载失败", onRetry = onRetry)
        }

        posts.isEmpty() && !state.recommendedLoaded -> item(key = "recommended-loading") {
            LoadingBlock()
        }

        posts.isEmpty() -> item(key = "recommended-empty") {
            EmptyBlock(text = "还没有帖子", onRetry = onRetry)
        }

        else -> {
            items(posts, key = { "recommended-${it.id}" }) { post ->
                PostCard(
                    post = post,
                    showGuildTag = true,
                    onMoreClick = onMore,
                    modifier = Modifier.padding(horizontal = YjSpacing.lg),
                )
            }
            if (state.recommendedExhausted) {
                item(key = "recommended-end") { ListFooterText("没有更多了") }
            } else if (state.recommendedLoadingMore) {
                item(key = "recommended-more-loading") { LoadingRow() }
            }
        }
    }
}

// ---------- 会馆 ----------

internal fun LazyListScope.guildsSection(
    state: PostsState,
    onMore: (PostItemDto) -> Unit,
    onRetry: () -> Unit,
    onRetryGuild: (String) -> Unit,
    onLoadMoreGuild: (String) -> Unit,
) {
    val sections = state.guildSections
    if (sections.isEmpty()) {
        when {
            state.guildsError != null -> item(key = "guilds-error") {
                ErrorBlock(message = state.guildsError ?: "加载失败", onRetry = onRetry)
            }

            !state.guildsLoaded -> item(key = "guilds-loading") { LoadingBlock() }

            else -> item(key = "guilds-empty") {
                EmptyBlock(text = "还没有会馆", onRetry = onRetry)
            }
        }
        return
    }

    sections.forEach { section ->
        val slug = section.guild.slug
        val sectionError = section.error
        item(key = "guild-header-$slug") { GuildSectionHeader(section.guild) }
        when {
            section.loading && section.posts.isEmpty() -> item(key = "guild-loading-$slug") {
                GuildSectionLoading()
            }

            sectionError != null && section.posts.isEmpty() -> item(key = "guild-error-$slug") {
                GuildSectionError(
                    message = sectionError,
                    onRetry = { onRetryGuild(slug) },
                )
            }

            section.posts.isEmpty() -> item(key = "guild-empty-$slug") {
                ListFooterText("这个会馆还没有帖子")
            }

            else -> {
                items(section.posts, key = { "guild-$slug-post-${it.id}" }) { post ->
                    PostCard(
                        post = post,
                        // 已在会馆分区内，不再重复会馆 tag。
                        showGuildTag = false,
                        onMoreClick = onMore,
                        modifier = Modifier.padding(horizontal = YjSpacing.lg),
                    )
                }
                item(key = "guild-footer-$slug") {
                    GuildSectionFooter(
                        hasMore = section.hasMore,
                        loading = section.loadingMore,
                        onLoadMore = { onLoadMoreGuild(slug) },
                    )
                }
            }
        }
    }
}

// ---------- 期刊 ----------

internal fun LazyListScope.journalsSection(
    state: PostsState,
    onOpenJournal: (Long) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val issues = state.journalIssues
    when {
        issues.isEmpty() && state.journalsError != null -> item(key = "journals-error") {
            ErrorBlock(message = state.journalsError ?: "加载失败", onRetry = onRetry)
        }

        issues.isEmpty() && !state.journalsLoaded -> item(key = "journals-loading") {
            LoadingBlock()
        }

        issues.isEmpty() -> item(key = "journals-empty") {
            EmptyBlock(text = "妖精论坛报还在筹备中", onRetry = onRetry)
        }

        else -> {
            items(issues, key = { "journal-${it.id}" }) { issue ->
                JournalIssueCard(
                    issue = issue,
                    onClick = { onOpenJournal(issue.id) },
                    modifier = Modifier.padding(horizontal = YjSpacing.lg),
                )
            }
            item(key = "journals-footer") {
                LoadMoreButton(
                    text = if (state.journalsHasMore) "加载更早期刊" else "没有更多",
                    loading = state.journalsLoadingMore,
                    enabled = state.journalsHasMore,
                    onClick = onLoadMore,
                )
            }
        }
    }
}

// ---------- 文章 ----------

internal fun LazyListScope.articlesSection(
    state: PostsState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val articles = state.articles
    when {
        articles.isEmpty() && state.articlesError != null -> item(key = "articles-error") {
            ErrorBlock(message = state.articlesError ?: "加载失败", onRetry = onRetry)
        }

        articles.isEmpty() && !state.articlesLoaded -> item(key = "articles-loading") {
            LoadingBlock()
        }

        articles.isEmpty() -> item(key = "articles-empty") {
            EmptyBlock(text = "还没有文章", onRetry = onRetry)
        }

        else -> {
            items(articles, key = { "article-${it.id}" }) { article ->
                ArticleCard(
                    article = article,
                    modifier = Modifier.padding(horizontal = YjSpacing.lg),
                )
            }
            item(key = "articles-footer") {
                LoadMoreButton(
                    text = if (state.articlesHasMore) "加载更多" else "没有更多",
                    loading = state.articlesLoadingMore,
                    enabled = state.articlesHasMore,
                    onClick = onLoadMore,
                )
            }
        }
    }
}

// ---------- 通用块 ----------

@Composable
private fun LoadingBlock() {
    Box(
        modifier = Modifier.fillMaxWidth().height(180.dp),
        contentAlignment = Alignment.Center,
    ) {
        YjSpinner(size = 26.dp, contentDescription = "加载中")
    }
}

@Composable
private fun LoadingRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjSpinner(size = 18.dp, strokeWidth = 2.dp)
        Spacer(Modifier.width(8.dp))
        YjText(
            text = "加载中",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ListFooterText(text: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = text,
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ErrorBlock(message: String, onRetry: () -> Unit) {
    YjEmpty(
        text = message,
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg),
        action = {
            YjButton(
                text = "重试",
                onClick = onRetry,
                variant = YjButtonVariant.Secondary,
            )
        },
    )
}

@Composable
private fun EmptyBlock(text: String, onRetry: () -> Unit) {
    YjEmpty(
        text = text,
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg),
        action = {
            YjButton(
                text = "重试",
                onClick = onRetry,
                variant = YjButtonVariant.Secondary,
            )
        },
    )
}

@Composable
private fun LoadMoreButton(
    text: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        YjButton(
            text = text,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled && !loading,
            loading = loading,
            variant = YjButtonVariant.Secondary,
        )
    }
}

// ---------- 会馆区块 ----------

@Composable
private fun GuildSectionHeader(guild: GuildItemDto) {
    val colors = YjDesign.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        YjGuildLogo(
            url = guildLogoUrl(guild.logoFileId, guild.hasLogo),
            name = guild.name,
            colorHex = guild.themeColor,
            size = 48.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            YjText(
                text = guild.name,
                style = YjDesign.typography.subtitle,
                color = colors.textPrimary,
                maxLines = 1,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                YjText(
                    text = "馆长",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
                YjText(
                    text = guild.leader?.name ?: "虚位以待",
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GuildSectionLoading() {
    Box(
        modifier = Modifier.fillMaxWidth().height(72.dp),
        contentAlignment = Alignment.Center,
    ) {
        YjSpinner(size = 20.dp, strokeWidth = 2.2.dp, contentDescription = "加载中")
    }
}

@Composable
private fun GuildSectionError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        YjText(
            text = message,
            modifier = Modifier.fillMaxWidth(),
            style = YjDesign.typography.caption,
            color = YjDesign.colors.danger,
            textAlign = TextAlign.Center,
        )
        YjTextButton(text = "重试", onClick = onRetry, color = YjDesign.colors.primary)
    }
}

@Composable
private fun GuildSectionFooter(hasMore: Boolean, loading: Boolean, onLoadMore: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        YjButton(
            text = if (hasMore) "加载更多" else "没有更多",
            onClick = onLoadMore,
            modifier = Modifier.fillMaxWidth(),
            enabled = hasMore && !loading,
            loading = loading,
            variant = YjButtonVariant.Secondary,
        )
    }
}
