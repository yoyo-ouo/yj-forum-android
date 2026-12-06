package top.crazying.forum.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import top.crazying.forum.core.net.NetworkJson
import top.crazying.forum.data.remote.dto.CharacterBatchPreviewResponse
import top.crazying.forum.data.remote.dto.CommentsResponse
import top.crazying.forum.data.remote.dto.MessageSummaryResponse
import top.crazying.forum.data.remote.dto.PostDetailResponse
import top.crazying.forum.data.remote.dto.SiteConfigResponse
import top.crazying.forum.data.remote.dto.UserProfileResponse
import top.crazying.forum.data.remote.dto.WorldListResponse

class DtoParsingTest {

    @Test
    fun `post detail parses comments and personal state`() {
        val json = """
            {"success":true,"post":{"id":"p1","title":"标题","content":"<p>正文</p>","content_format":"html",
            "likes":3,"views":10,"user_id":"u1","user_name":"阿幽","guild_id":null,
            "published_at":"2026-12-01T10:00:00Z"},
            "comments":[{"id":"c1","post_id":"p1","content":"你好","parent_id":null,
            "likes":1,"liked_by_me":true,"user_name":"阿幽"}],
            "liked":true,"favorited":false}
        """.trimIndent()
        val response = NetworkJson.decodeFromString<PostDetailResponse>(json)
        assertTrue(response.success)
        assertEquals("p1", response.post?.id)
        assertNull(response.post?.guildId)
        assertEquals(1, response.comments.size)
        assertTrue(response.comments.first().likedByMe)
        assertTrue(response.liked)
        assertFalse(response.favorited)
    }

    @Test
    fun `comments cursor response`() {
        val json = """{"success":true,"comments":[],"has_more":true,"next_cursor":"c9"}"""
        val response = NetworkJson.decodeFromString<CommentsResponse>(json)
        assertTrue(response.hasMore)
        assertEquals("c9", response.nextCursor)
    }

    @Test
    fun `message summary parses five channels`() {
        val json = """{"success":true,"likes":1,"comments":2,"mentions":3,"system":4,"chat":5}"""
        val response = NetworkJson.decodeFromString<MessageSummaryResponse>(json)
        assertEquals(1, response.likes)
        assertEquals(5, response.chat)
    }

    @Test
    fun `world list keeps uuid guild and numeric cursor`() {
        val json = """
            {"success":true,"has_more":true,"next_before_id":42,"items":[
            {"id":7,"sender_id":"u1","sender_name":"阿幽","content":"hi",
            "guild_id":"uuid-1","guild_name":"测试馆","parent":null,
            "created_at":"2026-12-06T12:00:00Z"}]}
        """.trimIndent()
        val response = NetworkJson.decodeFromString<WorldListResponse>(json)
        assertEquals(42L, response.nextBeforeId)
        assertEquals("uuid-1", response.items.first().guildId)
        assertNull(response.items.first().parent)
    }

    @Test
    fun `character batch preview parses quota and token`() {
        val json = """
            {"success":true,"count":2,"within_quota":true,"token":"abc",
            "quota":{"used":1,"max":60,"remaining":59},
            "items":[{"identifier":"a","line":1,"payload":{"name":"甲"}}]}
        """.trimIndent()
        val response = NetworkJson.decodeFromString<CharacterBatchPreviewResponse>(json)
        assertTrue(response.withinQuota)
        assertEquals("abc", response.token)
        assertEquals(59, response.quota?.remaining)
        assertEquals("甲", response.items.first().payload.name)
    }

    @Test
    fun `site config parses announcement and categories`() {
        val json = """
            {"success":true,"data":{"announcement":{"enabled":true,"text":"公告","version":2,"updated_at":"2026-12-01"},
            "newspaper_categories":["散文","考据"],"theme":{"mode":"auto"}}}
        """.trimIndent()
        val response = NetworkJson.decodeFromString<SiteConfigResponse>(json)
        assertTrue(response.data?.announcement?.enabled == true)
        assertEquals("公告", response.data?.announcement?.text)
        assertEquals(2, response.data?.newspaperCategories?.size)
    }

    @Test
    fun `user profile keeps deleted flag`() {
        val json = """{"success":true,"user":{"id":"u1","name":"已注销","deleted":true},
            "stats":{"post_count":1},"follow_stats":{"follower_count":2},"is_self":false}"""
        val response = NetworkJson.decodeFromString<UserProfileResponse>(json)
        assertEquals("u1", response.user?.id)
        assertEquals(1, response.stats?.postCount)
        assertEquals(2, response.followStats?.followerCount)
    }
}
