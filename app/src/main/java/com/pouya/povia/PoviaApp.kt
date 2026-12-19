package com.pouya.povia

import android.app.Application

class PoviaApp : Application() {
    lateinit var controller: AssistantController
        private set

    override fun onCreate() {
        super.onCreate()
        controller = AssistantController(this)
    }
}
