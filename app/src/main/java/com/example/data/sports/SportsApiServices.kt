package com.example.data.sports

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class CricApiResponse(
    val status: String? = null,
    val data: List<CricApiMatchDto>? = null
)

@JsonClass(generateAdapter = true)
data class CricApiMatchDto(
    val id: String? = null,
    val name: String? = null,
    val matchType: String? = null,
    val status: String? = null,
    val teams: List<String>? = null,
    val score: List<CricApiScoreDto>? = null,
    val matchStarted: Boolean? = null,
    val matchEnded: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class CricApiScoreDto(
    val r: Int? = null,
    val w: Int? = null,
    val o: Double? = null,
    val inning: String? = null
)

interface CricketApiService {
    @GET("v1/currentMatches")
    suspend fun getCurrentMatches(
        @Query("apikey") apiKey: String,
        @Query("offset") offset: Int = 0
    ): CricApiResponse
}

@JsonClass(generateAdapter = true)
data class ApiFootballResponse(
    val response: List<ApiFootballFixtureDto>? = null
)

@JsonClass(generateAdapter = true)
data class ApiFootballFixtureDto(
    val fixture: ApiFootballFixtureMeta? = null,
    val league: ApiFootballLeague? = null,
    val teams: ApiFootballTeams? = null,
    val goals: ApiFootballGoals? = null,
    val events: List<ApiFootballEventDto>? = null
)

@JsonClass(generateAdapter = true)
data class ApiFootballFixtureMeta(
    val id: Long? = null,
    val status: ApiFootballStatus? = null
)

@JsonClass(generateAdapter = true)
data class ApiFootballStatus(
    val short: String? = null,
    val long: String? = null,
    val elapsed: Int? = null
)

@JsonClass(generateAdapter = true)
data class ApiFootballLeague(
    val name: String? = null,
    val country: String? = null
)

@JsonClass(generateAdapter = true)
data class ApiFootballTeams(
    val home: ApiFootballTeam? = null,
    val away: ApiFootballTeam? = null
)

@JsonClass(generateAdapter = true)
data class ApiFootballTeam(
    val name: String? = null
)

@JsonClass(generateAdapter = true)
data class ApiFootballGoals(
    val home: Int? = null,
    val away: Int? = null
)

@JsonClass(generateAdapter = true)
data class ApiFootballEventDto(
    val time: ApiFootballEventTime? = null,
    val team: ApiFootballTeam? = null,
    val player: ApiFootballPlayer? = null,
    val type: String? = null,
    val detail: String? = null
)

@JsonClass(generateAdapter = true)
data class ApiFootballEventTime(
    val elapsed: Int? = null
)

@JsonClass(generateAdapter = true)
data class ApiFootballPlayer(
    val name: String? = null
)

interface FootballApiService {
    @GET("fixtures")
    suspend fun getLiveFixtures(
        @Header("x-apisports-key") apiKey: String,
        @Query("live") live: String = "all"
    ): ApiFootballResponse
}
