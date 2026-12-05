package top.crazying.forum.feature.newspaper

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjDivider
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.core.util.formatDateCn
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.NewspaperIssueDto
import top.crazying.forum.data.remote.dto.NewspaperIssueItemDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.di.AppContainer

/** 期刊二级页：纸张式排版 + 右上角目录弹层 + 原生富文本。 */
@Composable
fun JournalDetailScreen(container: AppContainer, issueId: Long, onBack: () -> Unit) {
    val palette = YjDesign.colors
    val repository = container.contentRepository
    var issue by remember(issueId) { mutableStateOf<NewspaperIssueDto?>(null) }
    var loading by remember(issueId) { mutableStateOf(true) }
    var error by remember(issueId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(issueId) { mutableIntStateOf(0) }
    var tocOpen by remember(issueId) { mutableStateOf(false) }

    LaunchedEffect(issueId, reloadKey) {
        loading = true
        error = null
        tocOpen = false
        try {
            val response = repository.newspaperIssue(issueId)
            issue = response.issue
            if (response.issue == null) error = "期刊不存在"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = (e as? ApiException)?.message?.takeIf { it.isNotBlank() } ?: "期刊加载失败"
        } finally {
            loading = false
        }
    }

    val items = issue?.items.orEmpty()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(issueId) {
        if (listState.layoutInfo.totalItemsCount > 0) listState.scrollToItem(0)
    }
    // 报头 + 内嵌目录各占一个 item，之后才是每篇文章；记录每个 article 的 item index
    val articleBaseIndex = 1 + if (items.isNotEmpty()) 1 else 0
    val articleItemIndexes = remember(items) { items.indices.associateWith { articleBaseIndex + it } }

    fun jumpToArticle(index: Int) {
        val target = articleItemIndexes[index] ?: return
        tocOpen = false
        scope.launch { listState.animateScrollToItem(target) }
    }

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            YjTopBar(
                title = "",
                leading = {
                    YjIconButton(
                        type = YjIconType.Back,
                        onClick = onBack,
                        contentDescription = "返回",
                    )
                },
                actions = {
                    if (items.isNotEmpty()) {
                        YjIconButton(
                            type = YjIconType.Menu,
                            onClick = { tocOpen = !tocOpen },
                            contentDescription = "本期目录",
                            tint = if (tocOpen) palette.primary else palette.textSecondary,
                        )
                    }
                },
                showDivider = false,
            )

            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when {
                    loading && issue == null -> YjSpinner(
                        modifier = Modifier.align(Alignment.Center),
                        contentDescription = "正在翻开报纸",
                    )

                    issue == null -> YjEmpty(
                        text = error ?: "期刊不存在",
                        modifier = Modifier.fillMaxSize(),
                        action = { YjButton(text = "重试", onClick = { reloadKey += 1 }) },
                    )

                    else -> JournalPaper(
                        issue = issue!!,
                        listState = listState,
                        repository = repository,
                        onJump = { index -> jumpToArticle(index) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        if (issue != null && items.isNotEmpty()) {
            AnimatedVisibility(
                visible = tocOpen,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(120)),
                modifier = Modifier.matchParentSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = YjSizes.topBarHeight)
                        .background(palette.overlay)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { tocOpen = false },
                )
            }
            AnimatedVisibility(
                visible = tocOpen,
                enter = fadeIn(tween(160)) + scaleIn(
                    animationSpec = tween(160),
                    initialScale = 0.9f,
                    transformOrigin = TransformOrigin(1f, 0f),
                ),
                exit = fadeOut(tween(120)) + scaleOut(
                    animationSpec = tween(120),
                    targetScale = 0.9f,
                    transformOrigin = TransformOrigin(1f, 0f),
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = YjSizes.topBarHeight + 4.dp, end = 12.dp),
            ) {
                TocPanel(items = items, onSelect = { index -> jumpToArticle(index) })
            }
        }
    }
}

