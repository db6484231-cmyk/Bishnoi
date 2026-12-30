package com.example.data.download

import android.content.Context
import com.example.data.local.MusicDao
import com.example.data.local.OfflineTrackEntity
import com.example.data.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

data class ActiveDownload(
    val track: Track,
    val progress: Float,
    val bytesDownloaded: Long,
    val totalBytes: Long,
)

/**
 * Downloads audio files strictly into the app's private internal storage (`filesDir/offline_music`)
 * so tracks remain inside PulseWave only, invisible to external file managers/galleries,
 * and playable 100% offline with zero storage permissions.
 */
class TrackDownloadManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val musicDao: MusicDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val _activeDownloads = MutableStateFlow<Map<String, ActiveDownload>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, ActiveDownload>> = _activeDownloads.asStateFlow()

    private val _downloadErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    val downloadErrors: StateFlow<Map<String, String>> = _downloadErrors.asStateFlow()

    private val privateVaultDir: File
        get() = File(context.filesDir, "offline_music").apply {
            mkdirs()
            val nomedia = File(this, ".nomedia")
            if (!nomedia.exists()) runCatching { nomedia.createNewFile() }
        }

    private val privateArtworkDir: File
        get() = File(context.filesDir, "offline_art").apply {
            mkdirs()
            val nomedia = File(this, ".nomedia")
            if (!nomedia.exists()) runCatching { nomedia.createNewFile() }
        }

    fun startDownload(track: Track) {
        if (activeJobs.containsKey(track.id)) return

        _downloadErrors.update { it - track.id }
        val job = scope.launch {
            try {
                _activeDownloads.update { current ->
                    current + (track.id to ActiveDownload(track, 0f, 0L, -1L))
                }

                val safeFileName = track.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val ext = if (track.streamUrl.contains(".mp4") || track.streamUrl.contains(".m4a")) "m4a" else "mp3"
                val targetAudioFile = File(privateVaultDir, "$safeFileName.$ext")
                val tempAudioFile = File(privateVaultDir, "$safeFileName.$ext.part")

                val urlsToTry = listOfNotNull(
                    track.streamUrl.takeIf { it.isNotBlank() },
                    track.fallbackStreamUrl?.takeIf { it.isNotBlank() },
                ).distinct()

                var downloadedSize = 0L
                var lastException: Exception? = null
                var succeeded = false

                for (url in urlsToTry) {
                    try {
                        downloadedSize = downloadFileWithProgress(
                            url = url,
                            tempFile = tempAudioFile,
                            targetFile = targetAudioFile,
                            onProgress = { bytesRead, contentLength ->
                                val progress = if (contentLength > 0L) {
                                    (bytesRead.toFloat() / contentLength.toFloat()).coerceIn(0f, 0.99f)
                                } else {
                                    (bytesRead.toFloat() / 4_500_000f).coerceIn(0.05f, 0.95f)
                                }
                                _activeDownloads.update { current ->
                                    current + (
                                        track.id to ActiveDownload(
                                            track = track,
                                            progress = progress,
                                            bytesDownloaded = bytesRead,
                                            totalBytes = contentLength
                                        )
                                    )
                                }
                            }
                        )
                        succeeded = true
                        break
                    } catch (ce: CancellationException) {
                        tempAudioFile.delete()
                        throw ce
                    } catch (e: Exception) {
                        tempAudioFile.delete()
                        lastException = e
                    }
                }

                if (!succeeded) {
                    throw lastException ?: IllegalStateException("Download failed")
                }

                val localArtworkPath = track.remoteArtworkUrl?.let { artUrl ->
                    downloadArtworkSilently(artUrl, safeFileName)
                }

                musicDao.upsertOfflineTrack(
                    OfflineTrackEntity(
                        id = track.id,
                        title = track.title,
                        artistName = track.artistName,
                        artistHandle = track.artistHandle,
                        artistId = track.artistId,
                        albumId = track.albumId,
                        albumName = track.albumName,
                        language = track.language,
                        year = track.year,
                        genre = track.genre,
                        mood = track.mood,
                        durationSeconds = track.durationSeconds,
                        playCount = track.playCount,
                        remoteArtworkUrl = track.remoteArtworkUrl,
                        streamUrl = track.streamUrl,
                        localAudioPath = targetAudioFile.absolutePath,
                        localArtworkPath = localArtworkPath,
                        fileSizeBytes = downloadedSize,
                        downloadedAt = System.currentTimeMillis(),
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _downloadErrors.update {
                    it + (track.id to (e.localizedMessage ?: "Unable to download track"))
                }
            } finally {
                activeJobs.remove(track.id)
                _activeDownloads.update { it - track.id }
            }
        }
        activeJobs[track.id] = job
    }

    fun cancelDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        _activeDownloads.update { it - trackId }
    }

    suspend fun deleteDownload(trackId: String) = withContext(Dispatchers.IO) {
        cancelDownload(trackId)
        val existing = musicDao.getOfflineTrack(trackId)
        if (existing != null) {
            File(existing.localAudioPath).delete()
            existing.localArtworkPath?.let { File(it).delete() }
            musicDao.deleteOfflineTrack(trackId)
        }
    }

    private suspend fun downloadFileWithProgress(
        url: String,
        tempFile: File,
        targetFile: File,
        onProgress: (Long, Long) -> Unit,
    ): Long = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "PulseWave-Android/2.0")
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Server returned HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("Empty audio response")
            val contentLength = body.contentLength()
            var totalRead = 0L
            var lastEmitBytes = 0L

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (isActive) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        totalRead += read
                        if (totalRead - lastEmitBytes >= 32 * 1024 || totalRead == contentLength) {
                            lastEmitBytes = totalRead
                            onProgress(totalRead, contentLength)
                        }
                    }
                    output.flush()
                }
            }

            if (totalRead <= 0L) {
                tempFile.delete()
                throw IllegalStateException("Downloaded audio file was empty")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            totalRead
        }
    }

    private fun downloadArtworkSilently(artUrl: String, safeFileName: String): String? {
        return try {
            val target = File(privateArtworkDir, "$safeFileName.jpg")
            val request = Request.Builder().url(artUrl).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val bytes = response.body?.bytes() ?: return null
                target.writeBytes(bytes)
                target.absolutePath
            }
        } catch (_: Exception) {
            null
        }
    }
}
