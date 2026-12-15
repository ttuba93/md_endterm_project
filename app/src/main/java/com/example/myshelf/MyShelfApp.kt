package com.example.myshelf

import android.app.Application
import com.example.myshelf.domain.AuthState

class MyShelfApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notifier.createChannels()
        if (container.authRepository.authState.value is AuthState.SignedIn) {
            container.scheduler.schedulePeriodicSync()
        }
    }
}
