package com.example.visitormanagement.data.repository

import com.example.visitormanagement.data.local.dao.VisitorDao
import com.example.visitormanagement.data.local.dao.DestinationDao
import com.example.visitormanagement.data.local.entity.VisitorEntity
import com.example.visitormanagement.data.local.entity.DestinationEntity
import com.example.visitormanagement.data.remote.VisitorApi
import com.example.visitormanagement.data.remote.dto.*
import com.example.visitormanagement.domain.model.*
import com.example.visitormanagement.domain.repository.VisitorRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import com.google.gson.Gson
import java.io.File
import javax.inject.Inject

class VisitorRepositoryImpl @Inject constructor(
    private val visitorDao: VisitorDao,
    private val destinationDao: DestinationDao,
    private val api: VisitorApi,
    private val gson: Gson
) : VisitorRepository {

    override suspend fun saveVisitor(visitor: Visitor): Result<Long> {
        return try {
            val entity = visitor.toEntity()
            val id = visitorDao.insertVisitor(entity)
            Result.success(id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateVisitor(visitor: Visitor): Result<Unit> {
        return try {
            visitorDao.updateVisitor(visitor.toEntity())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getAllVisitors(): Flow<List<Visitor>> {
        return visitorDao.getAllVisitors().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getVisitorsByDate(startOfDay: Long, endOfDay: Long): Flow<List<Visitor>> {
        return visitorDao.getVisitorsByDateRange(startOfDay, endOfDay).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getVisitorById(id: Long): Visitor? {
        return visitorDao.getVisitorById(id)?.toDomain()
    }

    override fun getVisitorByIdFlow(id: Long): Flow<Visitor?> {
        return visitorDao.getVisitorByIdFlow(id).map { entity ->
            entity?.toDomain()
        }
    }

    override suspend fun checkoutVisitor(
        id: Long,
        checkOutTime: Long,
        exitPhotoPath: String?
    ): Result<Unit> {
        return try {
            val visitor = visitorDao.getVisitorById(id)
            if (visitor != null) {
                val updated = visitor.copy(
                    checkOutTime = checkOutTime,
                    exitPhotoPath = exitPhotoPath,
                    isSynced = false,
                    updatedAt = System.currentTimeMillis()
                )
                visitorDao.updateVisitor(updated)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Visitor not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun syncVisitors(): Result<Int> {
        return try {
            val unsyncedVisitors = visitorDao.getUnsyncedVisitors()
            var syncedCount = 0

            unsyncedVisitors.forEach { entity ->
                try {
                    if (entity.serverId == null) {
                        // New visitor - create
                        val request = entity.toRequest()
                        val jsonBody = gson.toJson(request)
                            .toRequestBody("application/json".toMediaTypeOrNull())

                        val photoPart = entity.photoPath?.let { path ->
                            val file = File(path)
                            if (file.exists()) {
                                val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                                MultipartBody.Part.createFormData("photo", file.name, requestFile)
                            } else null
                        }

                        val response = api.createVisitor(jsonBody, photoPart)
                        if (response.isSuccessful && response.body() != null) {
                            visitorDao.markAsSynced(entity.id, response.body()!!.id)
                            syncedCount++
                        }
                    } else if (entity.checkOutTime != null) {
                        // Checkout update
                        val checkoutRequest = CheckoutRequest(entity.checkOutTime)
                        val jsonBody = gson.toJson(checkoutRequest)
                            .toRequestBody("application/json".toMediaTypeOrNull())

                        val exitPhotoPart = entity.exitPhotoPath?.let { path ->
                            val file = File(path)
                            if (file.exists()) {
                                val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                                MultipartBody.Part.createFormData("exit_photo", file.name, requestFile)
                            } else null
                        }

                        val response = api.checkoutVisitor(entity.serverId, jsonBody, exitPhotoPart)
                        if (response.isSuccessful) {
                            visitorDao.updateVisitor(entity.copy(isSynced = true))
                            syncedCount++
                        }
                    }
                } catch (e: Exception) {
                    // Continue with next visitor
                }
            }

            Result.success(syncedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getDestinations(type: DestinationType): Flow<List<Destination>> {
        return destinationDao.getDestinationsByType(type.name.lowercase())
            .map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun refreshDestinations(type: DestinationType): Result<Unit> {
        return try {
            val response = api.getDestinations(type.name.lowercase())
            if (response.isSuccessful && response.body() != null) {
                val entities = response.body()!!.map { it.toEntity() }
                destinationDao.deleteByType(type.name.lowercase())
                destinationDao.insertAll(entities)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to fetch destinations"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun login(username: String, password: String): Result<String> {
        return try {
            val response = api.login(LoginRequest(username, password))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.token)
            } else {
                Result.failure(Exception("Login failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Extension functions for mapping
    private fun Visitor.toEntity() = VisitorEntity(
        id = id,
        visitorName = visitorName,
        phoneNumber = phoneNumber,
        idType = idType?.name,
        idNumber = idNumber,
        purpose = purpose,
        destinationType = destination.type.name.lowercase(),
        destinationId = destination.id,
        destinationName = destination.name,
        checkInTime = checkInTime,
        checkOutTime = checkOutTime,
        photoPath = photoPath,
        exitPhotoPath = exitPhotoPath,
        expectedDuration = expectedDuration,
        escortRequired = escortRequired,
        isSynced = isSynced,
        serverId = serverId
    )

    private fun VisitorEntity.toDomain() = Visitor(
        id = id,
        visitorName = visitorName,
        phoneNumber = phoneNumber,
        idType = idType?.let { IdType.valueOf(it) },
        idNumber = idNumber,
        purpose = purpose,
        destination = Destination(
            id = destinationId,
            type = DestinationType.valueOf(destinationType.uppercase()),
            name = destinationName,
            details = null
        ),
        checkInTime = checkInTime,
        checkOutTime = checkOutTime,
        photoPath = photoPath,
        exitPhotoPath = exitPhotoPath,
        expectedDuration = expectedDuration,
        escortRequired = escortRequired,
        isSynced = isSynced,
        serverId = serverId
    )

    private fun VisitorEntity.toRequest() = VisitorRequest(
        visitorName = visitorName,
        phoneNumber = phoneNumber,
        idType = idType,
        idNumber = idNumber,
        purpose = purpose,
        destinationType = destinationType,
        destinationId = destinationId,
        destinationName = destinationName,
        checkInTime = checkInTime,
        expectedDuration = expectedDuration,
        escortRequired = escortRequired
    )

    private fun DestinationEntity.toDomain() = Destination(
        id = id,
        type = DestinationType.valueOf(type.uppercase()),
        name = name,
        details = details,
        ownerPhone = ownerPhone
    )

    private fun DestinationResponse.toEntity() = DestinationEntity(
        id = id,
        type = type,
        name = name,
        details = details,
        ownerPhone = ownerPhone
    )
}
