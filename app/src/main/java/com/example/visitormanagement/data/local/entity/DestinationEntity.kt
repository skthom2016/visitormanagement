package com.example.visitormanagement.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "destinations")
data class DestinationEntity(
    @PrimaryKey
    val id: String,
    val type: String, // plot, resident, office
    val name: String,
    val details: String? = null,
    val ownerPhone: String? = null,
    val lastUpdated: Long = System.currentTimeMillis()
)
