package com.example.visitormanagement

import android.app.Application
import android.content.SharedPreferences
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.*
import com.example.visitormanagement.data.local.DatabasePopulator
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class VisitorManagementApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var databasePopulator: DatabasePopulator

    @Inject
    lateinit var sharedPreferences: SharedPreferences

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // Populate sample data on first launch
        populateSampleDataIfNeeded()

        // Schedule periodic sync
        scheduleSyncWork()
    }

    private fun populateSampleDataIfNeeded() {
        applicationScope.launch {
            val isFirstLaunch = sharedPreferences.getBoolean("is_first_launch", true)
            if (isFirstLaunch) {
                databasePopulator.populateSampleData()
                sharedPreferences.edit().putBoolean("is_first_launch", false).apply()
            }
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    private fun scheduleSyncWork() {
        val syncWorkRequest = PeriodicWorkRequestBuilder<com.example.visitormanagement.worker.SyncWorker>(
            15, TimeUnit.MINUTES
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "visitor_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncWorkRequest
        )
    }
}
