package top.crazying.forum.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.GuildDto
import top.crazying.forum.data.remote.dto.GuildsResponse

class DefaultGuildRepositoryTest {

    @Test
    fun `success maps guild list`() = runTest {
        val api = FakeForumApi(
            response = GuildsResponse(
                success = true,
                guilds = listOf(dto(id = 1, slug = "hehai")),
            ),
        )

        val result = DefaultGuildRepository(api).fetchGuilds()

        assertTrue(result.isSuccess)
        assertEquals(listOf("hehai"), result.getOrThrow().map { it.slug })
    }

    @Test
    fun `success false returns typed failure`() = runTest {
        val api = FakeForumApi(
            response = GuildsResponse(success = false, code = "GUILD_ERROR", message = "查询失败"),
        )

        val result = DefaultGuildRepository(api).fetchGuilds()

        assertTrue(result.isFailure)
        val error = result.exceptionOrNull() as GuildLoadException
        assertEquals("GUILD_ERROR", error.code)
    }

    @Test
    fun `cancellation is rethrown`() = runTest {
        val api = FakeForumApi(error = CancellationException("cancelled"))

        var cancelled = false
        try {
            DefaultGuildRepository(api).fetchGuilds()
        } catch (e: CancellationException) {
            cancelled = true
        }

        assertTrue(cancelled)
    }

    private fun dto(id: Long, slug: String) = GuildDto(
        id = id,
        uuid = "uuid-$id",
        slug = slug,
        name = "会馆 $id",
        intro = "",
        themeColor = "#1677ff",
        memberCount = 3,
    )

    private class FakeForumApi(
        private val response: GuildsResponse = GuildsResponse(),
        private val error: Throwable? = null,
    ) : ForumApi {
        override suspend fun guilds(page: Int, pageSize: Int): GuildsResponse {
            error?.let { throw it }
            return response
        }
    }
}
