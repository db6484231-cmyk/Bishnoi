package com.example.data.model

import java.util.Calendar
import java.util.Locale

data class Track(
    val id: String,
    val title: String,
    val artistName: String,
    val artistHandle: String,
    val artistId: String? = null,
    val albumId: String? = null,
    val albumName: String? = null,
    val language: String = "Hindi",
    val year: String? = null,
    val genre: String = "Indian",
    val mood: String? = null,
    val durationSeconds: Int = 0,
    val playCount: Long = 0L,
    val remoteArtworkUrl: String? = null,
    val streamUrl: String,
    val fallbackStreamUrl: String? = null,
    val localAudioPath: String? = null,
    val localArtworkPath: String? = null,
    val fileSizeBytes: Long = 0L,
    val downloadedAt: Long = 0L,
    val isFavorite: Boolean = false,
) {
    val isDownloaded: Boolean
        get() = !localAudioPath.isNullOrBlank()

    val effectiveArtworkModel: Any?
        get() = localArtworkPath?.takeIf { it.isNotBlank() } ?: remoteArtworkUrl
}

data class AlbumSummary(
    val id: String,
    val name: String,
    val artistName: String,
    val year: String? = null,
    val language: String = "Hindi",
    val artworkUrl: String? = null,
    val songCount: Int = 0,
)

data class AlbumDetail(
    val id: String,
    val name: String,
    val artistName: String,
    val artistId: String? = null,
    val year: String? = null,
    val language: String = "Hindi",
    val artworkUrl: String? = null,
    val playCount: Long = 0L,
    val songs: List<Track> = emptyList(),
)

data class ArtistSummary(
    val id: String,
    val name: String,
    val role: String = "Artist",
    val artworkUrl: String? = null,
)

data class ArtistDetail(
    val id: String,
    val name: String,
    val role: String = "Artist",
    val artworkUrl: String? = null,
    val followerCount: Long = 0L,
    val topSongs: List<Track> = emptyList(),
    val topAlbums: List<AlbumSummary> = emptyList(),
)

data class UserPlaylist(
    val id: Long,
    val name: String,
    val description: String,
    val createdAt: Long,
    val trackCount: Int,
    val coverArtworkUrl: String?,
)

data class PlaylistWithTracks(
    val playlist: UserPlaylist,
    val tracks: List<Track>,
)

enum class ChartCountry(
    val code: String,
    val displayName: String,
    val tagCode: String,
    val fallbackQuery: String,
) {
    INDIA("in", "India", "IN", "Latest Indian Hindi Punjabi Top Hits"),
    USA("us", "United States", "US", "Top English Pop Hip Hop Hits"),
    UK("gb", "United Kingdom", "UK", "UK Top 40 English Hits"),
    CANADA("ca", "Canada", "CA", "Canada Top Punjabi English Hits"),
    PAKISTAN("pk", "Pakistan", "PK", "Pakistan Coke Studio Atif Aslam Nusrat"),
    UAE("ae", "UAE & Middle East", "AE", "Arabic Middle East Top Hits"),
    SOUTH_KOREA("kr", "South Korea", "KR", "K-Pop BTS Blackpink NewJeans Hits"),
    JAPAN("jp", "Japan", "JP", "J-Pop Anime Hits Yoasobi"),
    SPAIN("es", "Spain & Latin", "ES", "Latin Reggaeton Bad Bunny Feid"),
    MEXICO("mx", "Mexico", "MX", "Latin Mexican Hits Peso Pluma"),
    BRAZIL("br", "Brazil", "BR", "Brazilian Funk Pop Anitta"),
    COLOMBIA("co", "Colombia", "CO", "Shakira Karol G J Balvin Maluma"),
    ARGENTINA("ar", "Argentina", "AR", "Bizarrap Duki Nicki Nicole"),
    NIGERIA("ng", "Nigeria & Africa", "NG", "Afrobeats Burna Boy Rema Wizkid"),
    SOUTH_AFRICA("za", "South Africa", "ZA", "Amapiano Tyla Black Coffee"),
    EGYPT("eg", "Egypt", "EG", "Arabic Pop Amr Diab Sherine"),
    FRANCE("fr", "France", "FR", "French Pop Rap Stromae Aya Nakamura"),
    GERMANY("de", "Germany", "DE", "German Pop Electronic Hits"),
    ITALY("it", "Italy", "IT", "Italian Pop Maneskin Mahmood"),
    NETHERLANDS("nl", "Netherlands", "NL", "Dutch EDM Martin Garrix Tiesto"),
    SWEDEN("se", "Sweden", "SE", "Swedish Pop Avicii Zara Larsson"),
    TURKEY("tr", "Turkey", "TR", "Turkish Pop Tarkan Simge"),
    AUSTRALIA("au", "Australia", "AU", "Global Top English Dance Pop"),
    NEW_ZEALAND("nz", "New Zealand", "NZ", "Lorde English Pop Top Hits"),
    INDONESIA("id", "Indonesia", "ID", "Indonesian Pop Global Hits"),
    PHILIPPINES("ph", "Philippines", "PH", "OPM Pop English Top Hits"),
    THAILAND("th", "Thailand", "TH", "Thai Pop K-Pop Global Hits"),
    SINGAPORE("sg", "Singapore", "SG", "Global English Mandopop Hits"),
}

