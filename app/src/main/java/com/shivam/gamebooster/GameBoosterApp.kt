package com.shivam.gamebooster

import android.app.Application
import com.shivam.gamebooster.core.di.AppContainer

class GameBoosterApp : Application() {
    lateinit var container: AppContainer
        private set
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
