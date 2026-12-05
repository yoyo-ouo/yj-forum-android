package top.crazying.forum.feature.home

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import top.crazying.forum.data.repository.GuildRepository
import top.crazying.forum.domain.model.Guild

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `load success exposes guilds`() = runTest(mainDispatcherRule.testDispatcher) {
        val repository = FakeGuildRepository(Result.success(listOf(sampleGuild)))

        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(listOf("河海会馆"), viewModel.state.value.guilds.map { it.name })
        assertNull(viewModel.state.value.errorMessage)
    }

    @Test
    fun `load failure exposes error message`() = runTest(mainDispatcherRule.testDispatcher) {
        val repository = FakeGuildRepository(Result.failure(IllegalStateException("网络错误")))

        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.guilds.isEmpty())
        assertEquals("网络错误", viewModel.state.value.errorMessage)
    }

    @Test
    fun `refresh reloads data`() = runTest(mainDispatcherRule.testDispatcher) {
        val repository = FakeGuildRepository(Result.success(listOf(sampleGuild)))
        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()

        viewModel.onIntent(HomeIntent.Refresh)
        advanceUntilIdle()

        assertEquals(2, repository.calls)
        assertEquals(1, viewModel.state.value.guilds.size)
    }

    private companion object {
        val sampleGuild = Guild(
            id = 1,
            slug = "hehai",
            name = "河海会馆",
            intro = "海纳百川，河湖融融",
            themeColor = "#1677ff",
            memberCount = 3,
        )
    }

    private class FakeGuildRepository(
        private val result: Result<List<Guild>>,
    ) : GuildRepository {
        var calls: Int = 0
            private set

        override suspend fun fetchGuilds(): Result<List<Guild>> {
            calls += 1
            return result
        }
    }
}
