package top.crazying.forum.feature.guilds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.CancellationException
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.GuildIntroResponse
import top.crazying.forum.data.remote.dto.GuildIntroSummaryDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.newspaper.RichText

/** 会馆简介：封面 / 主题色 hero、成立时间与统计、管理端 HTML 正文。 */
@Composable
fun GuildIntroScreen(
    container: AppContainer,
    slug: String,
    onBack: () -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.feedRepository
    var response by remember(slug) { mutableStateOf<GuildIntroResponse?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var error by remember(slug) { mutableStateOf<String?>(null) }
    var reloadKey by remember(slug) { mutableIntStateOf(0) }

    LaunchedEffect(slug, reloadKey) {
        loading = true
        error = null
        try {
            response = repository.guildIntro(slug)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = guildErrorMessage(e)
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
            title = "会馆简介",
            leading = { GuildBackButton(onBack) },
        )
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val guild = response?.guild
            when {
                guild != null -> GuildIntroBody(
                    guild = guild,
                    content = response?.content.orEmpty(),
                    contentRepository = container.contentRepository,
                    modifier = Modifier.fillMaxSize(),
                )

                loading -> GuildLoading()

                error != null -> GuildError(
                    message = error ?: "会馆介绍暂时无法加载",
                    onRetry = { reloadKey += 1 },
                )

                else -> GuildError(
                    message = "这个会馆不存在或已被解散",
                    onRetry = { reloadKey += 1 },
                )
            }
        }
    }
}

@Composable
private fun GuildIntroBody(
    guild: GuildIntroSummaryDto,
    content: String,
    contentRepository: ContentRepository,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = YjSpacing.xxxl),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        item(key = "hero") {
            GuildIntroHero(
                name = guild.name,
                intro = guild.intro,
                coverFileId = guild.coverFileId,
                themeColor = guild.themeColor,
            )
        }
        item(key = "meta") {
            GuildIntroMeta(
                createdAt = guild.createdAt,
                memberCount = guild.memberCount,
                categoryCount = guild.categoryCount,
                modifier = Modifier.padding(horizontal = YjSpacing.lg),
            )
        }
        item(key = "content") {
            YjCard(modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg)) {
                YjSectionTitle(text = "会馆介绍")
                if (content.isBlank()) {
                    YjText(
                        text = "这个会馆还没有填写介绍～",
                        style = YjDesign.typography.body,
                        color = YjDesign.colors.textTertiary,
                    )
                } else {
                    RichText(html = content, contentRepository = contentRepository)
                }
            }
        }
    }
}

/** 封面（可选）+ 主题色信息块；扁平色块，不用渐变。 */
@Composable
private fun GuildIntroHero(
    name: String,
    intro: String,
    coverFileId: String,
    themeColor: String,
) {
    val colors = YjDesign.colors
    val theme = remember(themeColor) { parseHexColor(themeColor) }
    val onHero = if (theme.luminance() > 0.5f) Color(0xFF16211F) else Color.White
    val coverUrl = remember(coverFileId) { resolveMediaUrl(coverFileId) }
    var coverFailed by remember(coverUrl) { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        if (coverUrl != null && !coverFailed) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(colors.surfaceAlt),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "${name.ifBlank { "会馆" }} 封面",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onError = { coverFailed = true },
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme)
                .padding(horizontal = YjSpacing.xl, vertical = YjSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            YjText(
                text = "会 馆 介 绍",
                style = YjDesign.typography.label.copy(letterSpacing = 2.sp),
                color = onHero.copy(alpha = 0.72f),
                maxLines = 1,
            )
            YjText(
                text = name.ifBlank { "会馆" },
                style = YjDesign.typography.headline,
                color = onHero,
            )
            YjText(
                text = intro.ifBlank { "这个会馆还没有一句话简介～" },
                style = YjDesign.typography.body,
                color = onHero.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun GuildIntroMeta(
    createdAt: String?,
    memberCount: Int,
    categoryCount: Int,
    modifier: Modifier = Modifier,
) {
    val colors = YjDesign.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .padding(vertical = YjSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IntroMetaCell(
            label = "成立时间",
            value = formatDate(createdAt),
            modifier = Modifier.weight(1f),
        )
        Spacer(
            Modifier
                .width(1.dp)
                .height(30.dp)
                .background(colors.divider),
        )
        IntroMetaCell(
            label = "成员",
            value = "$memberCount 人",
            modifier = Modifier.weight(1f),
        )
        Spacer(
            Modifier
                .width(1.dp)
                .height(30.dp)
                .background(colors.divider),
        )
        IntroMetaCell(
            label = "分类",
            value = "$categoryCount 个",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun IntroMetaCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = YjDesign.colors
    Column(
        modifier = modifier.padding(horizontal = YjSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        YjText(
            text = value,
            style = YjDesign.typography.subtitle,
            color = colors.textPrimary,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        YjText(
            text = label,
            style = YjDesign.typography.label,
            color = colors.textTertiary,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}
