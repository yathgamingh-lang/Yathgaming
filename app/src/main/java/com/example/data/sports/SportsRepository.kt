package com.example.data.sports

import com.example.BuildConfig
import com.example.domain.model.CricketMatch
import com.example.domain.model.FootballEvent
import com.example.domain.model.FootballMatch
import com.example.domain.model.SportsFeedState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class SportsRepository {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val cricketApi: CricketApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.cricapi.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(CricketApiService::class.java)
    }

    private val footballApi: FootballApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://v3.football.api-sports.io/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FootballApiService::class.java)
    }

    fun isCricketApiConfigured(): Boolean {
        val key = BuildConfig.CRICKET_API_KEY.trim()
        return key.isNotEmpty() && key != "MY_CRICKET_API_KEY"
    }

    fun isFootballApiConfigured(): Boolean {
        val key = BuildConfig.FOOTBALL_API_KEY.trim()
        return key.isNotEmpty() && key != "MY_FOOTBALL_API_KEY"
    }

    suspend fun fetchCricketMatches(): SportsFeedState<CricketMatch> {
        if (!isCricketApiConfigured()) {
            return SportsFeedState(
                items = demoCricketMatches(),
                loading = false,
                isLiveApiConfigured = false,
                sourceLabel = "DEMO MODE • Configure CRICKET_API_KEY for Live Feed"
            )
        }

        return try {
            val response = cricketApi.getCurrentMatches(BuildConfig.CRICKET_API_KEY.trim())
            val mapped = response.data.orEmpty().take(15).mapIndexed { index, dto ->
                val teamA = dto.teams?.getOrNull(0) ?: "Team A"
                val teamB = dto.teams?.getOrNull(1) ?: "Team B"
                val firstScore = dto.score?.getOrNull(0)
                val secondScore = dto.score?.getOrNull(1)
                val latestScore = dto.score?.lastOrNull()
                val runs = latestScore?.r ?: 0
                val overs = latestScore?.o ?: 0.0
                val rr = if (overs > 0.0) "%.2f".format(runs / overs) else "0.00"
                CricketMatch(
                    id = dto.id ?: "cric_$index",
                    seriesName = dto.matchType?.uppercase() ?: "CRICKET",
                    teamA = teamA,
                    teamB = teamB,
                    scoreA = firstScore?.let { "${it.r ?: 0}/${it.w ?: 0} (${it.o ?: 0.0})" } ?: "Yet to bat",
                    scoreB = secondScore?.let { "${it.r ?: 0}/${it.w ?: 0} (${it.o ?: 0.0})" } ?: "Yet to bat",
                    currentInnings = latestScore?.inning ?: "1st Innings",
                    overs = "${latestScore?.o ?: 0.0} ov",
                    wickets = "${latestScore?.w ?: 0} wkts",
                    runRate = rr,
                    statusText = dto.status ?: "Match update",
                    live = (dto.matchStarted == true && dto.matchEnded != true),
                    demoData = false
                )
            }
            SportsFeedState(
                items = mapped,
                loading = false,
                isLiveApiConfigured = true,
                sourceLabel = "LIVE API • CricAPI"
            )
        } catch (e: Exception) {
            SportsFeedState(
                items = demoCricketMatches(),
                loading = false,
                isLiveApiConfigured = true,
                sourceLabel = "FALLBACK DEMO • Live API unavailable",
                errorMessage = e.localizedMessage ?: "Failed to load live cricket matches"
            )
        }
    }

    suspend fun fetchFootballMatches(): SportsFeedState<FootballMatch> {
        if (!isFootballApiConfigured()) {
            return SportsFeedState(
                items = demoFootballMatches(),
                loading = false,
                isLiveApiConfigured = false,
                sourceLabel = "DEMO MODE • Configure FOOTBALL_API_KEY for Live Feed"
            )
        }

        return try {
            val response = footballApi.getLiveFixtures(BuildConfig.FOOTBALL_API_KEY.trim())
            val mapped = response.response.orEmpty().take(15).mapIndexed { index, dto ->
                val elapsed = dto.fixture?.status?.elapsed
                val shortStatus = dto.fixture?.status?.short ?: "LIVE"
                val events = dto.events.orEmpty().takeLast(4).map { ev ->
                    FootballEvent(
                        minute = "${ev.time?.elapsed ?: 0}'",
                        team = ev.team?.name ?: "",
                        detail = listOfNotNull(ev.type, ev.player?.name, ev.detail)
                            .joinToString(" • ")
                    )
                }
                FootballMatch(
                    id = (dto.fixture?.id ?: index.toLong()).toString(),
                    leagueName = dto.league?.name ?: "Football",
                    homeTeam = dto.teams?.home?.name ?: "Home",
                    awayTeam = dto.teams?.away?.name ?: "Away",
                    homeScore = dto.goals?.home ?: 0,
                    awayScore = dto.goals?.away ?: 0,
                    matchTimer = elapsed?.let { "${it}'" } ?: shortStatus,
                    statusText = dto.fixture?.status?.long ?: shortStatus,
                    events = events,
                    live = true,
                    demoData = false
                )
            }
            SportsFeedState(
                items = mapped,
                loading = false,
                isLiveApiConfigured = true,
                sourceLabel = "LIVE API • API-Football"
            )
        } catch (e: Exception) {
            SportsFeedState(
                items = demoFootballMatches(),
                loading = false,
                isLiveApiConfigured = true,
                sourceLabel = "FALLBACK DEMO • Live API unavailable",
                errorMessage = e.localizedMessage ?: "Failed to load live football matches"
            )
        }
    }

    private fun demoCricketMatches(): List<CricketMatch> = listOf(
        CricketMatch(
            id = "demo_cric_1",
            seriesName = "DEMO T20 SHOWCASE",
            teamA = "IND",
            teamB = "AUS",
            scoreA = "186/4 (18.2)",
            scoreB = "Yet to bat",
            currentInnings = "1st Innings (Sample)",
            overs = "18.2 ov",
            wickets = "4 wkts",
            runRate = "10.15",
            statusText = "Sample snapshot — add CRICKET_API_KEY for live scores",
            live = false,
            demoData = true
        ),
        CricketMatch(
            id = "demo_cric_2",
            seriesName = "DEMO ODI SERIES",
            teamA = "ENG",
            teamB = "SA",
            scoreA = "294/8 (50.0)",
            scoreB = "212/5 (36.4)",
            currentInnings = "2nd Innings (Sample)",
            overs = "36.4 ov",
            wickets = "5 wkts",
            runRate = "5.78",
            statusText = "Sample snapshot — 83 runs needed from 80 balls",
            live = false,
            demoData = true
        )
    )

    private fun demoFootballMatches(): List<FootballMatch> = listOf(
        FootballMatch(
            id = "demo_foot_1",
            leagueName = "DEMO PREMIER LEAGUE",
            homeTeam = "Arsenal",
            awayTeam = "Man City",
            homeScore = 2,
            awayScore = 1,
            matchTimer = "68' (Demo)",
            statusText = "Sample snapshot — add FOOTBALL_API_KEY for live scores",
            events = listOf(
                FootballEvent("23'", "Arsenal", "Goal • Saka"),
                FootballEvent("41'", "Man City", "Goal • Haaland"),
                FootballEvent("64'", "Arsenal", "Goal • Odegaard")
            ),
            live = false,
            demoData = true
        ),
        FootballMatch(
            id = "demo_foot_2",
            leagueName = "DEMO CHAMPIONS CUP",
            homeTeam = "Real Madrid",
            awayTeam = "Bayern",
            homeScore = 1,
            awayScore = 1,
            matchTimer = "HT (Demo)",
            statusText = "Sample snapshot — Halftime",
            events = listOf(
                FootballEvent("19'", "Bayern", "Goal • Kane"),
                FootballEvent("39'", "Real Madrid", "Goal • Vinicius Jr")
            ),
            live = false,
            demoData = true
        )
    )
}
