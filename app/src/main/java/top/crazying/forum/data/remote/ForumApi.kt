package top.crazying.forum.data.remote

import retrofit2.http.GET
import retrofit2.http.Query
import top.crazying.forum.data.remote.dto.GuildsResponse

interface ForumApi {

    @GET("guilds")
    suspend fun guilds(
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int,
    ): GuildsResponse
}
