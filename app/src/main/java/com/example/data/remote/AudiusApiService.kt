package com.example.data.remote

import com.example.data.model.Track
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AudiusTracksResponse(
    @Json(name = "data") val data: List<AudiusTrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AudiusTrackDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "genre") val genre: String? = null,
    @Json(name = "mood") val mood: String? = null,
    @Json(name = "duration") val duration: Int? = null,
    @Json(name = "play_count") val playCount: Long? = null,
    @Json(name = "artwork") val artwork: AudiusArtworkDto? = null,
    @Json(name = "user") val user: AudiusUserDto? = null,
    @Json(name = "is_streamable") val isStreamable: Boolean? = true,
)

@JsonClass(generateAdapter = true)
data class AudiusArtworkDto(
    @Json(name = "150x150") val small: String? = null,
    @Json(name = "480x480") val medium: String? = null,
    @Json(name = "1000x1000") val large: String? = null,
)

@JsonClass(generateAdapter = true)
data class AudiusUserDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "handle") val handle: String? = null,
)

interface AudiusApiService {
    @GET("v1/tracks/trending")
    suspend fun getTrendingTracks(
        @Query("genre") genre: String? = null,
        @Query("time") time: String? = "week",
        @Query("limit") limit: Int = 35,
        @Query("app_name") appName: String = APP_NAME,
    ): AudiusTracksResponse

    @GET("v1/tracks/trending/underground")
    suspend fun getUndergroundTrendingTracks(
        @Query("limit") limit: Int = 35,
        @Query("app_name") appName: String = APP_NAME,
    ): AudiusTracksResponse

    @GET("v1/tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("limit") limit: Int = 35,
        @Query("app_name") appName: String = APP_NAME,
    ): AudiusTracksResponse

    companion object {
        const val APP_NAME = "PulseWave"
        const val PRIMARY_BASE_URL = "https://api.audius.co/"
        const val FALLBACK_BASE_URL = "https://discoveryprovider.audius.co/"

        fun buildStreamUrl(baseUrl: String, trackId: String): String {
            val normalizedBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            return "${normalizedBase}v1/tracks/$trackId/stream?app_name=$APP_NAME"
        }
    }
}

fun AudiusTrackDto.toDomain(baseUrl: String): Track? {
    val safeId = id?.takeIf { it.isNotBlank() } ?: return null
    val safeTitle = title?.takeIf { it.isNotBlank() } ?: return null
    if (isStreamable == false) return null
    val art = artwork?.medium ?: artwork?.large ?: artwork?.small
    return Track(
        id = safeId,
        title = safeTitle.trim(),
        artistName = user?.name?.takeIf { it.isNotBlank() }?.trim() ?: "Independent Artist",
        artistHandle = user?.handle?.takeIf { it.isNotBlank() }?.trim() ?: "",
        genre = genre?.takeIf { it.isNotBlank() }?.trim() ?: "Electronic",
        mood = mood?.takeIf { it.isNotBlank() }?.trim(),
        durationSeconds = (duration ?: 0).coerceAtLeast(0),
        playCount = (playCount ?: 0L).coerceAtLeast(0L),
        remoteArtworkUrl = art,
        streamUrl = AudiusApiService.buildStreamUrl(baseUrl, safeId),
    )
}

class AudiusNetworkClient {
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    val primaryService: AudiusApiService = createService(AudiusApiService.PRIMARY_BASE_URL)
    val fallbackService: AudiusApiService = createService(AudiusApiService.FALLBACK_BASE_URL)

    private fun createService(baseUrl: String): AudiusApiService {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(AudiusApiService::class.java)
    }

    suspend fun fetchWithFallback(
        call: suspend (AudiusApiService, String) -> List<Track>
    ): List<Track> {
        return try {
            call(primaryService, AudiusApiService.PRIMARY_BASE_URL)
        } catch (_: Exception) {
            call(fallbackService, AudiusApiService.FALLBACK_BASE_URL)
        }
    }
}
