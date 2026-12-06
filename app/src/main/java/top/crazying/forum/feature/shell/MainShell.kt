package top.crazying.forum.feature.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import top.crazying.forum.core.ui.components.YjBottomBar
import top.crazying.forum.core.ui.components.YjBottomSheet
import top.crazying.forum.core.ui.components.YjMainTab
import top.crazying.forum.core.ui.components.YjSheetAction
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.articles.ArticleDetailScreen
import top.crazying.forum.feature.articles.ArticleListScreen
import top.crazying.forum.feature.characters.CharacterBatchRulesScreen
import top.crazying.forum.feature.characters.CharacterBatchScreen
import top.crazying.forum.feature.characters.CharacterDetailScreen
import top.crazying.forum.feature.characters.CharacterEditScreen
import top.crazying.forum.feature.characters.CharactersScreen
import top.crazying.forum.feature.compose.DraftListScreen
import top.crazying.forum.feature.compose.PostComposeScreen
import top.crazying.forum.feature.guilds.GuildDetailScreen
import top.crazying.forum.feature.guilds.GuildIntroScreen
import top.crazying.forum.feature.guilds.GuildJoinScreen
import top.crazying.forum.feature.guilds.GuildLeaderScreen
import top.crazying.forum.feature.guilds.GuildMembersScreen
import top.crazying.forum.feature.guilds.GuildProgressScreen
import top.crazying.forum.feature.guilds.GuildsScreen
import top.crazying.forum.feature.messages.ChatScreen
import top.crazying.forum.feature.messages.MessagesScreen
import top.crazying.forum.feature.newspaper.JournalDetailScreen
import top.crazying.forum.feature.newspaper.JournalSubmitScreen
import top.crazying.forum.feature.newspaper.JournalTabScreen
import top.crazying.forum.feature.newspaper.MySubmissionsScreen
import top.crazying.forum.feature.postdetail.PostDetailScreen
import top.crazying.forum.feature.posts.FunctionNavScreen
import top.crazying.forum.feature.posts.PostsScreen
import top.crazying.forum.feature.posts.ReportScreen
import top.crazying.forum.feature.profile.AboutScreen
import top.crazying.forum.feature.profile.AccountEditScreen
import top.crazying.forum.feature.profile.ProfileScreen
import top.crazying.forum.feature.profile.SecurityScreen
import top.crazying.forum.feature.profile.SettingsScreen
import top.crazying.forum.feature.profile.ThemeScreen
import top.crazying.forum.feature.search.SearchScreen
import top.crazying.forum.feature.site.ChangelogScreen
import top.crazying.forum.feature.site.FeedbackScreen
import top.crazying.forum.feature.site.FeedbackSubmitScreen
import top.crazying.forum.feature.site.GuideDetailScreen
import top.crazying.forum.feature.site.GuidesScreen
import top.crazying.forum.feature.update.AppUpdateHost
import top.crazying.forum.feature.update.UpdateScreen
import top.crazying.forum.feature.users.FollowListScreen
import top.crazying.forum.feature.users.UserProfileScreen
import top.crazying.forum.feature.world.WorldScreen

object Routes {
    const val Main = "main"
    const val Posts = "main/posts"
    const val Guilds = "main/guilds"
    const val Journal = "main/journal"
    const val Profile = "main/profile"

    const val Settings = "settings"
    const val Account = "settings/account"
    const val Theme = "settings/theme"
    const val Update = "settings/update"
    const val About = "settings/about"
    const val Security = "settings/security"

    const val FunctionNav = "function-nav"
    const val Report = "report/{postId}"
    const val PostDetail = "post/{postId}"
    const val Compose = "compose?draftId={draftId}&guild={guildSlug}"
    const val Drafts = "drafts"
    const val Search = "search"
    const val ArticleDetail = "article/{articleId}"
    const val Articles = "articles"
    const val User = "user/{userId}"
    const val Relations = "relations/{userId}?tab={tab}"

    const val Messages = "messages"
    const val Chat = "messages/chat"
    const val World = "world"

    const val GuildDetail = "guild/{slug}"
    const val GuildJoin = "guild/{slug}/join"
    const val GuildProgress = "guild/{slug}/progress"
    const val GuildIntro = "guild/{slug}/intro"
    const val GuildLeader = "guild/{slug}/leader"
    const val GuildMembers = "guild/{slug}/members"
    const val JournalDetail = "journal/{issueId}"
    const val JournalSubmit = "journal/submit?id={submissionId}"
    const val JournalMine = "journal/mine"

