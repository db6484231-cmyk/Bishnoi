package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.Track

@Entity(tableName = "offline_tracks")
data class OfflineTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artistName: String,
    val artistHandle: String,
    val artistId: String?,
    val albumId: String?,
    val albumName: String?,
    val language: String,
    val year: String?,
    val genre: String,
    val mood: String?,
    val durationSeconds: Int,
    val playCount: Long,
    val remoteArtworkUrl: String?,
    val streamUrl: String,
    val localAudioPath: String,
    val localArtworkPath: String?,
    val fileSizeBytes: Long,
    val downloadedAt: Long,
) {
    fun toDomain(isFavorite: Boolean): Track = Track(
        id = id,
        title = title,
        artistName = artistName,
        artistHandle = artistHandle,
        artistId = artistId,
        albumId = albumId,
        albumName = albumName,
        language = language,
        year = year,
        genre = genre,
        mood = mood,
        durationSeconds = durationSeconds,
        playCount = playCount,
        remoteArtworkUrl = remoteArtworkUrl,
        streamUrl = streamUrl,
        localAudioPath = localAudioPath,
        localArtworkPath = localArtworkPath,
        fileSizeBytes = fileSizeBytes,
        downloadedAt = downloadedAt,
        isFavorite = isFavorite,
    )
}

@Entity(tableName = "liked_tracks")
data class LikedTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artistName: String,
    val artistHandle: String,
    val artistId: String?,
    val albumId: String?,
    val albumName: String?,
    val language: String,
    val year: String?,
    val genre: String,
    val mood: String?,
    val durationSeconds: Int,
    val playCount: Long,
    val remoteArtworkUrl: String?,
    val streamUrl: String,
    val likedAt: Long,
) {
    fun toDomain(offline: OfflineTrackEntity?): Track = Track(
        id = id,
        title = title,
        artistName = artistName,
        artistHandle = artistHandle,
        artistId = artistId,
        albumId = albumId,
        albumName = albumName,
        language = language,
        year = year,
        genre = genre,
        mood = mood,
        durationSeconds = durationSeconds,
        playCount = playCount,
        remoteArtworkUrl = remoteArtworkUrl,
        streamUrl = streamUrl,
        localAudioPath = offline?.localAudioPath,
        localArtworkPath = offline?.localArtworkPath,
        fileSizeBytes = offline?.fileSizeBytes ?: 0L,
        downloadedAt = offline?.downloadedAt ?: 0L,
        isFavorite = true,
    )
}

@Entity(tableName = "recent_tracks")
data class RecentTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artistName: String,
    val artistHandle: String,
    val artistId: String?,
    val albumId: String?,
    val albumName: String?,
    val language: String,
    val year: String?,
    val genre: String,
    val mood: String?,
    val durationSeconds: Int,
    val playCount: Long,
    val remoteArtworkUrl: String?,
    val streamUrl: String,
    val playedAt: Long,
) {
    fun toDomain(offline: OfflineTrackEntity?, isFavorite: Boolean): Track = Track(
        id = id,
        title = title,
        artistName = artistName,
        artistHandle = artistHandle,
        artistId = artistId,
        albumId = albumId,
        albumName = albumName,
        language = language,
        year = year,
        genre = genre,
        mood = mood,
        durationSeconds = durationSeconds,
        playCount = playCount,
        remoteArtworkUrl = remoteArtworkUrl,
        streamUrl = streamUrl,
        localAudioPath = offline?.localAudioPath,
        localArtworkPath = offline?.localArtworkPath,
        fileSizeBytes = offline?.fileSizeBytes ?: 0L,
        downloadedAt = offline?.downloadedAt ?: 0L,
        isFavorite = isFavorite,
    )
}

@Entity(tableName = "user_playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["playlistId"])],
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: String,
    val title: String,
    val artistName: String,
    val artistHandle: String,
    val artistId: String?,
    val albumId: String?,
    val albumName: String?,
    val language: String,
    val year: String?,
    val genre: String,
    val durationSeconds: Int,
    val playCount: Long,
    val remoteArtworkUrl: String?,
    val streamUrl: String,
    val addedAt: Long = System.currentTimeMillis(),
) {
    fun toDomain(offline: OfflineTrackEntity?, isFavorite: Boolean): Track = Track(
        id = trackId,
        title = title,
        artistName = artistName,
        artistHandle = artistHandle,
        artistId = artistId,
        albumId = albumId,
        albumName = albumName,
        language = language,
        year = year,
        genre = genre,
        durationSeconds = durationSeconds,
        playCount = playCount,
        remoteArtworkUrl = remoteArtworkUrl,
        streamUrl = streamUrl,
        localAudioPath = offline?.localAudioPath,
        localArtworkPath = offline?.localArtworkPath,
        fileSizeBytes = offline?.fileSizeBytes ?: 0L,
        downloadedAt = offline?.downloadedAt ?: 0L,
        isFavorite = isFavorite,
    )
}
