package com.liftlog.app

import android.app.Application
import com.liftlog.app.data.AppDatabase
import com.liftlog.app.data.Prefs
import com.liftlog.app.data.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LiftLogApp : Application() {
    lateinit var repository: Repository
        private set
    lateinit var prefs: Prefs
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.build(this)
        repository = Repository(db)
        prefs = Prefs(this)
        appScope.launch { repository.syncPresets(prefs) }
    }
}
