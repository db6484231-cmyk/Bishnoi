package com.example

import android.app.Application
import com.example.data.download.TrackDownloadManager
import com.example.data.local.MusicDatabase
import com.example.data.remote.AudiusNetworkClient
import com.example.data.remote.GlobalChartsClient
import com.example.data.remote.IndianCatalogClient
import com.example.data.repository.MusicRepository
import com.example.player.AudioFxController
import com.example.player.PulsePlayerController

class PulseWaveApp : Application() {
    lateinit var musicRepository: MusicRepository
        private set

    lateinit var playerController: PulsePlayerController
        private set

    lateinit var audioFxController: AudioFxController
        private set

    override fun onCreate() {
        super.onCreate()
        val database = MusicDatabase.getInstance(this)
        val audiusClient = AudiusNetworkClient()
        val indianCatalogClient = IndianCatalogClient(audiusClient.okHttpClient)
        val globalChartsClient = GlobalChartsClient(audiusClient.okHttpClient)
        val downloadManager = TrackDownloadManager(
            context = this,
            okHttpClient = audiusClient.okHttpClient,
            musicDao = database.musicDao(),
        )
        musicRepository = MusicRepository(
            context = this,
            okHttpClient = audiusClient.okHttpClient,
            indianCatalogClient = indianCatalogClient,
            globalChartsClient = globalChartsClient,
            audiusFallbackClient = audiusClient,
            musicDao = database.musicDao(),
            downloadManager = downloadManager,
        )
        audioFxController = AudioFxController()
        playerController = PulsePlayerController(this)
    }
}
