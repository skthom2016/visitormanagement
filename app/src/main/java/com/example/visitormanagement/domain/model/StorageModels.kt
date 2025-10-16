package com.example.visitormanagement.domain.model

data class CleanupReport(
    var localRecordsDeleted: Int = 0,
    var localPhotosDeleted: Int = 0,
    var recordsArchived: Int = 0,
    var cloudRecordsDeleted: Int = 0,
    var cloudPhotosDeleted: Int = 0,
    var archivesDeleted: Int = 0,
    var startTime: Long = System.currentTimeMillis(),
    var endTime: Long = 0
) {
    fun summary(): String = buildString {
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("   CLEANUP REPORT")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine()
        appendLine("LOCAL STORAGE:")
        appendLine("  • Records deleted: $localRecordsDeleted")
        appendLine("  • Photos deleted: $localPhotosDeleted")
        appendLine()
        appendLine("CLOUD OPERATIONS:")
        appendLine("  • Records archived: $recordsArchived")
        appendLine("  • Records deleted: $cloudRecordsDeleted")
        appendLine("  • Photos deleted: $cloudPhotosDeleted")
        appendLine()
        appendLine("ARCHIVES:")
        appendLine("  • Old archives removed: $archivesDeleted")
        appendLine()
        val durationSeconds = (endTime - startTime) / 1000
        appendLine("Duration: ${durationSeconds}s")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
    }
}

data class StorageStats(
    val localRecords: Int = 0,
    val localPhotosCount: Int = 0,
    val localStorageMB: Long = 0,
    val cloudRecords: Int = 0,
    val estimatedCloudStorageMB: Long = 0,
    val archiveCount: Int = 0,
    val archiveSizeMB: Long = 0,
    val lastCleanupTime: Long? = null
) {
    fun totalStorageMB(): Long = localStorageMB + estimatedCloudStorageMB + archiveSizeMB
    fun isHealthy(): Boolean = localStorageMB < 150 && estimatedCloudStorageMB < 600
}

data class ManualSyncReport(
    var visitorsSynced: Int = 0,
    var destinationsSyncedToCloud: Int = 0,
    var destinationsSyncedFromCloud: Int = 0,
    var success: Boolean = false,
    var errorMessage: String? = null
) {
    fun summary(): String = buildString {
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("   MANUAL SYNC REPORT")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine()
        appendLine("VISITORS:")
        appendLine("  • Synced to cloud: $visitorsSynced")
        appendLine()
        appendLine("DESTINATIONS:")
        appendLine("  • Synced to cloud: $destinationsSyncedToCloud")
        appendLine("  • Synced from cloud: $destinationsSyncedFromCloud")
        appendLine()
        appendLine("Status: ${if (success) "✓ Success" else "✗ Failed"}")
        if (errorMessage != null) {
            appendLine("Error: $errorMessage")
        }
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
    }
}
