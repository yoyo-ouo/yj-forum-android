package top.crazying.forum.feature.site

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import top.crazying.forum.core.ui.components.YjDivider
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.data.remote.dto.GuideNodeDto
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.newspaper.RichText

/** 指南详情：标题 + 更新时间 + HTML 正文。 */
@Composable
fun GuideDetailScreen(
    container: AppContainer,
    guideId: String,
    onBack: () -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.siteRepository
    var node by remember(guideId) { mutableStateOf<GuideNodeDto?>(null) }
    var loading by remember(guideId) { mutableStateOf(true) }
    var error by remember(guideId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(guideId) { mutableIntStateOf(0) }

    LaunchedEffect(guideId, reloadKey) {
        loading = true
        error = null
        try {
            node = repository.guideDetail(guideId).data?.node
            if (node == null) error = "指南不存在或已下架"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = siteErrorMessage(e)
            node = null
        } finally {
            loading = false
        }
    }

    SiteScaffold(title = "指南", onBack = onBack) {
        val content = node
        when {
            loading && content == null -> SiteLoading(text = "指南加载中")

            content == null -> SiteErrorState(
                message = error ?: "指南不存在",
                onRetry = { reloadKey += 1 },
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = YjSpacing.xl)
                    .padding(top = YjSpacing.md, bottom = YjSpacing.xxxl),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                YjText(
                    text = content.title.ifBlank { "未命名指南" },
                    style = YjDesign.typography.title,
                    color = colors.textPrimary,
                )
                if (!content.updatedAt.isNullOrBlank()) {
                    YjText(
                        text = "更新于 ${formatDate(content.updatedAt)}",
                        style = YjDesign.typography.caption,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
                YjDivider()
                if (content.content.isBlank()) {
                    YjText(
                        text = "这篇指南还没有正文",
                        style = YjDesign.typography.body,
                        color = colors.textTertiary,
                    )
                } else if (content.contentFormat.equals("markdown", ignoreCase = true)) {
                    RichText(
                        html = top.crazying.forum.core.util.markdownToHtml(content.content),
                        contentRepository = container.contentRepository,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    RichText(
                        html = content.content,
                        contentRepository = container.contentRepository,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
