package com.example.visitormanagement.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.visitormanagement.data.repository.TieredVisitorRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class CleanupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: TieredVisitorRepository
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "CleanupWorker"
    }

    override suspend fun doWork(): Result {
        Log.i(TAG, "Cleanup worker started")

        return try {
            val cleanupResult = repository.performScheduledCleanup()

            if (cleanupResult.isSuccess) {
                val report = cleanupResult.getOrNull()
                Log.i(TAG, "Cleanup successful:")
                Log.i(TAG, report?.summary() ?: "No report")
                Result.success()
            } else {
                Log.e(TAG, "Cleanup failed: ${cleanupResult.exceptionOrNull()?.message}")
                Result.retry()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Cleanup worker error", e)
            Result.retry()
        }
    }
}
