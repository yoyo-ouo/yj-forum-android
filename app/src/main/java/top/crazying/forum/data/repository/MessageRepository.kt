package top.crazying.forum.data.repository

import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.AllMessagesResponse
import top.crazying.forum.data.remote.dto.ChatListResponse
import top.crazying.forum.data.remote.dto.ChatReadRequest
import top.crazying.forum.data.remote.dto.CommentsMessagesResponse
import top.crazying.forum.data.remote.dto.MarkReadRequest
import top.crazying.forum.data.remote.dto.MentionsMessagesResponse
import top.crazying.forum.data.remote.dto.MessageSummaryResponse
import top.crazying.forum.data.remote.dto.MessagesPageResponse
import top.crazying.forum.data.remote.dto.SendChatRequest
import top.crazying.forum.data.remote.dto.SystemMessagesResponse

class MessageRepository(private val api: ForumApi) {

    suspend fun summary(): MessageSummaryResponse {
        val response = apiCall { api.messageSummary() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun all(
        likesCursor: String? = null,
        commentsCursor: String? = null,
        mentionsCursor: String? = null,
        systemCursor: String? = null,
    ): AllMessagesResponse {
        val response = apiCall {
            api.messagesAll(likesCursor, commentsCursor, mentionsCursor, systemCursor)
        }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun likes(cursor: String? = null): MessagesPageResponse {
        val response = apiCall { api.messageLikes(cursor) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun comments(cursor: String? = null): CommentsMessagesResponse {
        val response = apiCall { api.messageComments(cursor) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun mentions(cursor: String? = null): MentionsMessagesResponse {
        val response = apiCall { api.messageMentions(cursor) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun system(cursor: String? = null): SystemMessagesResponse {
        val response = apiCall { api.messageSystem(cursor) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun chat(cursor: String? = null, limit: Int = 20): ChatListResponse {
        val response = apiCall { api.chatList(cursor, limit) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun sendChat(contentHtml: String) {
        val response = apiCall { api.sendChat(SendChatRequest(contentHtml)) }
        requireSuccess(response.success, response.message)
    }

    suspend fun markChatRead(lastMessageId: Long = 0) {
        val response = apiCall { api.markChatRead(ChatReadRequest(lastMessageId)) }
        requireSuccess(response.success, response.message)
    }

    suspend fun markRead(category: String, lastReadAt: String = "") {
        val response = apiCall { api.markMessagesRead(MarkReadRequest(category, lastReadAt)) }
        requireSuccess(response.success, response.message)
    }
}
