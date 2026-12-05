package top.crazying.forum.feature.posts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.di.AppContainer

private const val ReportDetailLimit = 500

/** 举报帖子：6 个原因单选 + 最多 500 字的补充说明。 */
@Composable
fun ReportScreen(
    container: AppContainer,
    postId: String,
    onBack: () -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    var reason by rememberSaveable { mutableStateOf(ReportReason.Spam) }
    var detail by rememberSaveable { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "举报帖子",
            leading = {
                YjIconButton(
                    type = YjIconType.Back,
                    onClick = onBack,
                    contentDescription = "返回",
                )
            },
            showDivider = true,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.md),
            verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            YjText(
                text = "举报原因",
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = 3.dp),
            )
            ReportReason.entries.forEach { item ->
                ReportReasonRow(
                    reason = item,
                    selected = item == reason,
                    onSelect = { reason = item },
                )
            }
            Spacer(Modifier.height(YjSpacing.sm))
            YjTextField(
                value = detail,
                onValueChange = { detail = it.takeCodePoints(ReportDetailLimit) },
                label = "补充说明（可选）",
                placeholder = "补充一些细节，方便管理员判断",
                singleLine = false,
                minLines = 4,
                maxLines = 6,
                counter = "${detail.codePointLength()}/$ReportDetailLimit",
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.md),
        ) {
            YjButton(
                text = "提交举报",
                onClick = {
                    if (!submitting) {
                        submitting = true
                        scope.launch {
                            try {
                                container.contentRepository.reportPost(
                                    id = postId,
                                    reason = reason.code,
                                    detail = detail.trim(),
                                )
                                container.toast.success("举报成功，感谢反馈！")
                                onBack()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                // 服务端会给出「不能举报自己的帖子」等具体文案。
                                container.toast.error(error.userMessage())
                            } finally {
                                submitting = false
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !submitting,
                loading = submitting,
            )
        }
    }
}

@Composable
private fun ReportReasonRow(
    reason: ReportReason,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(YjDesign.shapes.cardSmall)
            .background(if (selected) colors.primarySoft else colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    color = if (selected) colors.primary else colors.textTertiary,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                )
            }
        }
        YjText(
            text = reason.label,
            style = YjDesign.typography.body,
            color = if (selected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
        )
    }
}

/** 按码点计数，与服务端 / Web 端对 500 字的定义保持一致。 */
private fun String.codePointLength(): Int = codePointCount(0, length)

private fun String.takeCodePoints(max: Int): String {
    if (codePointCount(0, length) <= max) return this
    return substring(0, offsetByCodePoints(0, max))
}
