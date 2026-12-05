package top.crazying.forum.feature.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import top.crazying.forum.core.ui.theme.YjTheme
import top.crazying.forum.domain.model.Guild

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsGuildNameAndIntro() {
        composeRule.setContent {
            YjTheme {
                HomeScreen(
                    state = HomeUiState(
                        guilds = listOf(
                            Guild(
                                id = 1,
                                slug = "hehai",
                                name = "河海会馆",
                                intro = "海纳百川",
                                themeColor = "#1677ff",
                                memberCount = 3,
                            ),
                        ),
                    ),
                    onRefresh = {},
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithText("河海会馆").assertIsDisplayed()
        composeRule.onNodeWithText("海纳百川").assertIsDisplayed()
        composeRule.onNodeWithText("3 位成员").assertIsDisplayed()
    }
}
