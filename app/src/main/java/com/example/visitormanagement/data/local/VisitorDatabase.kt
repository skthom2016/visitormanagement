package com.example.visitormanagement.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.visitormanagement.data.local.dao.VisitorDao
import com.example.visitormanagement.data.local.dao.DestinationDao
import com.example.visitormanagement.data.local.entity.VisitorEntity
import com.example.visitormanagement.data.local.entity.DestinationEntity
import com.example.visitormanagement.data.local.entity.Converters

@Database(
    entities = [VisitorEntity::class, DestinationEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class VisitorDatabase : RoomDatabase() {
    abstract fun visitorDao(): VisitorDao
    abstract fun destinationDao(): DestinationDao
}
