package com.meusaportes.app

import android.app.Application
import com.meusaportes.app.data.local.AppDatabase
import com.meusaportes.app.data.local.PreferencesRepository
import com.meusaportes.app.data.remote.BcbSelicService
import com.meusaportes.app.data.repository.AportesRepository

class AppContainer(application: Application) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    private val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(application) }
    private val bcbSelicService: BcbSelicService by lazy { BcbSelicService() }

    val aportesRepository: AportesRepository by lazy {
        AportesRepository(
            aporteDao = database.aporteDao(),
            preferencesRepository = preferencesRepository,
            bcbSelicService = bcbSelicService
        )
    }
}

class MeusAportesApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
