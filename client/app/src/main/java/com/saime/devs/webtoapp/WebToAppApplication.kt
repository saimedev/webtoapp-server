package com.saime.devs.webtoapp

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.saime.devs.webtoapp.data.Repository
import com.saime.devs.webtoapp.data.SettingsStore
import com.saime.devs.webtoapp.util.Downloader

class WebToAppApplication : Application(), ImageLoaderFactory {
    lateinit var settings: SettingsStore
        private set
    lateinit var repository: Repository
        private set
    lateinit var downloader: Downloader
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(this)
        repository = Repository(settings, contentResolver)
        downloader = Downloader(this)
    }

    /** Icons come from the server and need the same auth header, so Coil shares our OkHttp client. */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient { repository.http }
        .crossfade(true)
        .build()
}
