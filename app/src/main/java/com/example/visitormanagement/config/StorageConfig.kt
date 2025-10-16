package com.example.visitormanagement.config

object StorageConfig {
    const val LOCAL_RETENTION_DAYS = 15
    const val CLOUD_RETENTION_DAYS = 90
    const val ARCHIVE_ENABLED = true
    const val ARCHIVE_WINDOW_DAYS = 60
    const val ARCHIVE_RETENTION_DAYS = 730
    const val MAX_PHOTO_SIZE_KB = 50
    const val PHOTO_COMPRESSION_QUALITY = 70
    const val CLEANUP_HOUR = 3
    const val REQUIRE_WIFI_FOR_CLEANUP = true
    const val REQUIRE_BATTERY_NOT_LOW = true
}
