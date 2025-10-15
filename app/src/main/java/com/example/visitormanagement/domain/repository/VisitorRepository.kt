package com.example.visitormanagement.domain.repository

import com.example.visitormanagement.domain.model.Visitor
import com.example.visitormanagement.domain.model.Destination
import com.example.visitormanagement.domain.model.DestinationType
import kotlinx.coroutines.flow.Flow

interface VisitorRepository {
    suspend fun saveVisitor(visitor: Visitor): Result<Long>
    suspend fun updateVisitor(visitor: Visitor): Result<Unit>
    fun getAllVisitors(): Flow<List<Visitor>>
    fun getVisitorsByDate(startOfDay: Long, endOfDay: Long): Flow<List<Visitor>>
    suspend fun getVisitorById(id: Long): Visitor?
    fun getVisitorByIdFlow(id: Long): Flow<Visitor?>
    suspend fun checkoutVisitor(id: Long, checkOutTime: Long, exitPhotoPath: String?): Result<Unit>
    suspend fun syncVisitors(): Result<Int>
    fun getDestinations(type: DestinationType): Flow<List<Destination>>
    suspend fun refreshDestinations(type: DestinationType): Result<Unit>
    suspend fun login(username: String, password: String): Result<String>
}
