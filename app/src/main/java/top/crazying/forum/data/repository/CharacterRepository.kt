package top.crazying.forum.data.repository

import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.CharacterBatchCreateResponse
import top.crazying.forum.data.remote.dto.CharacterBatchPreviewResponse
import top.crazying.forum.data.remote.dto.CharacterBatchRequest
import top.crazying.forum.data.remote.dto.CharacterDetailResponse
import top.crazying.forum.data.remote.dto.CharacterDraftResponse
import top.crazying.forum.data.remote.dto.CharacterListResponse
import top.crazying.forum.data.remote.dto.CharacterPayloadDto
import top.crazying.forum.data.remote.dto.CharacterQuotaResponse

class CharacterRepository(private val api: ForumApi) {

    suspend fun mine(): CharacterListResponse {
        val response = apiCall { api.myCharacters() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun byUser(userId: String): CharacterListResponse {
        val response = apiCall { api.userCharacters(userId) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun search(keyword: String = "", page: Int = 1): CharacterListResponse {
        val response = apiCall { api.searchCharacters(keyword, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun quota(): CharacterQuotaResponse {
        val response = apiCall { api.characterQuota() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun create(): CharacterDetailResponse {
        val response = apiCall { api.createCharacter() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun detail(id: String): CharacterDetailResponse {
        val response = apiCall { api.characterDetail(id) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun saveDraft(id: String, payload: CharacterPayloadDto): CharacterDraftResponse {
        val response = apiCall { api.saveCharacterDraft(id, payload) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun discardDraft(id: String) {
        val response = apiCall { api.discardCharacterDraft(id) }
        requireSuccess(response.success, response.message)
    }

    suspend fun publish(id: String, payload: CharacterPayloadDto): CharacterDetailResponse {
        val response = apiCall { api.publishCharacter(id, payload) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun like(id: String): Pair<Boolean, Int> {
        val response = apiCall { api.likeCharacter(id) }
        requireSuccess(response.success, response.message)
        return response.liked to response.likes
    }

    suspend fun delete(id: String) {
        val response = apiCall { api.deleteCharacter(id) }
        requireSuccess(response.success, response.message)
    }

    suspend fun batchPreview(content: String): CharacterBatchPreviewResponse {
        val response = apiCall { api.characterBatchPreview(CharacterBatchRequest(content)) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun batchCreate(content: String, token: String): CharacterBatchCreateResponse {
        val response = apiCall { api.characterBatchCreate(CharacterBatchRequest(content, token)) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

}
