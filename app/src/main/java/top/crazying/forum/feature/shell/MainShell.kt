package top.crazying.forum.feature.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import top.crazying.forum.core.ui.components.YjBottomBar
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjMainTab
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.guilds.GuildDetailScreen
import top.crazying.forum.feature.guilds.GuildJoinScreen
import top.crazying.forum.feature.guilds.GuildProgressScreen
import top.crazying.forum.feature.guilds.GuildsScreen
import top.crazying.forum.feature.newspaper.JournalDetailScreen
import top.crazying.forum.feature.newspaper.JournalTabScreen
import top.crazying.forum.feature.profile.AboutScreen
import top.crazying.forum.feature.profile.AccountEditScreen
import top.crazying.forum.feature.profile.ProfileScreen
import top.crazying.forum.feature.profile.SettingsScreen
import top.crazying.forum.feature.profile.ThemeScreen
import top.crazying.forum.feature.posts.FunctionNavScreen
import top.crazying.forum.feature.posts.PostsScreen
import top.crazying.forum.feature.posts.ReportScreen
import top.crazying.forum.feature.update.AppUpdateHost
import top.crazying.forum.feature.update.UpdateScreen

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
    const val FunctionNav = "function-nav"
    const val Report = "report/{postId}"
    const val GuildDetail = "guild/{slug}"
    const val GuildJoin = "guild/{slug}/join"
    const val GuildProgress = "guild/{slug}/progress"
    const val JournalDetail = "journal/{issueId}"

    fun guildDetail(slug: String) = "guild/${android.net.Uri.encode(slug)}"
    fun guildJoin(slug: String) = "guild/${android.net.Uri.encode(slug)}/join"
    fun guildProgress(slug: String) = "guild/${android.net.Uri.encode(slug)}/progress"
    fun journalDetail(id: Long) = "journal/$id"
    fun report(postId: String) = "report/${android.net.Uri.encode(postId)}"
}

@Composable
fun MainShell(container: AppContainer) {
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

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            NavHost(navController = nav, startDestination = Routes.Main) {
                navigation(startDestination = Routes.Posts, route = Routes.Main) {
                    composable(Routes.Posts) {
                        PostsScreen(
                            container = container,
                            onOpenGuild = { slug -> nav.navigate(Routes.guildDetail(slug)) },
                            onOpenJournal = { id -> nav.navigate(Routes.journalDetail(id)) },
                            onOpenReport = { postId -> nav.navigate(Routes.report(postId)) },
                            onOpenFunctionNav = { nav.navigate(Routes.FunctionNav) },
                        )
                    }
                    composable(Routes.Guilds) {
                        GuildsScreen(
                            container = container,
                            onOpenGuild = { slug -> nav.navigate(Routes.guildDetail(slug)) },
                        )
                    }
                    composable(Routes.Journal) {
                        JournalTabScreen(
                            container = container,
                            onOpenIssue = { id -> nav.navigate(Routes.journalDetail(id)) },
                        )
                    }
                    composable(Routes.Profile) {
                        ProfileScreen(
                            container = container,
                            onOpenSettings = { nav.navigate(Routes.Settings) },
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
                composable(Routes.FunctionNav) {
                    FunctionNavScreen(container = container, onBack = { nav.popBackStack() })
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
                    )
                }
                composable(
                    route = Routes.GuildJoin,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType }),
                ) { backStackEntry ->
                    val slug = backStackEntry.arguments?.getString("slug").orEmpty()
                    GuildJoinScreen(
                        container = container,
                        slug = slug,
                        onBack = { nav.popBackStack() },
                        onSubmitted = { nav.popBackStack() },
                    )
                }
                composable(
                    route = Routes.GuildProgress,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType }),
                ) { backStackEntry ->
                    val slug = backStackEntry.arguments?.getString("slug").orEmpty()
                    GuildProgressScreen(
                        container = container,
                        slug = slug,
                        onBack = { nav.popBackStack() },
                        onCancelled = { nav.popBackStack() },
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
            }
        }

        if (isMain) {
            YjBottomBar(
                selected = selected,
                onSelect = ::openTab,
                onPlusClick = { container.toast.warning("发布功能敬请期待") },
            )
        }

        AppUpdateHost(container)
    }
}

@Composable
private fun PlaceholderScreen(title: String, message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        YjText(
            text = title,
            style = YjDesign.typography.title,
            color = YjDesign.colors.textPrimary,
            modifier = Modifier.padding(top = 12.dp),
        )
        YjEmpty(text = message, modifier = Modifier.fillMaxSize())
    }
}
