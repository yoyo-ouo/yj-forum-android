package top.crazying.forum.feature.newspaper

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jsoup.Jsoup
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjConfirmDialog
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.data.remote.dto.CreateSubmissionRequest
import top.crazying.forum.data.remote.dto.NewspaperSubmissionDto
import top.crazying.forum.di.AppContainer
import java.util.UUID

private val DefaultNewspaperCategories = listOf("随笔", "考据", "同人", "会馆记事", "其他")

private const val SUBMISSION_TITLE_MAX = 80
private const val SUBMISSION_TEXT_MAX = 20000

private fun Throwable.submissionErrorMessage(): String =
    message?.takeIf { it.isNotBlank() } ?: "提交失败，请稍后重试"

private fun newSubmissionToken(): String = UUID.randomUUID().toString().replace("-", "")

private fun submissionCodePointCount(text: String): Int = text.codePointCount(0, text.length)

/** 投稿正文是纯文本：转义 HTML 后按空行分段，段内换行用 <br>。 */
private fun escapeHtmlText(raw: String): String = buildString(raw.length + 16) {
    for (ch in raw) {
        when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            else -> append(ch)
        }
    }
}

private fun plainTextToHtml(text: String): String {
    val normalized = text.replace("\r\n", "\n").replace('\r', '\n').trim()
    if (normalized.isBlank()) return ""
    return normalized
        .split(Regex("\n{2,}"))
        .map { block -> block.trim('\n') }
        .filter { it.isNotBlank() }
        .joinToString(separator = "") { block ->
            "<p>" + block.split('\n').joinToString(separator = "<br>") { escapeHtmlText(it) } + "</p>"
        }
}

/** 编辑稿件时把 HTML 还原成可编辑纯文本（图片/引用等富内容在移动端只保留文字）。 */
private fun htmlToPlainText(html: String): String {
    if (html.isBlank()) return ""
    return try {
        val document = Jsoup.parse(html)
        document.select("br").append("\\n")
        document.select("p,div,li,h1,h2,h3,h4,h5,h6,blockquote,pre,figure,figcaption").prepend("\\n\\n")
        document.body().wholeText().replace("\\n", "\n").trim()
    } catch (_: Exception) {
        html
    }
}

private fun journalStatusLabel(status: Int): String = when (status) {
    0 -> "待审"
    1 -> "已通过"
    2 -> "未通过"
    3 -> "已撤回"
    else -> "状态 $status"
}

private fun journalEditable(status: Int): Boolean = status == 0 || status == 2

/** 服务端允许撤回：待审 / 已过审但尚未编入期刊（未通过不可撤回）。 */
private fun journalWithdrawable(status: Int, inIssue: Boolean): Boolean =
    (status == 0 || status == 1) && !inIssue

