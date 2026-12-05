package top.crazying.forum.data.repository

import kotlinx.coroutines.CancellationException
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.toDomain
import top.crazying.forum.domain.model.Guild

interface GuildRepository {
    suspend fun fetchGuilds(): Result<List<Guild>>
}

/** 服务端返回 success=false 时的错误（携带稳定 code/message）。 */
class GuildLoadException(
    val code: String? = null,
    override val message: String? = null,
) : Exception(message)

class DefaultGuildRepository(
    private val api: ForumApi,
) : GuildRepository {

    override suspend fun fetchGuilds(): Result<List<Guild>> =
        try {
            val response = api.guilds(page = 1, pageSize = 50)
            if (response.success) {
                Result.success(response.guilds.map { it.toDomain() })
            } else {
                Result.failure(GuildLoadException(code = response.code, message = response.message))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