enum class IndianLanguageHub(
    val label: String,
    val shortLabel: String,
    val primaryQuery: String,
    val secondaryQuery: String,
    val artistSeedQuery: String,
    val albumSeedQuery: String,
) {
    ALL(
        label = "All",
        shortLabel = "All",
        primaryQuery = "Latest Bollywood Hindi Hits",
        secondaryQuery = "Karan Aujla Sidhu Moose Wala Punjabi",
        artistSeedQuery = "Karan Aujla",
        albumSeedQuery = "Latest Bollywood Punjabi Haryanvi",
    ),
    NEW_RELEASES(
        label = "New Releases",
        shortLabel = "New Drops",
        primaryQuery = "Latest New Hindi Punjabi Songs",
        secondaryQuery = "Latest New Haryanvi English Songs",
        artistSeedQuery = "Dhanda Nyoliwala",
        albumSeedQuery = "New Releases Hindi Punjabi",
    ),
    GLOBAL(
        label = "Global & Countries",
        shortLabel = "Global",
        primaryQuery = "Global Top English Pop Hits",
        secondaryQuery = "International Hip Hop Latin K-Pop Afrobeats",
        artistSeedQuery = "The Weeknd",
        albumSeedQuery = "Global Top Pop Hip Hop",
    ),
    OLD_CLASSICS(
        label = "Old & Gold Classics",
        shortLabel = "Old & Gold",
        primaryQuery = "Evergreen Old Bollywood Kishore Kumar Lata Mangeshkar",
        secondaryQuery = "90s 2000s Bollywood Hits Kumar Sanu Udit Narayan",
        artistSeedQuery = "Kishore Kumar",
        albumSeedQuery = "Old Classic Bollywood Evergreen Hits",
    ),
    PUNJABI(
        label = "Punjabi",
        shortLabel = "Punjabi",
        primaryQuery = "Karan Aujla Sidhu Moose Wala Diljit Punjabi",
        secondaryQuery = "Latest Punjabi Songs Shubh AP Dhillon Cheema Y",
        artistSeedQuery = "Karan Aujla",
        albumSeedQuery = "Punjabi Top Albums Karan Aujla Sidhu",
    ),
    HARYANVI(
        label = "Haryanvi",
        shortLabel = "Haryanvi",
        primaryQuery = "Dhanda Nyoliwala Masoom Sharma Haryanvi",
        secondaryQuery = "Latest Haryanvi Songs Khasa Aala Chahar DJ",
        artistSeedQuery = "Masoom Sharma",
        albumSeedQuery = "Haryanvi Hits Dhanda Nyoliwala Masoom Sharma",
    ),
    HINDI(
        label = "Hindi & Bollywood",
        shortLabel = "Hindi",
        primaryQuery = "Latest Bollywood Hindi Songs",
        secondaryQuery = "Arijit Singh Pritam Shreya Ghoshal Hindi",
        artistSeedQuery = "Arijit Singh",
        albumSeedQuery = "Bollywood Superhits Hindi",
    ),
    DESI_HIPHOP(
        label = "Desi Hip-Hop & Indie",
        shortLabel = "Desi Hip-Hop",
        primaryQuery = "Indian Hip Hop Rap Divine Raftaar KRSNA",
        secondaryQuery = "Seedhe Maut Yo Yo Honey Singh Anuv Jain",
        artistSeedQuery = "Divine",
        albumSeedQuery = "Indian Hip Hop Rap Albums",
    ),
    TAMIL_TELUGU(
        label = "Tamil & Telugu",
        shortLabel = "Tamil & Telugu",
        primaryQuery = "Latest Tamil Telugu Hits Anirudh",
        secondaryQuery = "Telugu Mass Melody AR Rahman Sid Sriram",
        artistSeedQuery = "Anirudh Ravichander",
        albumSeedQuery = "Tamil Telugu Blockbuster Albums",
    ),
    DEVOTIONAL_SUFI(
        label = "Devotional & Sufi",
        shortLabel = "Devotional & Sufi",
        primaryQuery = "Sufi Qawwali Rahat Fateh Ali Khan",
        secondaryQuery = "Hindi Bhajan Shiv Chalisa Hansraj Raghuwanshi",
        artistSeedQuery = "Rahat Fateh Ali Khan",
        albumSeedQuery = "Sufi Devotional Bhajan",
    );

    fun dynamicYearQuery(base: String): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        return "$base $year"
    }
}

