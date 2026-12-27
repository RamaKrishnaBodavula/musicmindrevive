package com.raincoatmouse.musicmind

import android.app.Application
import com.raincoatmouse.musicmind.di.AppContainer

class MusicMindApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}
