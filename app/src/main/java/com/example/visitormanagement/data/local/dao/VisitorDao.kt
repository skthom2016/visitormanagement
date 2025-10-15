package com.example.visitormanagement.data.local.dao

import androidx.room.*
import com.example.visitormanagement.data.local.entity.VisitorEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitorDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVisitor(visitor: VisitorEntity): Long

    @Update
    suspend fun updateVisitor(visitor: VisitorEntity)

    @Query("SELECT * FROM visitors ORDER BY checkInTime DESC LIMIT 100")
    fun getAllVisitors(): Flow<List<VisitorEntity>>

    @Query("SELECT * FROM visitors WHERE id = :id")
    suspend fun getVisitorById(id: Long): VisitorEntity?

    @Query("SELECT * FROM visitors WHERE id = :id")
    fun getVisitorByIdFlow(id: Long): Flow<VisitorEntity?>

    @Query("SELECT * FROM visitors WHERE isSynced = 0")
    suspend fun getUnsyncedVisitors(): List<VisitorEntity>

    @Query("UPDATE visitors SET isSynced = 1, serverId = :serverId WHERE id = :id")
    suspend fun markAsSynced(id: Long, serverId: String)

    @Query("SELECT * FROM visitors WHERE checkInTime >= :startTime")
    fun getVisitorsSince(startTime: Long): Flow<List<VisitorEntity>>

    @Query("SELECT * FROM visitors WHERE checkInTime >= :startOfDay AND checkInTime <= :endOfDay ORDER BY checkInTime DESC")
    fun getVisitorsByDateRange(startOfDay: Long, endOfDay: Long): Flow<List<VisitorEntity>>

    @Query("DELETE FROM visitors WHERE checkInTime < :timestamp")
    suspend fun deleteOldVisitors(timestamp: Long)
}
