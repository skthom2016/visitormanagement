package com.example.visitormanagement.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "visitors")
data class VisitorEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val visitorName: String,
    val phoneNumber: String? = null,
    val idType: String? = null,
    val idNumber: String? = null,
    val purpose: String? = null,
    val destinationType: String, // plot, resident, office
    val destinationId: String,
    val destinationName: String,
    val checkInTime: Long,
    val checkOutTime: Long? = null,
    val photoPath: String? = null,
    val exitPhotoPath: String? = null,
    val expectedDuration: String? = null,
    val escortRequired: Boolean = false,
    val isSynced: Boolean = false,
    val serverId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