    const val Characters = "characters"
    const val CharacterDetail = "character/{characterId}"
    const val CharacterEdit = "character/{characterId}/edit"
    const val CharacterBatch = "character/batch"
    const val CharacterBatchRules = "character/batch/rules"

    const val Feedback = "feedback"
    const val FeedbackSubmit = "feedback/submit"
    const val Guides = "guides"
    const val GuideDetail = "guide/{guideId}"
    const val Changelogs = "changelogs"

    fun guildDetail(slug: String) = "guild/${android.net.Uri.encode(slug)}"
    fun guildJoin(slug: String) = "guild/${android.net.Uri.encode(slug)}/join"
    fun guildProgress(slug: String) = "guild/${android.net.Uri.encode(slug)}/progress"
    fun guildIntro(slug: String) = "guild/${android.net.Uri.encode(slug)}/intro"
    fun guildLeader(slug: String) = "guild/${android.net.Uri.encode(slug)}/leader"
    fun guildMembers(slug: String) = "guild/${android.net.Uri.encode(slug)}/members"
    fun journalDetail(id: Long) = "journal/$id"
    fun journalSubmit(id: Long? = null) = if (id == null) "journal/submit" else "journal/submit?id=$id"
    fun report(postId: String) = "report/${android.net.Uri.encode(postId)}"
    fun postDetail(id: String) = "post/${android.net.Uri.encode(id)}"
    fun compose(draftId: String? = null, guildSlug: String? = null): String {
        val query = buildList {
            if (!draftId.isNullOrBlank()) add("draftId=${android.net.Uri.encode(draftId)}")
            if (!guildSlug.isNullOrBlank()) add("guild=${android.net.Uri.encode(guildSlug)}")
        }.joinToString("&")
        return if (query.isBlank()) "compose" else "compose?$query"
    }
    fun articleDetail(id: String) = "article/${android.net.Uri.encode(id)}"
    fun user(id: String) = "user/${android.net.Uri.encode(id)}"
    fun relations(userId: String, tab: String) = "relations/${android.net.Uri.encode(userId)}?tab=$tab"
    fun characterDetail(id: String) = "character/${android.net.Uri.encode(id)}"
    fun characterEdit(id: String) = "character/${android.net.Uri.encode(id)}/edit"
    fun guideDetail(id: String) = "guide/${android.net.Uri.encode(id)}"
}

