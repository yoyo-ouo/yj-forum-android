package top.crazying.forum.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.data.remote.dto.SearchKeywordDto
import top.crazying.forum.di.AppContainer

/** 搜索历史只保存在页面内存（rememberSaveable，最多 10 条）。 */
private val SearchHistorySaver = listSaver<List<String>, String>(
    save = { it },
    restore = { it },
)

/**
 * 搜索页：顶栏返回 + 自动聚焦搜索框；未提交时展示热搜与历史，
 * 提交后按「全部/帖子/用户/文章/角色」分页展示，接近底部自动加载更多。
 */
@Composable
fun SearchScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    val state = remember(container) { SearchState(container, scope) }
    var query by rememberSaveable { mutableStateOf("") }
    var history by rememberSaveable(stateSaver = SearchHistorySaver) {
        mutableStateOf(emptyList<String>())
    }
    var tab by rememberSaveable { mutableStateOf(SearchTab.All) }
    var lastSubmitted by rememberSaveable { mutableStateOf("") }
    var suggestOpen by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        state.loadHot()
    }
    LaunchedEffect(Unit) {
        // 旋转屏幕后恢复上一次已提交的关键词（query/tab 由 rememberSaveable 恢复）。
        if (lastSubmitted.isNotBlank() && state.keyword.isBlank()) {
            state.submit(lastSubmitted)
            state.ensureTab(tab)
        }
    }
    LaunchedEffect(Unit) {
        if (lastSubmitted.isBlank()) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    LaunchedEffect(tab, state.keyword) {
        state.ensureTab(tab)
    }

    val submit: (String) -> Unit = { raw ->
        val value = raw.trim()
        if (value.isNotEmpty()) {
            history = (listOf(value) + history.filterNot { it == value }).take(10)
            query = value
            lastSubmitted = value
            suggestOpen = false
            focusManager.clearFocus()
            keyboard?.hide()
            state.submit(value)
            state.ensureTab(tab)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SearchBar(
                query = query,
                onQueryChange = { value ->
                    query = value
                    suggestOpen = value.isNotBlank()
                    state.requestSuggestions(value)
                },
                onFocusChanged = { focused -> suggestOpen = focused && query.isNotBlank() },
                onSubmit = { submit(query) },
                onClear = {
                    query = ""
                    suggestOpen = false
                    state.requestSuggestions("")
                    focusRequester.requestFocus()
                },
                onBack = onBack,
                focusRequester = focusRequester,
            )
            when {
                suggestOpen && query.isNotBlank() -> SuggestionPanel(
                    query = query,
                    suggestions = state.suggestions,
                    suggesting = state.suggesting,
                    onPick = submit,
                    modifier = Modifier.weight(1f),
                )

                query.isBlank() || state.keyword.isBlank() -> IdlePanel(
                    history = history,
                    hot = state.hot,
                    hotLoading = state.hotLoading,
                    hotError = state.hotError,
                    onRetryHot = { state.loadHot() },
                    onPick = submit,
                    onClearHistory = { history = emptyList() },
                    modifier = Modifier.weight(1f),
                )

                else -> {
                    SearchTabBar(selected = tab, onSelect = { tab = it })
                    SearchResults(
                        state = state,
                        tab = tab,
                        onOpenPost = onOpenPost,
                        onOpenUser = onOpenUser,
                        onOpenArticle = onOpenArticle,
                        onOpenCharacter = onOpenCharacter,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// ---------- 顶栏搜索框 ----------

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
    focusRequester: FocusRequester,
) {
    val colors = YjDesign.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(YjSizes.topBarHeight)
            .padding(start = 4.dp, end = YjSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjIconButton(type = YjIconType.Back, onClick = onBack, contentDescription = "返回")
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 40.dp)
                .clip(YjDesign.shapes.pill)
                .background(colors.surfaceInput)
                .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            YjIcon(type = YjIconType.Search, size = 18.dp, color = colors.textTertiary)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onFocusChanged { onFocusChanged(it.isFocused) },
                singleLine = true,
                textStyle = YjDesign.typography.body.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            YjText(
                                text = "搜索帖子 / 用户 / 文章 / 角色",
                                style = YjDesign.typography.body,
                                color = colors.textTertiary,
                                maxLines = 1,
                            )
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = onClear,
                        )
                        .semantics { contentDescription = "清空搜索词" },
                    contentAlignment = Alignment.Center,
                ) {
                    YjIcon(type = YjIconType.Close, size = 14.dp, color = colors.textTertiary)
                }
            }
        }
        YjTextButton(text = "搜索", onClick = onSubmit, enabled = query.isNotBlank())
    }
}

