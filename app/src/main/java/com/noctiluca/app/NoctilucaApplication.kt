package com.noctiluca.app

import android.app.Application
import com.noctiluca.app.di.AppContainer

class NoctilucaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.ensureChannels()
        container.workScheduler.schedulePeriodicSpaceWeather()
    }
}