/** 论坛报投稿：新建 / 编辑（submissionId 非空时载入） + 撤回。 */
@Composable
fun JournalSubmitScreen(
    container: AppContainer,
    submissionId: Long?,
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.siteRepository
    val scope = rememberCoroutineScope()

    var categories by remember(submissionId) { mutableStateOf(DefaultNewspaperCategories) }
    var title by rememberSaveable(submissionId) { mutableStateOf("") }
    var category by rememberSaveable(submissionId) { mutableStateOf(DefaultNewspaperCategories.first()) }
    var content by rememberSaveable(submissionId) { mutableStateOf("") }
    var clientToken by rememberSaveable(submissionId) { mutableStateOf(newSubmissionToken()) }
    var originalHtml by remember(submissionId) { mutableStateOf("") }
    var loadedPlain by remember(submissionId) { mutableStateOf("") }
    var showExitConfirm by remember(submissionId) { mutableStateOf(false) }
    var submission by remember(submissionId) { mutableStateOf<NewspaperSubmissionDto?>(null) }
    var loading by remember(submissionId) { mutableStateOf(true) }
    var loadError by remember(submissionId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(submissionId) { mutableIntStateOf(0) }
    var submitting by remember(submissionId) { mutableStateOf(false) }
    var withdrawing by remember(submissionId) { mutableStateOf(false) }
    var showWithdrawConfirm by remember(submissionId) { mutableStateOf(false) }
    var formError by remember(submissionId) { mutableStateOf<String?>(null) }
    var titleError by remember(submissionId) { mutableStateOf<String?>(null) }
    var contentError by remember(submissionId) { mutableStateOf<String?>(null) }

    LaunchedEffect(submissionId, reloadKey) {
        loading = true
        loadError = null
        formError = null
        titleError = null
        contentError = null
        try {
            val remoteCategories = try {
                repository.siteConfig().data?.newspaperCategories.orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            categories = remoteCategories.ifEmpty { DefaultNewspaperCategories }

            if (submissionId != null) {
                val item = repository.mySubmission(submissionId).submission
                    ?: throw IllegalStateException("稿件不存在")
                submission = item
                title = item.title
                originalHtml = item.contentHtml
                content = htmlToPlainText(item.contentHtml)
                loadedPlain = content
                val existing = item.category.trim()
                if (existing.isNotBlank() && existing !in categories) {
                    categories = listOf(existing) + categories
                }
                category = existing.ifBlank { categories.firstOrNull().orEmpty() }
                if (!journalEditable(item.status)) {
                    formError = "当前状态（${journalStatusLabel(item.status)}）的稿件不可修改"
                }
            } else {
                submission = null
                category = categories.firstOrNull() ?: DefaultNewspaperCategories.first()
            }
            clientToken = newSubmissionToken()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            loadError = e.submissionErrorMessage()
        } finally {
            loading = false
        }
    }

    fun markEdited() {
        clientToken = newSubmissionToken()
        titleError = null
        contentError = null
    }

    fun submit() {
        if (submitting || withdrawing) return
        if (formError != null) {
            container.toast.error(formError ?: "当前稿件不可修改")
            return
        }
        val trimmedTitle = title.trim()
        val plainContent = content.trim()
        if (submissionCodePointCount(trimmedTitle) !in 2..SUBMISSION_TITLE_MAX) {
            titleError = "标题需 2-$SUBMISSION_TITLE_MAX 个字符"
            container.toast.error(titleError ?: "请检查标题")
            return
        }
        if (plainContent.isEmpty()) {
            contentError = "请填写正文"
            container.toast.error("请填写正文")
            return
        }
        if (submissionCodePointCount(plainContent) > SUBMISSION_TEXT_MAX) {
            contentError = "正文不能超过 $SUBMISSION_TEXT_MAX 字"
            container.toast.error(contentError ?: "正文过长")
            return
        }
        if (category.isBlank()) {
            container.toast.error("请选择栏目")
            return
        }
        submitting = true
        scope.launch {
            try {
                // 只改标题/栏目时保留原文 HTML，避免图片与富文本格式丢失。
                val html = if (originalHtml.isNotBlank() && content == loadedPlain) {
                    originalHtml
                } else {
                    plainTextToHtml(content)
                }
                val grant = container.captcha.grantOrNull()
                if (submissionId == null) {
                    repository.createSubmission(
                        CreateSubmissionRequest(
                            title = trimmedTitle,
                            category = category,
                            contentHtml = html,
                            clientToken = clientToken,
                            grant = grant,
                        ),
                    )
                    container.toast.success("已提交审核，结果可在「我的投稿」查看")
                } else {
                    repository.updateSubmission(
                        submissionId,
                        CreateSubmissionRequest(
                            title = trimmedTitle,
                            category = category,
                            contentHtml = html,
                            grant = grant,
                        ),
                    )
                    container.toast.success("稿件已保存，重新进入待审")
                }
                onSubmitted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is top.crazying.forum.core.net.ApiException && e.isCaptchaRequired) {
                    container.captcha.invalidate()
                }
                // 保留 clientToken：响应丢失时重试仍命中同一条幂等记录。
                container.toast.error(e.submissionErrorMessage())
            } finally {
                submitting = false
            }
        }
    }

    val hasDraft = title.isNotBlank() || content.isNotBlank()
    val requestExit: () -> Unit = {
        if (hasDraft && !submitting) showExitConfirm = true else onBack()
    }
    BackHandler(enabled = hasDraft && !submitting) { showExitConfirm = true }

    YjConfirmDialog(
        visible = showExitConfirm,
        title = "放弃本次编辑？",
        message = "已经填写的内容不会保存。",
        confirmText = "放弃",
        cancelText = "继续编辑",
        confirmDanger = true,
        onConfirm = {
            showExitConfirm = false
            onBack()
        },
        onDismiss = { showExitConfirm = false },
    )

    fun withdraw() {
        val item = submission ?: return
        if (withdrawing || submitting) return
        withdrawing = true
        scope.launch {
            try {
                repository.withdrawSubmission(item.id)
                container.toast.success("稿件已撤回")
                showWithdrawConfirm = false
                onSubmitted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                container.toast.error(e.submissionErrorMessage())
            } finally {
                withdrawing = false
            }
        }
    }

    val editable = submission?.let { journalEditable(it.status) } ?: true
    val canWithdraw = submission?.let {
        journalWithdrawable(it.status, it.issue != null)
    } == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        YjTopBar(
            title = if (submissionId == null) "投稿" else "修改投稿",
            leading = {
                YjIconButton(
                    type = YjIconType.Back,
                    onClick = requestExit,
                    contentDescription = "返回",
                )
            },
        )
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    YjSpinner(size = 28.dp, contentDescription = "稿件加载中")
                }

                loadError != null -> Column(
                    modifier = Modifier.fillMaxSize().padding(YjSpacing.xxl),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    YjText(
                        text = loadError ?: "稿件加载失败",
                        style = YjDesign.typography.body,
                        color = colors.danger,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(YjSpacing.lg))
                    YjButton(text = "重试", onClick = { reloadKey += 1 })
                }

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = YjSpacing.lg)
                        .padding(top = YjSpacing.sm, bottom = YjSpacing.xxxl),
                    verticalArrangement = Arrangement.spacedBy(YjSpacing.lg),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(YjSpacing.xs)) {
                        YjText(
                            text = if (submissionId == null) "投一篇稿" else "修改投稿",
                            style = YjDesign.typography.headline,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        YjText(
                            text = "过审只代表稿件合格，编辑会把它编入某一期；正式发布后才会公开。",
                            style = YjDesign.typography.caption,
                            color = colors.textSecondary,
                        )
                    }

                    formError?.let { message ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(YjDesign.shapes.cardSmall)
                                .background(colors.danger.copy(alpha = 0.1f))
                                .padding(YjSpacing.md),
                        ) {
                            YjText(
                                text = message,
                                style = YjDesign.typography.caption,
                                color = colors.danger,
                            )
                        }
                    }

                    if (submission != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(YjDesign.shapes.cardSmall)
                                .background(colors.surfaceAlt)
                                .padding(YjSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                        ) {
                            YjText(
                                text = "当前状态",
                                style = YjDesign.typography.label,
                                color = colors.textTertiary,
                                maxLines = 1,
                            )
                            YjText(
                                text = journalStatusLabel(submission?.status ?: 0),
                                style = YjDesign.typography.bodyStrong,
                                color = colors.textSecondary,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            submission?.issue?.let { issue ->
                                YjText(
                                    text = "第 ${issue.issueNo} 期",
                                    style = YjDesign.typography.label,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    YjCard(modifier = Modifier.fillMaxWidth()) {
                        YjTextField(
                            value = title,
                            onValueChange = {
                                title = it.take(SUBMISSION_TITLE_MAX * 2)
                                markEdited()
                            },
                            label = "标题",
                            placeholder = "给这篇稿子起个名字",
                            singleLine = true,
                            enabled = !submitting && !withdrawing,
                            error = titleError,
                            counter = "${submissionCodePointCount(title.trim())}/$SUBMISSION_TITLE_MAX",
                        )
                        YjText(
                            text = "栏目",
                            style = YjDesign.typography.label,
                            color = colors.textTertiary,
                            modifier = Modifier.padding(start = 3.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                        ) {
                            categories.forEach { name ->
                                CategoryChip(
                                    text = name,
                                    selected = category == name,
                                    enabled = !submitting && !withdrawing,
                                    onClick = {
                                        category = name
                                        markEdited()
                                    },
                                )
                            }
                        }
                        YjTextField(
                            value = content,
                            onValueChange = {
                                content = it
                                markEdited()
                            },
                            label = "正文",
                            placeholder = "从这里开始写……",
                            singleLine = false,
                            minLines = 10,
                            maxLines = 20,
                            enabled = !submitting && !withdrawing,
                            error = contentError,
                            counter = "${submissionCodePointCount(content.trim())}/$SUBMISSION_TEXT_MAX",
                        )
                        YjText(
                            text = "换行会保留；图片与引用卡片请在网页版补充。",
                            style = YjDesign.typography.label,
                            color = colors.textTertiary,
                        )
                    }

                    YjText(
                        text = "投稿后会进入审核队列；修改待审/未通过的稿件会重新进入待审。",
                        style = YjDesign.typography.caption,
                        color = colors.textSecondary,
                    )

                    if (canWithdraw) {
                        YjText(
                            text = "撤回后稿件不再参与审核，且不可恢复。",
                            style = YjDesign.typography.caption,
                            color = colors.textTertiary,
                        )
                        YjButton(
                            text = "撤回稿件",
                            onClick = { showWithdrawConfirm = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !submitting && !withdrawing,
                            loading = withdrawing,
                            variant = YjButtonVariant.Danger,
                        )
                    }

                    YjButton(
                        text = if (submissionId == null) "提交审核" else "保存并重新提交",
                        onClick = { submit() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = editable && !submitting && !withdrawing,
                        loading = submitting,
                    )
                }
            }
        }
    }

    YjConfirmDialog(
        visible = showWithdrawConfirm,
        title = "撤回稿件",
        message = "确定撤回《${submission?.title.orEmpty()}》吗？撤回后不可恢复。",
        confirmText = "撤回",
        onConfirm = { withdraw() },
        onDismiss = { if (!withdrawing) showWithdrawConfirm = false },
        confirmDanger = true,
        dismissible = !withdrawing,
    )
}

@Composable
private fun CategoryChip(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = YjDesign.colors
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(YjDesign.shapes.pill)
            .background(if (selected) colors.primary else colors.surfaceAlt)
            .clickable(
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = text,
            style = YjDesign.typography.bodyStrong,
            color = if (selected) colors.onPrimary else colors.textSecondary,
            maxLines = 1,
        )
    }
}
