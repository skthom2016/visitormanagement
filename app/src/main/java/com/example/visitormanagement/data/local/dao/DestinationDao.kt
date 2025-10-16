package com.example.visitormanagement.data.local.dao

import androidx.room.*
import com.example.visitormanagement.data.local.entity.DestinationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DestinationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(destinations: List<DestinationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDestination(destination: DestinationEntity)

    @Query("SELECT * FROM destinations ORDER BY type ASC, name ASC")
    suspend fun getAllDestinations(): List<DestinationEntity>

    @Query("SELECT * FROM destinations WHERE type = :type ORDER BY name ASC")
    fun getDestinationsByType(type: String): Flow<List<DestinationEntity>>

    @Query("SELECT * FROM destinations WHERE type = :type AND name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchDestinations(type: String, query: String): Flow<List<DestinationEntity>>

    @Query("DELETE FROM destinations WHERE type = :type")
    suspend fun deleteByType(type: String)
}
