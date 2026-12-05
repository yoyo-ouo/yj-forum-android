package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuildDtoTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Test
    fun `decodes backend payload`() {
        val payload = """
            {"success":true,"guilds":[{"id":1,"uuid":"u-1","slug":"hehai","name":"河海会馆","intro":"海纳百川","theme_color":"#1677ff","member_count":3,"has_logo":false}]}
        """.trimIndent()

        val response = json.decodeFromString<GuildsResponse>(payload)

        assertTrue(response.success)
        assertEquals(1, response.guilds.size)
        assertEquals("hehai", response.guilds[0].slug)
        assertEquals("#1677ff", response.guilds[0].themeColor)
        assertEquals(3, response.guilds[0].memberCount)
    }

    @Test
    fun `missing required field fails loudly`() {
        val result = runCatching {
            json.decodeFromString<GuildsResponse>("""{"guilds":[{"name":"x"}]}""")
        }
        assertTrue(result.exceptionOrNull() is SerializationException)
    }
}