// ---------- 未提交：历史 + 热搜 ----------

@Composable
private fun IdlePanel(
    history: List<String>,
    hot: List<SearchKeywordDto>,
    hotLoading: Boolean,
    hotError: String?,
    onRetryHot: () -> Unit,
    onPick: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = YjSpacing.xxl),
    ) {
        if (history.isNotEmpty()) {
            item(key = "history-title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = YjSpacing.lg, end = YjSpacing.sm, top = YjSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    YjSectionTitle(text = "搜索历史", modifier = Modifier.weight(1f))
                    YjTextButton(text = "清空", onClick = onClearHistory)
                }
            }
            items(history, key = { "history-$it" }) { keyword ->
                KeywordRow(text = keyword, icon = YjIconType.Clock, onClick = { onPick(keyword) })
            }
        }
        item(key = "hot-title") {
            YjSectionTitle(
                text = "热搜",
                modifier = Modifier.padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
            )
        }
        when {
            hotLoading -> item(key = "hot-loading") { SearchMoreLoadingRow() }
            hotError != null -> item(key = "hot-error") {
                SearchErrorBlock(message = hotError, onRetry = onRetryHot)
            }

            hot.isEmpty() -> item(key = "hot-empty") { SearchEmptyBlock("暂无热搜") }
            else -> itemsIndexed(hot, key = { index, item -> "hot-$index-${item.keyword}" }) { index, item ->
                HotKeywordRow(rank = index + 1, keyword = item.keyword, count = item.count, onClick = { onPick(item.keyword) })
            }
        }
    }
}

