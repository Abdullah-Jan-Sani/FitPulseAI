package com.fitpulse.ai

import android.app.Application
import com.fitpulse.ai.ai.GeminiAiService
import com.fitpulse.ai.data.firebase.FirebaseService
import com.fitpulse.ai.data.local.FitPulseDatabase
import com.fitpulse.ai.data.repository.FitPulseRepository

class FitPulseApplication : Application() {

    lateinit var repository: FitPulseRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = FitPulseDatabase.getInstance(this)
        val firebaseService = FirebaseService(this)
        val aiService = GeminiAiService()
        repository = FitPulseRepository(
            context = this,
            database = database,
            firebase = firebaseService,
            aiService = aiService
        )
    }
}
