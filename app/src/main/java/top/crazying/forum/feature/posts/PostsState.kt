package top.crazying.forum.feature.posts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import top.crazying.forum.data.remote.dto.FeedItemDto
import top.crazying.forum.data.remote.dto.NewspaperIssueDto
import top.crazying.forum.data.remote.dto.PostItemDto
import top.crazying.forum.data.remote.dto.RankingPostDto
import top.crazying.forum.di.AppContainer

/**
 * 帖子一级页的数据状态。
 *
 * 所有请求都由页面传入的 scope 承载（离开页面即取消）；每个子页懒加载且只加载一次，
 * 重复请求由 loading/loadingMore 标记拦截。
 */
internal class PostsState(
    private val container: AppContainer,
    private val scope: CoroutineScope,
) {
    private val repository get() = container.contentRepository

    // ---------- 推荐 ----------

    var recommendedPosts by mutableStateOf<List<PostItemDto>>(emptyList())
        private set
    var recommendedLoaded by mutableStateOf(false)
        private set
    var recommendedLoading by mutableStateOf(false)
        private set
    var recommendedRefreshing by mutableStateOf(false)
        private set
    var recommendedLoadingMore by mutableStateOf(false)
        private set
    var recommendedExhausted by mutableStateOf(false)
        private set
    var recommendedError by mutableStateOf<String?>(null)
        private set

    /** 请求代次：刷新/首载会自增，旧请求的结果（尤其加载更多）一律丢弃，避免覆盖新数据。 */
    private var recommendedGeneration = 0

    // ---------- 未读消息 ----------

    var unreadCount by mutableStateOf(0)
        private set
    private var unreadLoading = false

    fun refreshUnread() {
        if (unreadLoading) return
        unreadLoading = true
        scope.launch {
            try {
                val summary = container.messageRepository.summary()
                unreadCount = summary.likes + summary.comments + summary.mentions + summary.system + summary.chat
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // 未读角标静默失败，不影响首页浏览
            } finally {
                unreadLoading = false
            }
        }
    }

    // ---------- 门户卡片 ----------

    var portalQuote by mutableStateOf<String?>(null)
        private set
    var portalQuoteSource by mutableStateOf<String?>(null)
        private set
    var announcement by mutableStateOf<String?>(null)
        private set
    var rankingPosts by mutableStateOf<List<RankingPostDto>>(emptyList())
        private set
    private var portalLoaded = false

    private fun loadPortal() {
        if (portalLoaded) return
        portalLoaded = true
        scope.launch {
            runCatching { container.siteRepository.dailyQuote() }
                .onSuccess {
                    portalQuote = it.text.takeIf { text -> text.isNotBlank() }
                    portalQuoteSource = it.source.takeIf { source -> source.isNotBlank() }
                }
            runCatching { container.siteRepository.siteConfig() }
                .onSuccess {
                    val value = it.data?.announcement
                    if (value?.enabled == true && value.text.isNotBlank()) {
                        announcement = value.text
                    }
                }
            runCatching { container.feedRepository.rankings(limit = 5) }
                .onSuccess { rankingPosts = it.data?.posts.orEmpty() }
        }
    }

    // ---------- 论坛 ----------

    var forumPosts by mutableStateOf<List<PostItemDto>>(emptyList())
        private set
    var forumLoaded by mutableStateOf(false)
        private set
    var forumLoading by mutableStateOf(false)
        private set
    var forumRefreshing by mutableStateOf(false)
        private set
    var forumLoadingMore by mutableStateOf(false)
        private set
    var forumHasMore by mutableStateOf(false)
        private set
    var forumError by mutableStateOf<String?>(null)
        private set
    var forumCategory by mutableStateOf("")
        private set
    private var forumPage = 0
    private var forumGeneration = 0

    fun selectForumCategory(category: String) {
        if (forumCategory == category) return
        forumCategory = category
        loadForum(reset = true)
    }

    fun loadForum(reset: Boolean = false) {
        if (forumLoading && !reset) return
        if (reset) {
            forumRefreshing = true
            forumError = null
        } else {
            forumLoading = true
            forumError = null
        }
        val generation = ++forumGeneration
        val category = forumCategory
        scope.launch {
            try {
                val response = container.postRepository.list(page = 1, pageSize = 20, category = category)
                if (generation == forumGeneration) {
                    forumPosts = response.posts.distinctBy { it.id }
                    forumPage = 1
                    forumHasMore = response.hasMore
                    forumLoaded = true
                    forumError = null
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == forumGeneration) {
                    forumError = error.userMessage()
                    container.toast.error(forumError.orEmpty())
                }
            } finally {
                if (generation == forumGeneration) {
                    forumLoading = false
                    forumRefreshing = false
                }
            }
        }
    }

    fun loadMoreForum() {
        if (forumLoading || forumRefreshing || forumLoadingMore || !forumHasMore) return
        forumLoadingMore = true
        val generation = forumGeneration
        val next = forumPage + 1
        scope.launch {
            try {
                val response = container.postRepository.list(page = next, pageSize = 20, category = forumCategory)
                if (generation == forumGeneration) {
                    val seen = forumPosts.mapTo(HashSet()) { it.id }
                    forumPosts = forumPosts + response.posts.filter { seen.add(it.id) }
                    forumPage = next
                    forumHasMore = response.hasMore
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.userMessage())
            } finally {
                forumLoadingMore = false
            }
        }
    }

    // ---------- 会馆 ----------

    var guildSections by mutableStateOf<List<GuildSectionUi>>(emptyList())
        private set
    var guildsLoaded by mutableStateOf(false)
        private set
    var guildsLoading by mutableStateOf(false)
        private set
    var guildsError by mutableStateOf<String?>(null)
        private set

    // ---------- 期刊 ----------

    var journalIssues by mutableStateOf<List<NewspaperIssueDto>>(emptyList())
        private set
    var journalsLoaded by mutableStateOf(false)
        private set
    var journalsLoading by mutableStateOf(false)
        private set
    var journalsRefreshing by mutableStateOf(false)
        private set
    var journalsLoadingMore by mutableStateOf(false)
        private set
    var journalsHasMore by mutableStateOf(false)
        private set
    var journalsError by mutableStateOf<String?>(null)
        private set
    private var journalsPage = 0
    private var journalsGeneration = 0

    // ---------- 文章 ----------

    var articles by mutableStateOf<List<FeedItemDto>>(emptyList())
        private set
    var articlesLoaded by mutableStateOf(false)
        private set
    var articlesLoading by mutableStateOf(false)
        private set
    var articlesRefreshing by mutableStateOf(false)
        private set
    var articlesLoadingMore by mutableStateOf(false)
        private set
    var articlesHasMore by mutableStateOf(false)
        private set
    var articlesError by mutableStateOf<String?>(null)
        private set
    private var articlesPage = 0
    private var articlesGeneration = 0

    // ---------- 入口 ----------

    /** 首次进入某个子页时按需加载；已加载过则什么都不做。 */
    fun ensureLoaded(tab: PostsTab) {
        when (tab) {
            PostsTab.Recommended -> if (!recommendedLoaded && !recommendedLoading) loadRecommended()
            PostsTab.Forum -> if (!forumLoaded && !forumLoading) loadForum()
            PostsTab.Guilds -> if (!guildsLoaded && !guildsLoading) loadGuilds()
            PostsTab.Journals -> if (!journalsLoaded && !journalsLoading) loadJournals()
            PostsTab.Articles -> if (!articlesLoaded && !articlesLoading) loadArticles()
        }
    }

    /** 失败/空态下的重试。 */
    fun retry(tab: PostsTab) {
        when (tab) {
            PostsTab.Recommended -> loadRecommended()
            PostsTab.Forum -> loadForum(reset = true)
            PostsTab.Guilds -> loadGuilds()
            PostsTab.Journals -> loadJournals()
            PostsTab.Articles -> loadArticles()
        }
    }

    fun isRefreshing(tab: PostsTab): Boolean = when (tab) {
        PostsTab.Recommended -> recommendedRefreshing
        PostsTab.Forum -> forumRefreshing
        PostsTab.Guilds -> false
        PostsTab.Journals -> journalsRefreshing
        PostsTab.Articles -> articlesRefreshing
    }

    /** 下拉刷新；会馆子页不接下拉刷新。 */
    fun refresh(tab: PostsTab) {
        when (tab) {
            PostsTab.Recommended -> refreshRecommended()
            PostsTab.Forum -> loadForum(reset = true)
            PostsTab.Guilds -> Unit
            PostsTab.Journals -> refreshJournals()
            PostsTab.Articles -> refreshArticles()
        }
    }

    // ---------- 推荐 ----------

    private fun loadRecommended() {
        if (recommendedLoading || recommendedRefreshing) return
        loadPortal()
        recommendedLoading = true
        recommendedError = null
        val generation = ++recommendedGeneration
        scope.launch {
            try {
                val fetched = repository.randomPosts(limit = 20).distinctBy { it.id }
                if (generation == recommendedGeneration) {
                    recommendedPosts = fetched
                    recommendedExhausted = false
                    recommendedLoaded = true
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == recommendedGeneration) {
                    recommendedError = error.userMessage()
                    container.toast.error(recommendedError.orEmpty())
                }
            } finally {
                recommendedLoading = false
            }
        }
    }

    /** 下拉刷新：即使首次加载/加载更多正在进行也立即接管，避免下拉指示器卡住。 */
    private fun refreshRecommended() {
        if (recommendedRefreshing) return
        recommendedRefreshing = true
        val generation = ++recommendedGeneration
        scope.launch {
            try {
                val fetched = repository.randomPosts(limit = 20).distinctBy { it.id }
                if (generation == recommendedGeneration) {
                    recommendedPosts = fetched
                    recommendedExhausted = false
                    recommendedError = null
                    recommendedLoaded = true
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == recommendedGeneration) {
                    container.toast.error(error.userMessage())
                }
            } finally {
                recommendedRefreshing = false
            }
        }
    }

    /** 接近列表底部时自动补一页；一次没有任何新增就停止自动请求。 */
    fun loadMoreRecommended() {
        if (recommendedLoading || recommendedRefreshing || recommendedLoadingMore || recommendedExhausted) return
        if (recommendedPosts.isEmpty()) return
        recommendedLoadingMore = true
        val generation = recommendedGeneration
        scope.launch {
            try {
                val existing = recommendedPosts
                val seen = existing.mapTo(HashSet()) { it.id }
                val fetched = repository.randomPosts(limit = 20)
                val added = fetched.filter { seen.add(it.id) }
                if (generation == recommendedGeneration) {
                    if (added.isEmpty()) {
                        recommendedExhausted = true
                    } else {
                        recommendedPosts = existing + added
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.userMessage())
            } finally {
                recommendedLoadingMore = false
            }
        }
    }

    // ---------- 会馆 ----------

    private fun loadGuilds() {
        if (guildsLoading) return
        guildsLoading = true
        guildsError = null
        scope.launch {
            try {
                val guilds = repository.guilds()
                guildSections = guilds.map { GuildSectionUi(guild = it) }
                guildsLoaded = true
                // 最多 3 个会馆并发拉随机帖子，避免同时打满接口。
                val semaphore = Semaphore(3)
                coroutineScope {
                    guilds.map { guild ->
                        async { semaphore.withPermit { fetchGuildPosts(guild.slug) } }
                    }.awaitAll()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                guildsError = error.userMessage()
                container.toast.error(guildsError.orEmpty())
            } finally {
                guildsLoading = false
            }
        }
    }

    /** 单个会馆的首屏 8 条；失败只影响该会馆区块。 */
    private suspend fun fetchGuildPosts(slug: String) {
        try {
            val posts = repository.guildRandomPosts(slug = slug, limit = 8)
                .posts
                .distinctBy { it.id }
            updateGuildSection(slug) {
                it.copy(posts = posts, loading = false, hasMore = posts.size >= 8, error = null)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            updateGuildSection(slug) { it.copy(loading = false, error = error.userMessage()) }
        }
    }

    fun retryGuild(slug: String) {
        val section = guildSections.firstOrNull { it.guild.slug == slug } ?: return
        if (section.loading || section.loadingMore) return
        updateGuildSection(slug) { it.copy(loading = true, error = null) }
        scope.launch { fetchGuildPosts(slug) }
    }

    /** 「加载更多」只由用户手动触发；带 exclude 去重，返回不足 8 条即视为没有更多。 */
    fun loadMoreGuild(slug: String) {
        val section = guildSections.firstOrNull { it.guild.slug == slug } ?: return
        if (section.loading || section.loadingMore || !section.hasMore) return
        updateGuildSection(slug) { it.copy(loadingMore = true, error = null) }
        scope.launch {
            try {
                val exclude = section.posts.mapTo(HashSet()) { it.id }
                val fetched = repository.guildRandomPosts(slug = slug, limit = 8, exclude = exclude).posts
                val seen = section.posts.mapTo(HashSet()) { it.id }
                val added = fetched.filter { seen.add(it.id) }
                updateGuildSection(slug) {
                    it.copy(
                        posts = it.posts + added,
                        loadingMore = false,
                        hasMore = fetched.size >= 8,
                        error = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                updateGuildSection(slug) { it.copy(loadingMore = false) }
                container.toast.error(error.userMessage())
            }
        }
    }

    private fun updateGuildSection(slug: String, transform: (GuildSectionUi) -> GuildSectionUi) {
        guildSections = guildSections.map { section ->
            if (section.guild.slug == slug) transform(section) else section
        }
    }

    // ---------- 期刊 ----------

    private fun loadJournals() {
        if (journalsLoading || journalsRefreshing) return
        journalsLoading = true
        journalsError = null
        val generation = ++journalsGeneration
        scope.launch {
            try {
                val response = repository.newspaperIssues(page = 1, pageSize = 12)
                if (generation == journalsGeneration) {
                    journalIssues = response.items.distinctBy { it.id }
                    journalsPage = 1
                    journalsHasMore = response.hasMore
                    journalsLoaded = true
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == journalsGeneration) {
                    journalsError = error.userMessage()
                    container.toast.error(journalsError.orEmpty())
                }
            } finally {
                journalsLoading = false
            }
        }
    }

    private fun refreshJournals() {
        if (journalsRefreshing) return
        journalsRefreshing = true
        val generation = ++journalsGeneration
        scope.launch {
            try {
                val response = repository.newspaperIssues(page = 1, pageSize = 12)
                if (generation == journalsGeneration) {
                    journalIssues = response.items.distinctBy { it.id }
                    journalsPage = 1
                    journalsHasMore = response.hasMore
                    journalsError = null
                    journalsLoaded = true
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == journalsGeneration) {
                    container.toast.error(error.userMessage())
                }
            } finally {
                journalsRefreshing = false
            }
        }
    }

    fun loadMoreJournals() {
        if (journalsLoading || journalsRefreshing || journalsLoadingMore || !journalsHasMore) return
        journalsLoadingMore = true
        val next = journalsPage + 1
        val generation = journalsGeneration
        scope.launch {
            try {
                val response = repository.newspaperIssues(page = next, pageSize = 12)
                if (generation == journalsGeneration) {
                    val seen = journalIssues.mapTo(HashSet()) { it.id }
                    val added = response.items.filter { seen.add(it.id) }
                    journalIssues = journalIssues + added
                    journalsPage = next
                    journalsHasMore = response.hasMore
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.userMessage())
            } finally {
                journalsLoadingMore = false
            }
        }
    }

    // ---------- 文章 ----------

    private fun loadArticles() {
        if (articlesLoading || articlesRefreshing) return
        articlesLoading = true
        articlesError = null
        val generation = ++articlesGeneration
        scope.launch {
            try {
                val response = repository.articles(page = 1)
                if (generation == articlesGeneration) {
                    articles = response.items.distinctBy { it.id }
                    articlesPage = 1
                    articlesHasMore = response.hasMore
                    articlesLoaded = true
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == articlesGeneration) {
                    articlesError = error.userMessage()
                    container.toast.error(articlesError.orEmpty())
                }
            } finally {
                articlesLoading = false
            }
        }
    }

    private fun refreshArticles() {
        if (articlesRefreshing) return
        articlesRefreshing = true
        val generation = ++articlesGeneration
        scope.launch {
            try {
                val response = repository.articles(page = 1)
                if (generation == articlesGeneration) {
                    articles = response.items.distinctBy { it.id }
                    articlesPage = 1
                    articlesHasMore = response.hasMore
                    articlesError = null
                    articlesLoaded = true
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == articlesGeneration) {
                    container.toast.error(error.userMessage())
                }
            } finally {
                articlesRefreshing = false
            }
        }
    }

    fun loadMoreArticles() {
        if (articlesLoading || articlesRefreshing || articlesLoadingMore || !articlesHasMore) return
        articlesLoadingMore = true
        val next = articlesPage + 1
        val generation = articlesGeneration
        scope.launch {
            try {
                val response = repository.articles(page = next)
                if (generation == articlesGeneration) {
                    val seen = articles.mapTo(HashSet()) { it.id }
                    val added = response.items.filter { seen.add(it.id) }
                    articles = articles + added
                    articlesPage = next
                    articlesHasMore = response.hasMore
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.userMessage())
            } finally {
                articlesLoadingMore = false
            }
        }
    }
}