data class HomeShelf(
    val id: String,
    val title: String,
    val subtitle: String,
    val hub: IndianLanguageHub,
    val tracks: List<Track>,
)

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class EqualizerPreset(val label: String, val bandOffsetsMb: List<Int>, val bassStrength: Int) {
    FLAT("Flat", listOf(0, 0, 0, 0, 0), 0),
    BASS_BOOST("Bass Boost", listOf(550, 350, 50, 100, 200), 750),
    PUNJABI_HARYANVI("Punjabi / Haryanvi", listOf(650, 420, 100, 280, 400), 850),
    BOLLYWOOD_VOCAL("Bollywood Vocal", listOf(120, 180, 460, 350, 220), 300),
    SUFI_ACOUSTIC("Sufi & Acoustic", listOf(220, 140, 260, 320, 440), 250),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0), 0),
}

data class EqualizerBandUi(
    val index: Int,
    val centerFreqHz: Int,
    val label: String,
    val levelMb: Int,
)

data class AudioEffectsState(
    val isEnabled: Boolean = true,
    val isHardwareSupported: Boolean = true,
    val selectedPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val bands: List<EqualizerBandUi> = defaultBands(),
    val bassBoostStrength: Int = 0, // 0..1000
) {
    companion object {
        fun defaultBands(): List<EqualizerBandUi> = listOf(
            EqualizerBandUi(0, 60, "60Hz", 0),
            EqualizerBandUi(1, 230, "230Hz", 0),
            EqualizerBandUi(2, 910, "910Hz", 0),
            EqualizerBandUi(3, 3600, "3.6kHz", 0),
            EqualizerBandUi(4, 14000, "14kHz", 0),
        )
    }
}

sealed interface SleepTimerState {
    data object Off : SleepTimerState
    data class Countdown(val remainingSeconds: Int) : SleepTimerState
    data object EndOfTrack : SleepTimerState
}

object MusicFormatters {
    fun formatDurationMs(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
        return formatDurationSeconds(totalSeconds)
    }

    fun formatDurationSeconds(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1024.0 -> String.format(Locale.US, "%.2f GB", mb / 1024.0)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }

    fun formatPlayCount(count: Long): String {
        return when {
            count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }

    fun decodeHtmlEntities(raw: String): String {
        return raw
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&#039;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
    }
}