@Composable
private fun KeywordRow(
    text: String,
    icon: YjIconType,
    onClick: () -> Unit,
    trailing: String? = null,
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg, vertical = 2.dp)
            .clip(YjDesign.shapes.cardSmall)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "搜索 $text",
                onClick = onClick,
            )
            .padding(horizontal = YjSpacing.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        YjIcon(type = icon, size = 16.dp, color = colors.textTertiary)
        YjText(
            text = text,
            modifier = Modifier.weight(1f),
            style = YjDesign.typography.body,
            color = colors.textPrimary,
            maxLines = 1,
        )
        if (!trailing.isNullOrBlank()) {
            YjText(
                text = trailing,
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HotKeywordRow(rank: Int, keyword: String, count: Int, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg, vertical = 2.dp)
            .clip(YjDesign.shapes.cardSmall)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "搜索 $keyword",
                onClick = onClick,
            )
            .padding(horizontal = YjSpacing.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        YjText(
            text = rank.toString(),
            modifier = Modifier.width(20.dp),
            style = YjDesign.typography.bodyStrong,
            color = if (rank <= 3) colors.primary else colors.textTertiary,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        YjText(
            text = keyword,
            modifier = Modifier.weight(1f),
            style = YjDesign.typography.body,
            color = colors.textPrimary,
            maxLines = 1,
        )
        if (count > 0) {
            YjText(
                text = "${formatCount(count)} 次",
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

// ---------- 输入联想 ----------

@Composable
private fun SuggestionPanel(
    query: String,
    suggestions: List<SearchKeywordDto>,
    suggesting: Boolean,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(top = YjSpacing.xs, bottom = YjSpacing.xxl),
    ) {
        item(key = "suggest-submit") {
            KeywordRow(
                text = query,
                icon = YjIconType.Search,
                trailing = "搜索",
                onClick = { onPick(query) },
            )
        }
        itemsIndexed(suggestions, key = { index, item -> "suggest-$index-${item.keyword}" }) { _, item ->
            KeywordRow(text = item.keyword, icon = YjIconType.Search, onClick = { onPick(item.keyword) })
        }
        if (suggesting) {
            item(key = "suggest-loading") { SearchMoreLoadingRow() }
        } else if (suggestions.isEmpty()) {
            item(key = "suggest-empty") {
                YjText(
                    text = "没有相关联想，按回车直接搜索",
                    modifier = Modifier.fillMaxWidth().padding(YjSpacing.lg),
                    style = YjDesign.typography.caption,
                    color = YjDesign.colors.textTertiary,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// ---------- 页签 ----------

@Composable
private fun SearchTabBar(selected: SearchTab, onSelect: (SearchTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchTab.entries.forEach { tab ->
            val active = tab == selected
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(YjDesign.shapes.pill)
                    .background(if (active) YjDesign.colors.primarySoft else Color.Transparent)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(tab) },
                    )
                    .semantics { this.selected = active },
                contentAlignment = Alignment.Center,
            ) {
                YjText(
                    text = tab.label,
                    style = if (active) YjDesign.typography.bodyStrong else YjDesign.typography.body,
                    color = if (active) YjDesign.colors.primary else YjDesign.colors.textTertiary,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// ---------- 结果 ----------

@Composable
private fun SearchResults(
    state: SearchState,
    tab: SearchTab,
    onOpenPost: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(tab, state.keyword) {
        listState.scrollToItem(0)
    }
    LaunchedEffect(listState, tab, state.keyword) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisible ->
                val total = listState.layoutInfo.totalItemsCount
                if (total > 0 && lastVisible >= total - 3) state.loadMore(tab)
            }
    }
    LazyColumn(
        modifier = modifier.fillMaxSize().navigationBarsPadding(),
        state = listState,
        contentPadding = PaddingValues(top = YjSpacing.xs, bottom = YjSpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        when (tab) {
            SearchTab.All -> allSection(
                state = state,
                onOpenPost = onOpenPost,
                onOpenUser = onOpenUser,
                onOpenArticle = onOpenArticle,
                onOpenCharacter = onOpenCharacter,
            )

            SearchTab.Posts -> pagedSection(
                result = state.posts,
                keyPrefix = "search-posts",
                emptyText = "未找到相关帖子",
                keySelector = { it.id },
                onRetry = { state.retry(SearchTab.Posts) },
            ) { post ->
                SearchPostRow(post = post, onClick = { onOpenPost(post.id) }, onOpenAuthor = onOpenUser)
            }

            SearchTab.Users -> pagedSection(
                result = state.users,
                keyPrefix = "search-users",
                emptyText = "未找到相关用户",
                keySelector = { it.id },
                onRetry = { state.retry(SearchTab.Users) },
            ) { user ->
                SearchUserRow(user = user, onClick = { onOpenUser(user.id) })
            }

            SearchTab.Articles -> if (state.keyword.codePointCount(0, state.keyword.length) < 2) {
                item(key = "search-articles-short") {
                    SearchEmptyBlock("文章搜索请至少输入 2 个字符")
                }
            } else {
                pagedSection(
                    result = state.articles,
                    keyPrefix = "search-articles",
                    emptyText = "未找到相关文章",
                    keySelector = { it.id },
                    onRetry = { state.retry(SearchTab.Articles) },
                ) { article ->
                    SearchArticleRow(article = article, onClick = { onOpenArticle(article.id) })
                }
            }

            SearchTab.Characters -> pagedSection(
                result = state.characters,
                keyPrefix = "search-characters",
                emptyText = "未找到相关角色",
                keySelector = { it.id },
                onRetry = { state.retry(SearchTab.Characters) },
            ) { sheet ->
                SearchCharacterRow(sheet = sheet, onClick = { onOpenCharacter(sheet.id) })
            }
        }
    }
}

/** 「全部」页：帖子 / 用户 / 文章 / 角色分节；任一区块为空时不占位。 */
private fun LazyListScope.allSection(
    state: SearchState,
    onOpenPost: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
) {
    val pages = state.all.items
    val posts = pages.flatMap { it.posts }.distinctBy { it.id }
    val users = pages.flatMap { it.users }.distinctBy { it.id }
    val articles = state.articles.items
    val characters = state.characters.items
    val nothing = posts.isEmpty() && users.isEmpty() && articles.isEmpty() && characters.isEmpty()
    val loading = state.all.loading || state.articles.loading || state.characters.loading
    val errors = listOfNotNull(state.all.error, state.articles.error, state.characters.error)

    if (nothing) {
        when {
            loading -> item(key = "all-loading") { SearchLoadingBlock() }
            errors.isNotEmpty() -> item(key = "all-error") {
                SearchErrorBlock(message = errors.first(), onRetry = { state.retry(SearchTab.All) })
            }

            else -> item(key = "all-empty") { SearchEmptyBlock("未找到相关结果") }
        }
        return
    }

    if (posts.isNotEmpty()) {
        item(key = "all-posts-title") { SearchSectionHeader("帖子") }
        items(posts, key = { "all-post-${it.id}" }) { post ->
            SearchPostRow(post = post, onClick = { onOpenPost(post.id) }, onOpenAuthor = onOpenUser)
        }
    }
    if (users.isNotEmpty()) {
        item(key = "all-users-title") { SearchSectionHeader("用户") }
        items(users, key = { "all-user-${it.id}" }) { user ->
            SearchUserRow(user = user, onClick = { onOpenUser(user.id) })
        }
    }
    if (articles.isNotEmpty()) {
        item(key = "all-articles-title") { SearchSectionHeader("文章") }
        items(articles, key = { "all-article-${it.id}" }) { article ->
            SearchArticleRow(article = article, onClick = { onOpenArticle(article.id) })
        }
    }
    if (characters.isNotEmpty()) {
        item(key = "all-characters-title") { SearchSectionHeader("角色") }
        items(characters, key = { "all-character-${it.id}" }) { sheet ->
            SearchCharacterRow(sheet = sheet, onClick = { onOpenCharacter(sheet.id) })
        }
    }
    if (errors.isNotEmpty()) {
        item(key = "all-partial-error") {
            SearchErrorBlock(message = errors.first(), onRetry = { state.retry(SearchTab.All) })
        }
    } else if (state.loadingMore(SearchTab.All)) {
        item(key = "all-more") { SearchMoreLoadingRow() }
    } else if (!state.hasMore(SearchTab.All)) {
        item(key = "all-end") { SearchEndRow() }
    }
}

/** 单类型页签的通用列表：加载 / 错误重试 / 空态 / 分页。 */
private fun <T> LazyListScope.pagedSection(
    result: PagedResult<T>,
    keyPrefix: String,
    emptyText: String,
    keySelector: (T) -> String,
    onRetry: () -> Unit,
    itemContent: @Composable (T) -> Unit,
) {
    when {
        result.items.isEmpty() && result.loading -> item(key = "$keyPrefix-loading") { SearchLoadingBlock() }
        result.items.isEmpty() && result.error != null -> item(key = "$keyPrefix-error") {
            SearchErrorBlock(message = result.error.orEmpty(), onRetry = onRetry)
        }

        result.items.isEmpty() -> item(key = "$keyPrefix-empty") { SearchEmptyBlock(emptyText) }

        else -> {
            items(result.items, key = { item -> "$keyPrefix-${keySelector(item)}" }) { item ->
                itemContent(item)
            }
            if (result.loadingMore) {
                item(key = "$keyPrefix-more") { SearchMoreLoadingRow() }
            } else if (!result.hasMore) {
                item(key = "$keyPrefix-end") { SearchEndRow() }
            }
        }
    }
}
