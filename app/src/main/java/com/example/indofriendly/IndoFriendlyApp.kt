package com.example.indofriendly

import android.app.Application
import com.example.indofriendly.data.AppContainer

/** Custom Application class that owns the shared AppContainer. */
class IndoFriendlyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}