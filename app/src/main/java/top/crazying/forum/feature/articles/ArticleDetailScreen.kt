package top.crazying.forum.feature.articles

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjDivider
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.ArticleDetailResponse
import top.crazying.forum.data.remote.dto.ArticleDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.newspaper.RichText

private fun Throwable.articleDetailErrorMessage(): String =
    message?.takeIf { it.isNotBlank() } ?: "加载失败，请稍后重试"

/** 文章详情：标题 / 会馆 / 作者 / 时间 / 浏览 / 参与人 + 富文本正文。 */
@Composable
fun ArticleDetailScreen(
    container: AppContainer,
    articleId: String,
    onBack: () -> Unit,
    onOpenGuild: (String) -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.feedRepository
    var response by remember(articleId) { mutableStateOf<ArticleDetailResponse?>(null) }
    var loading by remember(articleId) { mutableStateOf(true) }
    var error by remember(articleId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(articleId) { mutableIntStateOf(0) }

    LaunchedEffect(articleId, reloadKey) {
        loading = true
        error = null
        try {
            response = repository.articleDetail(articleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.articleDetailErrorMessage()
            response = null
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        YjTopBar(
            title = "文章",
            leading = {
                YjIconButton(
                    type = YjIconType.Back,
                    onClick = onBack,
                    contentDescription = "返回",
                )
            },
        )
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val article = response?.article
            when {
                article != null -> ArticleDetailBody(
                    article = article,
                    contentRepository = container.contentRepository,
                    onOpenGuild = onOpenGuild,
                    onOpenUser = onOpenUser,
                    modifier = Modifier.fillMaxSize(),
                )

                loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    YjSpinner(size = 28.dp, contentDescription = "文章加载中")
                }

                error != null -> ArticleErrorState(
                    message = error ?: "文章不存在或已删除",
                    onRetry = { reloadKey += 1 },
                )

                else -> ArticleErrorState(
                    message = "文章不存在或已删除",
                    onRetry = { reloadKey += 1 },
                )
            }
        }
    }
}

@Composable
private fun ArticleDetailBody(
    article: ArticleDto,
    contentRepository: ContentRepository,
    onOpenGuild: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = YjDesign.colors
    val authorId = article.author?.id?.takeIf { it.isNotBlank() } ?: article.authorUserId.orEmpty()
    val authorName = article.author?.name?.takeIf { it.isNotBlank() } ?: "匿名"
    val authorAvatar = article.author?.avatar.orEmpty()

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = YjSpacing.xxxl),
    ) {
        item(key = "article-head") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = YjSpacing.xl, vertical = YjSpacing.md),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                YjText(
                    text = article.title.ifBlank { "无标题文章" },
                    style = YjDesign.typography.title,
                    color = colors.textPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                ) {
                    if (article.guildName.isNotBlank() && article.guildSlug.isNotBlank()) {
                        ArticleGuildTag(
                            name = article.guildName,
                            colorHex = article.guildThemeColor,
                            onClick = { onOpenGuild(article.guildSlug) },
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(YjDesign.shapes.pill)
                            .background(colors.surfaceAlt)
                            .clickable(
                                enabled = authorId.isNotBlank(),
                                role = Role.Button,
                                onClickLabel = "查看作者主页",
                            ) { if (authorId.isNotBlank()) onOpenUser(authorId) }
                            .padding(start = 4.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        YjAvatar(
                            url = resolveMediaUrl(authorAvatar),
                            name = authorName,
                            size = 20.dp,
                        )
                        YjText(
                            text = authorName,
                            style = YjDesign.typography.label,
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
                ) {
                    ArticleMeta(icon = YjIconType.Eye, text = "${formatCount(article.views)} 阅读")
                    ArticleMeta(icon = YjIconType.Clock, text = "创建 ${formatDate(article.createdAt)}")
                    if (!article.updatedAt.isNullOrBlank() && article.updatedAt != article.createdAt) {
                        ArticleMeta(icon = YjIconType.Edit, text = "更新 ${formatDate(article.updatedAt)}")
                    }
                }
            }
        }

        if (article.participants.isNotEmpty()) {
            item(key = "participants") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = YjSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(YjSpacing.xs),
                ) {
                    YjText(
                        text = "参与撰写",
                        style = YjDesign.typography.label,
                        color = colors.textTertiary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = YjSpacing.xl),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = YjSpacing.xl),
                        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        article.participants.forEach { participant ->
                            Row(
                                modifier = Modifier
                                    .clip(YjDesign.shapes.pill)
                                    .background(colors.surfaceAlt)
                                    .clickable(
                                        enabled = participant.userId.isNotBlank(),
                                        role = Role.Button,
                                        onClickLabel = "查看参与者主页",
                                    ) {
                                        if (participant.userId.isNotBlank()) onOpenUser(participant.userId)
                                    }
                                    .padding(start = 3.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                YjAvatar(
                                    url = resolveMediaUrl(participant.avatar),
                                    name = participant.userName,
                                    size = 20.dp,
                                )
                                YjText(
                                    text = participant.userName.ifBlank { "匿名" },
                                    style = YjDesign.typography.label,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "article-content") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = YjSpacing.xl, vertical = YjSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                YjDivider()
                Spacer(Modifier.height(YjSpacing.xs))
                if (article.contentFormat.equals("markdown", ignoreCase = true)) {
                    YjText(
                        text = article.content,
                        style = YjDesign.typography.body.copy(lineHeight = 28.sp),
                        color = colors.textPrimary,
                    )
                } else {
                    RichText(html = article.content, contentRepository = contentRepository)
                }
                if (article.content.isBlank()) {
                    YjText(
                        text = "这篇文章还没有正文",
                        style = YjDesign.typography.body,
                        color = colors.textTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ArticleGuildTag(
    name: String,
    colorHex: String,
    onClick: () -> Unit,
) {
    val color = remember(colorHex) { parseHexColor(colorHex) }
    Row(
        modifier = Modifier
            .clip(YjDesign.shapes.pill)
            .background(color.copy(alpha = 0.16f))
            .clickable(
                role = Role.Button,
                onClickLabel = "进入会馆",
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        YjIcon(type = YjIconType.Guild, size = 13.dp, color = color)
        YjText(
            text = name,
            style = YjDesign.typography.label,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun ArticleMeta(icon: YjIconType, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        YjIcon(type = icon, size = 13.dp, color = YjDesign.colors.textTertiary)
        YjText(
            text = text,
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ArticleErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(YjSpacing.xxl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        YjText(
            text = message,
            style = YjDesign.typography.body,
            color = YjDesign.colors.danger,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(YjSpacing.lg))
        YjButton(text = "重试", onClick = onRetry)
    }
}