@Composable
fun MainShell(
    container: AppContainer,
    deepLinkPostId: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val isMain = route?.startsWith("main/") == true
    val selected = when (route) {
        Routes.Guilds -> YjMainTab.Guilds
        Routes.Journal -> YjMainTab.Journal
        Routes.Profile -> YjMainTab.Profile
        else -> YjMainTab.Posts
    }
    var publishSheet by remember { mutableStateOf(false) }

    LaunchedEffect(deepLinkPostId) {
        val target = deepLinkPostId?.takeIf { it.isNotBlank() }
        if (target != null) {
            nav.navigate(Routes.postDetail(target))
            onDeepLinkConsumed()
        }
    }

    fun openTab(target: YjMainTab) {
        val targetRoute = when (target) {
            YjMainTab.Posts -> Routes.Posts
            YjMainTab.Guilds -> Routes.Guilds
            YjMainTab.Journal -> Routes.Journal
            YjMainTab.Profile -> Routes.Profile
        }
        if (route == targetRoute) return
        nav.navigate(targetRoute) {
            popUpTo(Routes.Main) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openUser(id: String) {
        if (id.isNotBlank()) nav.navigate(Routes.user(id))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            NavHost(navController = nav, startDestination = Routes.Main) {
                navigation(startDestination = Routes.Posts, route = Routes.Main) {
                    composable(Routes.Posts) {
                        PostsScreen(
                            container = container,
                            onOpenPost = { nav.navigate(Routes.postDetail(it)) },
                            onOpenGuild = { nav.navigate(Routes.guildDetail(it)) },
                            onOpenJournal = { nav.navigate(Routes.journalDetail(it)) },
                            onOpenArticle = { nav.navigate(Routes.articleDetail(it)) },
                            onOpenReport = { nav.navigate(Routes.report(it)) },
                            onOpenFunctionNav = { nav.navigate(Routes.FunctionNav) },
                            onOpenSearch = { nav.navigate(Routes.Search) },
                            onOpenMessages = { nav.navigate(Routes.Messages) },
                            onOpenUser = ::openUser,
                        )
                    }
                    composable(Routes.Guilds) {
                        GuildsScreen(
                            container = container,
                            onOpenGuild = { nav.navigate(Routes.guildDetail(it)) },
                        )
                    }
                    composable(Routes.Journal) {
                        JournalTabScreen(
                            container = container,
                            onOpenIssue = { nav.navigate(Routes.journalDetail(it)) },
                            onOpenSubmit = { nav.navigate(Routes.journalSubmit()) },
                            onOpenMine = { nav.navigate(Routes.JournalMine) },
                        )
                    }
                    composable(Routes.Profile) {
                        ProfileScreen(
                            container = container,
                            onOpenSettings = { nav.navigate(Routes.Settings) },
                            onOpenMessages = { nav.navigate(Routes.Messages) },
                            onOpenMyProfile = { nav.navigate(Routes.user(it)) },
                            onOpenCharacters = { nav.navigate(Routes.Characters) },
                            onOpenFeedback = { nav.navigate(Routes.Feedback) },
                            onOpenGuides = { nav.navigate(Routes.Guides) },
                            onOpenChangelogs = { nav.navigate(Routes.Changelogs) },
                            onOpenSubmissions = { nav.navigate(Routes.JournalMine) },
                            onOpenSecurity = { nav.navigate(Routes.Security) },
                        )
                    }
                }

                composable(Routes.Settings) {
                    SettingsScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenAccount = { nav.navigate(Routes.Account) },
                        onOpenTheme = { nav.navigate(Routes.Theme) },
                        onOpenUpdate = { nav.navigate(Routes.Update) },
                        onOpenAbout = { nav.navigate(Routes.About) },
                    )
                }
                composable(Routes.Account) {
                    AccountEditScreen(container = container, onBack = { nav.popBackStack() })
                }
                composable(Routes.Theme) {
                    ThemeScreen(container = container, onBack = { nav.popBackStack() })
                }
                composable(Routes.About) {
                    AboutScreen(container = container, onBack = { nav.popBackStack() })
                }
                composable(Routes.Update) {
                    UpdateScreen(container = container, onBack = { nav.popBackStack() })
                }
                composable(Routes.Security) {
                    SecurityScreen(container = container, onBack = { nav.popBackStack() }, onLoggedOut = {})
                }
                composable(Routes.FunctionNav) {
                    FunctionNavScreen(
                        onBack = { nav.popBackStack() },
                        onOpenWorld = { nav.navigate(Routes.World) },
                        onOpenGuilds = {
                            nav.popBackStack()
                            nav.navigate(Routes.Guilds)
                        },
                        onOpenJournal = {
                            nav.popBackStack()
                            nav.navigate(Routes.Journal)
                        },
                        onOpenArticles = { nav.navigate(Routes.Articles) },
                        onOpenMessages = { nav.navigate(Routes.Messages) },
                        onOpenJournalSubmit = { nav.navigate(Routes.journalSubmit()) },
                        onOpenMySubmissions = { nav.navigate(Routes.JournalMine) },
                        onOpenCharacters = { nav.navigate(Routes.Characters) },
                        onOpenFeedback = { nav.navigate(Routes.Feedback) },
                        onOpenFeedbackSubmit = { nav.navigate(Routes.FeedbackSubmit) },
                        onOpenGuides = { nav.navigate(Routes.Guides) },
                        onOpenChangelogs = { nav.navigate(Routes.Changelogs) },
                        onOpenAbout = { nav.navigate(Routes.About) },
                    )
                }
                composable(Routes.Search) {
                    SearchScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenPost = { nav.navigate(Routes.postDetail(it)) },
                        onOpenUser = ::openUser,
                        onOpenArticle = { nav.navigate(Routes.articleDetail(it)) },
                        onOpenCharacter = { nav.navigate(Routes.characterDetail(it)) },
                    )
                }

                composable(
                    route = Routes.PostDetail,
                    arguments = listOf(navArgument("postId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    PostDetailScreen(
                        container = container,
                        postId = backStackEntry.arguments?.getString("postId").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onOpenUser = ::openUser,
                        onOpenReport = { nav.navigate(Routes.report(it)) },
                    )
                }
                composable(
                    route = Routes.Compose,
                    arguments = listOf(
                        navArgument("draftId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("guildSlug") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { backStackEntry ->
                    PostComposeScreen(
                        container = container,
                        draftId = backStackEntry.arguments?.getString("draftId"),
                        guildSlug = backStackEntry.arguments?.getString("guildSlug"),
                        onBack = { nav.popBackStack() },
                        onPublished = { id ->
                            // 弹掉编辑器，避免返回时回到已发布的空编辑器。
                            nav.popBackStack()
                            nav.navigate(Routes.postDetail(id))
                        },
                        onOpenDrafts = { nav.navigate(Routes.Drafts) },
                    )
                }
                composable(Routes.Drafts) {
                    DraftListScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenDraft = { id -> nav.navigate(Routes.compose(draftId = id)) },
                    )
                }

                composable(
                    route = Routes.ArticleDetail,
                    arguments = listOf(navArgument("articleId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    ArticleDetailScreen(
                        container = container,
                        articleId = backStackEntry.arguments?.getString("articleId").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onOpenGuild = { nav.navigate(Routes.guildDetail(it)) },
                        onOpenUser = ::openUser,
                    )
                }
                composable(Routes.Articles) {
                    ArticleListScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenArticle = { nav.navigate(Routes.articleDetail(it)) },
                    )
                }

                composable(
                    route = Routes.User,
                    arguments = listOf(navArgument("userId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    UserProfileScreen(
                        container = container,
                        userId = backStackEntry.arguments?.getString("userId").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onOpenPost = { nav.navigate(Routes.postDetail(it)) },
                        onOpenArticle = { nav.navigate(Routes.articleDetail(it)) },
                        onOpenCharacter = { nav.navigate(Routes.characterDetail(it)) },
                        onOpenRelations = { id, tab -> nav.navigate(Routes.relations(id, tab)) },
                        onOpenSettings = { nav.navigate(Routes.Account) },
                        onOpenMessages = { nav.navigate(Routes.Messages) },
                    )
                }
                composable(
                    route = Routes.Relations,
                    arguments = listOf(
                        navArgument("userId") { type = NavType.StringType },
                        navArgument("tab") {
                            type = NavType.StringType
                            defaultValue = "following"
                        },
                    ),
                ) { backStackEntry ->
                    FollowListScreen(
                        container = container,
                        userId = backStackEntry.arguments?.getString("userId").orEmpty(),
                        initialTab = backStackEntry.arguments?.getString("tab") ?: "following",
                        onBack = { nav.popBackStack() },
                        onOpenUser = ::openUser,
                    )
                }

                composable(Routes.Messages) {
                    MessagesScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenPost = { nav.navigate(Routes.postDetail(it)) },
                        onOpenWorld = { nav.navigate(Routes.World) },
                        onOpenUser = ::openUser,
                        onOpenChat = { nav.navigate(Routes.Chat) },
                    )
                }
                composable(Routes.Chat) {
                    ChatScreen(container = container, onBack = { nav.popBackStack() })
                }
                composable(Routes.World) {
                    WorldScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenUser = ::openUser,
                    )
                }

                composable(
                    route = Routes.Report,
                    arguments = listOf(navArgument("postId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    ReportScreen(
                        container = container,
                        postId = backStackEntry.arguments?.getString("postId").orEmpty(),
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Routes.GuildDetail,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType }),
                ) { backStackEntry ->
                    val slug = backStackEntry.arguments?.getString("slug").orEmpty()
                    GuildDetailScreen(
                        container = container,
                        slug = slug,
                        onBack = { nav.popBackStack() },
                        onOpenJoin = { nav.navigate(Routes.guildJoin(it)) },
                        onOpenProgress = { nav.navigate(Routes.guildProgress(it)) },
                        onOpenReport = { nav.navigate(Routes.report(it)) },
                        onOpenPost = { nav.navigate(Routes.postDetail(it)) },
                        onOpenIntro = { nav.navigate(Routes.guildIntro(it)) },
                        onOpenLeader = { nav.navigate(Routes.guildLeader(it)) },
                        onOpenMembers = { nav.navigate(Routes.guildMembers(it)) },
                        onOpenUser = ::openUser,
                        onOpenCompose = { nav.navigate(Routes.compose(guildSlug = it)) },
                    )
                }
                composable(
                    route = Routes.GuildJoin,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType }),
                ) { backStackEntry ->
                    GuildJoinScreen(
                        container = container,
                        slug = backStackEntry.arguments?.getString("slug").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onSubmitted = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Routes.GuildProgress,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType }),
                ) { backStackEntry ->
                    GuildProgressScreen(
                        container = container,
                        slug = backStackEntry.arguments?.getString("slug").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onCancelled = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Routes.GuildIntro,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType }),
                ) { backStackEntry ->
                    GuildIntroScreen(
                        container = container,
                        slug = backStackEntry.arguments?.getString("slug").orEmpty(),
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Routes.GuildLeader,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType }),
                ) { backStackEntry ->
                    GuildLeaderScreen(
                        container = container,
                        slug = backStackEntry.arguments?.getString("slug").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onOpenUser = ::openUser,
                    )
                }
                composable(
                    route = Routes.GuildMembers,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType }),
                ) { backStackEntry ->
                    GuildMembersScreen(
                        container = container,
                        slug = backStackEntry.arguments?.getString("slug").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onOpenUser = ::openUser,
                        onOpenCharacter = { nav.navigate(Routes.characterDetail(it)) },
                    )
                }

                composable(
                    route = Routes.JournalDetail,
                    arguments = listOf(navArgument("issueId") { type = NavType.LongType }),
                ) { backStackEntry ->
                    JournalDetailScreen(
                        container = container,
                        issueId = backStackEntry.arguments?.getLong("issueId") ?: 0L,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Routes.JournalSubmit,
                    arguments = listOf(
                        navArgument("submissionId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { backStackEntry ->
                    JournalSubmitScreen(
                        container = container,
                        submissionId = backStackEntry.arguments?.getString("submissionId")?.toLongOrNull(),
                        onBack = { nav.popBackStack() },
                        onSubmitted = { nav.popBackStack() },
                    )
                }
                composable(Routes.JournalMine) {
                    MySubmissionsScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onEdit = { nav.navigate(Routes.journalSubmit(it)) },
                    )
                }

                composable(Routes.Characters) {
                    CharactersScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenCharacter = { nav.navigate(Routes.characterDetail(it)) },
                        onOpenBatch = { nav.navigate(Routes.CharacterBatch) },
                    )
                }
                composable(
                    route = Routes.CharacterDetail,
                    arguments = listOf(navArgument("characterId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    val id = backStackEntry.arguments?.getString("characterId").orEmpty()
                    CharacterDetailScreen(
                        container = container,
                        characterId = id,
                        onBack = { nav.popBackStack() },
                        onOpenUser = ::openUser,
                        onEdit = { nav.navigate(Routes.characterEdit(it)) },
                    )
                }
                composable(
                    route = Routes.CharacterEdit,
                    arguments = listOf(navArgument("characterId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    CharacterEditScreen(
                        container = container,
                        characterId = backStackEntry.arguments?.getString("characterId").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onSaved = { id ->
                            nav.popBackStack()
                            nav.navigate(Routes.characterDetail(id))
                        },
                    )
                }
                composable(Routes.CharacterBatch) {
                    CharacterBatchScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenRules = { nav.navigate(Routes.CharacterBatchRules) },
                        onOpenCharacter = { nav.navigate(Routes.characterDetail(it)) },
                    )
                }
                composable(Routes.CharacterBatchRules) {
                    CharacterBatchRulesScreen(onBack = { nav.popBackStack() })
                }

                composable(Routes.Feedback) {
                    FeedbackScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenSubmit = { nav.navigate(Routes.FeedbackSubmit) },
                    )
                }
                composable(Routes.FeedbackSubmit) {
                    FeedbackSubmitScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onSubmitted = { nav.popBackStack() },
                    )
                }
                composable(Routes.Guides) {
                    GuidesScreen(
                        container = container,
                        onBack = { nav.popBackStack() },
                        onOpenGuide = { nav.navigate(Routes.guideDetail(it)) },
                    )
                }
                composable(
                    route = Routes.GuideDetail,
                    arguments = listOf(navArgument("guideId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    GuideDetailScreen(
                        container = container,
                        guideId = backStackEntry.arguments?.getString("guideId").orEmpty(),
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(Routes.Changelogs) {
                    ChangelogScreen(container = container, onBack = { nav.popBackStack() })
                }
            }
        }

        if (isMain) {
            YjBottomBar(
                selected = selected,
                onSelect = ::openTab,
                onPlusClick = { publishSheet = true },
            )
        }

        YjBottomSheet(visible = publishSheet, onDismiss = { publishSheet = false }) {
            YjSheetAction(
                title = "发帖",
                subtitle = "发到公共空间或你所在的会馆",
                onClick = {
                    publishSheet = false
                    nav.navigate(Routes.compose())
                },
            )
            YjSheetAction(
                title = "写世界频道",
                subtitle = "和在线的人即时聊两句",
                onClick = {
                    publishSheet = false
                    nav.navigate(Routes.World)
                },
            )
            YjSheetAction(
                title = "论坛报投稿",
                subtitle = "把你的稿子交给编辑部",
                onClick = {
                    publishSheet = false
                    nav.navigate(Routes.journalSubmit())
                },
            )
        }

        AppUpdateHost(container)
    }
}
