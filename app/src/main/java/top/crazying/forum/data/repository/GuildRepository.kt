package top.crazying.forum.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.toDomain
import top.crazying.forum.domain.model.Guild

interface GuildRepository {
    suspend fun fetchGuilds(): Result<List<Guild>>
}

class DefaultGuildRepository(
    private val api: ForumApi,
) : GuildRepository {

    override suspend fun fetchGuilds(): Result<List<Guild>> = withContext(Dispatchers.IO) {
        runCatching { api.guilds(page = 1, pageSize = 50).guilds.map { it.toDomain() } }
    }
}
