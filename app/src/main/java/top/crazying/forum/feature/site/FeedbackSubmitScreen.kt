package top.crazying.forum.feature.site

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.data.remote.dto.ReportBugRequest
import top.crazying.forum.di.AppContainer

private const val FEEDBACK_TITLE_MAX = 200
private const val FEEDBACK_DETAIL_MAX = 5000
private const val FEEDBACK_STEPS_MAX = 3000
private const val FEEDBACK_CONTACT_MAX = 200

/** 提交反馈：标题/详情/步骤/联系方式，提交前取 APP 零 PoW grant。 */
@Composable
fun FeedbackSubmitScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.siteRepository
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }

    fun submit() {
        if (submitting) return
        val cleanTitle = title.trim()
        val cleanDetail = detail.trim()
        val cleanSteps = steps.trim()
        val cleanContact = contact.trim()
        if (cleanTitle.isEmpty()) {
            container.toast.warning("请填写标题")
            return
        }
        if (siteCodePointCount(cleanTitle) > FEEDBACK_TITLE_MAX) {
            container.toast.error("标题不能超过 $FEEDBACK_TITLE_MAX 字")
            return
        }
        if (cleanDetail.isEmpty()) {
            container.toast.warning("请填写详细描述")
            return
        }
        if (siteCodePointCount(cleanDetail) > FEEDBACK_DETAIL_MAX) {
            container.toast.error("详细描述不能超过 $FEEDBACK_DETAIL_MAX 字")
            return
        }
        if (siteCodePointCount(cleanSteps) > FEEDBACK_STEPS_MAX) {
            container.toast.error("复现步骤不能超过 $FEEDBACK_STEPS_MAX 字")
            return
        }
        if (siteCodePointCount(cleanContact) > FEEDBACK_CONTACT_MAX) {
            container.toast.error("联系方式不能超过 $FEEDBACK_CONTACT_MAX 字")
            return
        }
        submitting = true
        scope.launch {
            try {
                val grant = container.captcha.grantOrNull()
                repository.reportBug(
                    ReportBugRequest(
                        title = cleanTitle,
                        detail = cleanDetail,
                        steps = cleanSteps,
                        contact = cleanContact,
                        grant = grant,
                    ),
                )
                container.toast.success("提交成功，感谢反馈！")
                onSubmitted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is ApiException && e.isCaptchaRequired) container.captcha.invalidate()
                container.toast.error(e.message?.takeIf { it.isNotBlank() } ?: "提交失败，请稍后重试")
            } finally {
                submitting = false
            }
        }
    }

    SiteScaffold(title = "提交反馈", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = YjSpacing.lg)
                .padding(top = YjSpacing.sm, bottom = YjSpacing.xxxl),
            verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
        ) {
            YjText(
                text = "无需登录也可提交，展示不会披露您的身份。",
                style = YjDesign.typography.caption,
                color = colors.textSecondary,
            )
            YjCard(modifier = Modifier.fillMaxWidth()) {
                YjTextField(
                    value = title,
                    onValueChange = { title = it.take(FEEDBACK_TITLE_MAX) },
                    label = "标题",
                    placeholder = "一句话描述问题或建议",
                    singleLine = true,
                    enabled = !submitting,
                    counter = "${siteCodePointCount(title.trim())}/$FEEDBACK_TITLE_MAX",
                )
                YjTextField(
                    value = detail,
                    onValueChange = { detail = it.take(FEEDBACK_DETAIL_MAX) },
                    label = "详细描述",
                    placeholder = "请尽量描述清楚：你期望的结果与实际发生的情况",
                    singleLine = false,
                    minLines = 5,
                    maxLines = 10,
                    enabled = !submitting,
                    counter = "${siteCodePointCount(detail.trim())}/$FEEDBACK_DETAIL_MAX",
                )
                YjTextField(
                    value = steps,
                    onValueChange = { steps = it.take(FEEDBACK_STEPS_MAX) },
                    label = "复现步骤（选填）",
                    placeholder = "例如：1. 打开首页；2. 点击……；3. 出现……",
                    singleLine = false,
                    minLines = 3,
                    maxLines = 8,
                    enabled = !submitting,
                    counter = "${siteCodePointCount(steps.trim())}/$FEEDBACK_STEPS_MAX",
                )
                YjTextField(
                    value = contact,
                    onValueChange = { contact = it.take(FEEDBACK_CONTACT_MAX) },
                    label = "联系方式（选填，仅管理员可见）",
                    placeholder = "邮箱 / QQ 等，便于必要时与你联系",
                    singleLine = true,
                    enabled = !submitting,
                    counter = "${siteCodePointCount(contact.trim())}/$FEEDBACK_CONTACT_MAX",
                )
            }
            YjButton(
                text = "提交反馈",
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !submitting && title.isNotBlank() && detail.isNotBlank(),
                loading = submitting,
            )
            YjText(
                text = "提交后可在反馈中心查看处理进度。",
                style = YjDesign.typography.label,
                color = colors.textTertiary,
            )
        }
    }
}