@Composable
private fun TocPanel(items: List<NewspaperIssueItemDto>, onSelect: (Int) -> Unit) {
    val palette = YjDesign.colors
    Column(
        modifier = Modifier
            .widthIn(min = 232.dp, max = 320.dp)
            .heightIn(max = 380.dp)
            .clip(YjDesign.shapes.card)
            .background(palette.surface)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        YjText(
            text = "本 期 目 录",
            style = YjDesign.journal.tocTitle,
            color = palette.textSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        items.forEachIndexed { index, article ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(YjDesign.shapes.cardSmall)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) { onSelect(index) }
                    .padding(horizontal = 6.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                YjText(
                    text = "%02d".format(index + 1),
                    style = YjDesign.journal.byline.copy(letterSpacing = 1.sp),
                    color = palette.textTertiary,
                    maxLines = 1,
                )
                YjText(
                    text = article.title.ifBlank { "无标题" },
                    style = YjDesign.typography.body,
                    color = palette.textPrimary,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun JournalPaper(
    issue: NewspaperIssueDto,
    listState: LazyListState,
    repository: ContentRepository,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = YjDesign.colors
    val items = issue.items
    Box(
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(YjDesign.shapes.card)
            .background(palette.surface),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 40.dp),
        ) {
            item(key = "masthead") { PaperMasthead(issue = issue) }
            if (items.isNotEmpty()) {
                item(key = "toc") { PaperToc(items = items, onJump = onJump) }
            }
            for (article in items) {
                item(key = "article-${article.id}") {
                    PaperArticle(article = article, repository = repository)
                }
            }
            item(key = "paper-end") { PaperEnd(noArticles = items.isEmpty()) }
        }
    }
}

@Composable
private fun PaperMasthead(issue: NewspaperIssueDto) {
    val palette = YjDesign.colors
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        YjText(
            text = "第 ${formatIssueNo(issue.issueNo)} 期 · ${formatDateCn(issue.publishedAt ?: issue.createdAt)}",
            style = YjDesign.journal.issueNo,
            color = palette.textTertiary,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        YjText(
            text = issue.title.ifBlank { "妖精论坛报" },
            style = YjDesign.journal.masthead,
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
        )
        if (issue.summary.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            YjText(
                text = issue.summary,
                style = YjDesign.typography.body.copy(lineHeight = 25.sp),
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (issue.editorName.isNotBlank()) {
                YjText(
                    text = "责任编辑：${issue.editorName}",
                    style = YjDesign.journal.byline,
                    color = palette.textTertiary,
                    maxLines = 1,
                )
            }
            YjText(
                text = "共 ${issue.items.size} 篇",
                style = YjDesign.journal.byline,
                color = palette.textTertiary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(16.dp))
        YjDivider()
    }
}

@Composable
private fun PaperToc(items: List<NewspaperIssueItemDto>, onJump: (Int) -> Unit) {
    val palette = YjDesign.colors
    val shape = YjDesign.shapes.cardSmall
    val borderColor = palette.divider
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
            .clip(shape)
            .drawBehind {
                val radius = shape.topStart.toPx(size, this)
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            intervals = floatArrayOf(6.dp.toPx(), 4.dp.toPx()),
                            phase = 0f,
                        ),
                    ),
                )
            }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        YjText(
            text = "本 期 目 录",
            style = YjDesign.journal.tocTitle,
            color = palette.textSecondary,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        items.forEachIndexed { index, article ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) { onJump(index) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                YjText(
                    text = "%02d".format(index + 1),
                    style = YjDesign.journal.byline.copy(letterSpacing = 1.sp),
                    color = palette.textTertiary,
                    maxLines = 1,
                )
                YjText(
                    text = article.title.ifBlank { "无标题" },
                    style = YjDesign.typography.body,
                    color = palette.textPrimary,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PaperArticle(article: NewspaperIssueItemDto, repository: ContentRepository) {
    val palette = YjDesign.colors
    Column(modifier = Modifier.fillMaxWidth().padding(top = 26.dp)) {
        YjDivider()
        Spacer(Modifier.height(24.dp))
        if (article.category.isNotBlank()) {
            YjText(
                text = article.category,
                style = YjDesign.typography.label.copy(letterSpacing = 2.sp),
                color = palette.primary,
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
        }
        YjText(
            text = article.title.ifBlank { "无标题" },
            style = YjDesign.journal.articleTitle,
            color = palette.textPrimary,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            YjAvatar(
                url = resolveMediaUrl(article.authorAvatar),
                name = article.authorName,
                size = 24.dp,
            )
            YjText(
                text = article.authorName.ifBlank { "匿名" },
                style = YjDesign.typography.bodyStrong,
                color = palette.textSecondary,
                maxLines = 1,
            )
            YjText(
                text = "·",
                style = YjDesign.typography.caption,
                color = palette.textTertiary,
                maxLines = 1,
            )
            YjText(
                text = formatDate(article.createdAt),
                style = YjDesign.typography.caption,
                color = palette.textTertiary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(14.dp))
        RichText(html = article.contentHtml, contentRepository = repository)
    }
}

@Composable
private fun PaperEnd(noArticles: Boolean) {
    val palette = YjDesign.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (noArticles) {
            YjText(
                text = "本期暂无稿件",
                style = YjDesign.typography.caption,
                color = palette.textTertiary,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
        }
        YjText(
            text = "· 本 期 完 ·",
            style = YjDesign.journal.tocTitle.copy(fontSize = 13.sp, letterSpacing = 4.sp),
            color = palette.textTertiary,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}
