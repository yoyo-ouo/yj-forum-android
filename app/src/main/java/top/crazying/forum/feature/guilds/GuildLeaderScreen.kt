package top.crazying.forum.feature.guilds

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.GuildLeaderInfoDto
import top.crazying.forum.data.remote.dto.GuildLeaderResponse
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.newspaper.RichText

/** 会馆长：主题色资料头 + 寄语 + 管理端 HTML 介绍，点击头像/按钮进入个人主页。 */
@Composable
fun GuildLeaderScreen(
    container: AppContainer,
    slug: String,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.feedRepository
    var response by remember(slug) { mutableStateOf<GuildLeaderResponse?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var error by remember(slug) { mutableStateOf<String?>(null) }
    var reloadKey by remember(slug) { mutableIntStateOf(0) }

    LaunchedEffect(slug, reloadKey) {
        loading = true
        error = null
        try {
            response = repository.guildLeader(slug)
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
            title = "会馆长",
            leading = { GuildBackButton(onBack) },
        )
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val leader = response?.leader
            when {
                leader != null -> GuildLeaderBody(
                    guildName = response?.guild?.name.orEmpty(),
                    themeColor = response?.guild?.themeColor.orEmpty(),
                    leader = leader,
                    leaderBio = response?.leaderBio.orEmpty().ifBlank { leader.bio },
                    content = response?.content.orEmpty(),
                    contentRepository = container.contentRepository,
                    onOpenUser = onOpenUser,
                    modifier = Modifier.fillMaxSize(),
                )

                loading -> GuildLoading()

                error != null -> GuildError(
                    message = error ?: "馆长介绍暂时无法加载",
                    onRetry = { reloadKey += 1 },
                )

                else -> Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    YjEmpty(
                        text = "馆长虚位以待",
                        modifier = Modifier.fillMaxWidth(),
                        action = { YjButton(text = "重试", onClick = { reloadKey += 1 }) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GuildLeaderBody(
    guildName: String,
    themeColor: String,
    leader: GuildLeaderInfoDto,
    leaderBio: String,
    content: String,
    contentRepository: ContentRepository,
    onOpenUser: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = YjDesign.colors
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = YjSpacing.xxxl),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        GuildLeaderHero(
            guildName = guildName,
            themeColor = themeColor,
            leader = leader,
            onOpenUser = onOpenUser,
        )
        YjCard(modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg)) {
            YjSectionTitle(text = "馆长寄语")
            if (leaderBio.isBlank()) {
                YjText(
                    text = "馆长还没有留下寄语～",
                    style = YjDesign.typography.body,
                    color = colors.textTertiary,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(YjDesign.shapes.cardSmall)
                        .background(colors.surfaceAlt)
                        .drawBehind {
                            drawRect(
                                color = colors.primary.copy(alpha = 0.55f),
                                size = Size(3.dp.toPx(), size.height),
                            )
                        }
                        .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                ) {
                    YjText(
                        text = leaderBio,
                        style = YjDesign.typography.body,
                        color = colors.textSecondary,
                    )
                }
            }
        }
        YjCard(modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg)) {
            YjSectionTitle(text = "馆长介绍")
            if (content.isBlank()) {
                YjText(
                    text = "馆长还没有填写介绍～",
                    style = YjDesign.typography.body,
                    color = colors.textTertiary,
                )
            } else {
                RichText(html = content, contentRepository = contentRepository)
            }
        }
        YjButton(
            text = "访问完整个人主页",
            onClick = { onOpenUser(leader.id) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg),
            variant = YjButtonVariant.Secondary,
        )
    }
}

@Composable
private fun GuildLeaderHero(
    guildName: String,
    themeColor: String,
    leader: GuildLeaderInfoDto,
    onOpenUser: (String) -> Unit,
) {
    val theme = remember(themeColor) { parseHexColor(themeColor) }
    val onHero = if (theme.luminance() > 0.5f) Color(0xFF16211F) else Color.White
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme)
            .padding(horizontal = YjSpacing.xl, vertical = YjSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        YjText(
            text = guildName.ifBlank { "会 馆 长" },
            style = YjDesign.typography.label,
            color = onHero.copy(alpha = 0.72f),
            maxLines = 1,
        )
        Spacer(Modifier.height(YjSpacing.xs))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "查看馆长主页",
                ) { onOpenUser(leader.id) },
        ) {
            YjAvatar(
                url = resolveMediaUrl(leader.avatar),
                name = leader.name,
                size = 80.dp,
                background = onHero.copy(alpha = 0.18f),
            )
        }
        YjText(
            text = leader.name.ifBlank { "匿名馆长" },
            style = YjDesign.typography.headline,
            color = onHero,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            if (leader.title.isNotBlank()) {
                YjChip(
                    text = leader.title,
                    background = onHero.copy(alpha = 0.18f),
                    contentColor = onHero,
                )
            }
            YjChip(
                text = "馆长",
                background = onHero.copy(alpha = 0.18f),
                contentColor = onHero,
            )
        }
        YjText(
            text = leader.intro.ifBlank { "这位馆长很低调～" },
            style = YjDesign.typography.body,
            color = onHero.copy(alpha = 0.9f),
        )
    }
}
