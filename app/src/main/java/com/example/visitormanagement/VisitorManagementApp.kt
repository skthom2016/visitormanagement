package com.example.visitormanagement

import android.app.Application
import android.content.SharedPreferences
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.*
import com.example.visitormanagement.config.StorageConfig
import com.example.visitormanagement.data.local.DatabasePopulator
import dagger.hilt.android.HiltAndroidApp
import java.util.Calendar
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

        // Schedule cleanup work
        scheduleCleanupWork()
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

    private fun scheduleCleanupWork() {
        val constraints = Constraints.Builder().apply {
            if (StorageConfig.REQUIRE_WIFI_FOR_CLEANUP) {
                setRequiredNetworkType(NetworkType.UNMETERED)
            }
            if (StorageConfig.REQUIRE_BATTERY_NOT_LOW) {
                setRequiresBatteryNotLow(true)
            }
        }.build()

        val cleanupWorkRequest = PeriodicWorkRequestBuilder<com.example.visitormanagement.worker.CleanupWorker>(
            1, TimeUnit.DAYS
        )
            .setConstraints(constraints)
            .setInitialDelay(calculateDelayTo3AM(), TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "data_cleanup",
            ExistingPeriodicWorkPolicy.KEEP,
            cleanupWorkRequest
        )
    }

    private fun calculateDelayTo3AM(): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, StorageConfig.CLEANUP_HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            if (before(now)) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val delayMillis = target.timeInMillis - now.timeInMillis
        android.util.Log.i("VisitorManagementApp",
            "Next cleanup scheduled in ${delayMillis / 1000 / 3600} hours")

        return delayMillis
    }
}
