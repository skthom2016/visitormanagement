package com.example.visitormanagement.data.repository

import android.content.Context
import android.util.Log
import com.example.visitormanagement.config.StorageConfig
import com.example.visitormanagement.data.local.dao.DestinationDao
import com.example.visitormanagement.data.local.dao.VisitorDao
import com.example.visitormanagement.domain.model.*
import com.example.visitormanagement.domain.repository.VisitorRepository
import com.example.visitormanagement.util.ExcelArchiver
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TieredVisitorRepository @Inject constructor(
    private val visitorDao: VisitorDao,
    private val destinationDao: DestinationDao,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val excelArchiver: ExcelArchiver,
    @ApplicationContext private val context: Context
) : VisitorRepository {

    companion object {
        private const val TAG = "TieredVisitorRepo"
        private const val VISITORS_COLLECTION = "visitors"
        private const val ARCHIVES_COLLECTION = "archives"
    }

    // Main cleanup method called by worker
    suspend fun performScheduledCleanup(): Result<CleanupReport> {
        val report = CleanupReport(startTime = System.currentTimeMillis())

        try {
            Log.i(TAG, "Starting scheduled cleanup...")

            // Clean local storage (older than 15 days)
            val (recordsDeleted, photosDeleted) = cleanLocalStorage()
            report.localRecordsDeleted = recordsDeleted
            report.localPhotosDeleted = photosDeleted

            // Archive Firebase data (if enabled)
            if (StorageConfig.ARCHIVE_ENABLED) {
                val archived = archiveOldFirebaseData()
                report.recordsArchived = archived
            }

            // Delete old Firebase data (older than 90 days)
            val (cloudDeleted, cloudPhotosDeleted) = cleanFirebaseStorage()
            report.cloudRecordsDeleted = cloudDeleted
            report.cloudPhotosDeleted = cloudPhotosDeleted

            // Clean old archives (older than 2 years)
            val archivesDeleted = cleanOldArchives()
            report.archivesDeleted = archivesDeleted

            report.endTime = System.currentTimeMillis()
            Log.i(TAG, report.summary())

            return Result.success(report)
        } catch (e: Exception) {
            Log.e(TAG, "Cleanup failed", e)
            return Result.failure(e)
        }
    }

    private suspend fun cleanLocalStorage(): Pair<Int, Int> {
        val cutoffTime = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -StorageConfig.LOCAL_RETENTION_DAYS)
        }.timeInMillis

        val oldVisitors = visitorDao.getAllVisitors().first()
            .filter { it.checkInTime < cutoffTime }

        var deletedPhotos = 0
        oldVisitors.forEach { visitor ->
            visitor.photoPath?.let { if (deleteLocalPhoto(it)) deletedPhotos++ }
            visitor.exitPhotoPath?.let { if (deleteLocalPhoto(it)) deletedPhotos++ }
        }

        visitorDao.deleteOldVisitors(cutoffTime)
        return Pair(oldVisitors.size, deletedPhotos)
    }

    private fun deleteLocalPhoto(path: String): Boolean {
        return try {
            File(path).takeIf { it.exists() }?.delete() ?: false
        } catch (e: Exception) {
            false
        }
    }

    private suspend fun archiveOldFirebaseData(): Int {
        val archiveWindowStart = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -StorageConfig.CLOUD_RETENTION_DAYS)
        }.timeInMillis

        val archiveWindowEnd = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -StorageConfig.ARCHIVE_WINDOW_DAYS)
        }.timeInMillis

        val snapshot = firestore.collection(VISITORS_COLLECTION)
            .whereGreaterThanOrEqualTo("checkInTime", archiveWindowStart)
            .whereLessThan("checkInTime", archiveWindowEnd)
            .get()
            .await()

        if (snapshot.documents.isEmpty()) return 0

        val visitors = snapshot.documents.mapNotNull { doc ->
            try {
                documentToVisitor(doc.data ?: return@mapNotNull null, doc.id)
            } catch (e: Exception) {
                null
            }
        }

        val monthYear = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US)
            .format(java.util.Date(archiveWindowStart))

        val archiveResult = excelArchiver.createArchive(
            visitors = visitors,
            archiveName = "Archive_$monthYear",
            includePhotos = true
        )

        if (archiveResult.isSuccess) {
            val archiveFile = archiveResult.getOrNull()
            if (archiveFile != null) {
                uploadArchiveToCloud(archiveFile, monthYear, visitors.size)
            }
        }

        return visitors.size
    }

    private suspend fun uploadArchiveToCloud(file: File, monthYear: String, recordCount: Int) {
        try {
            val storageRef = storage.reference.child("archives").child(file.name)
            storageRef.putFile(android.net.Uri.fromFile(file)).await()

            val metadata = hashMapOf(
                "fileName" to file.name,
                "monthYear" to monthYear,
                "createdAt" to System.currentTimeMillis(),
                "recordCount" to recordCount,
                "fileSize" to file.length()
            )

            firestore.collection(ARCHIVES_COLLECTION).document(monthYear).set(metadata).await()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload archive", e)
        }
    }

    private suspend fun cleanFirebaseStorage(): Pair<Int, Int> {
        val cutoffTime = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -StorageConfig.CLOUD_RETENTION_DAYS)
        }.timeInMillis

        val snapshot = firestore.collection(VISITORS_COLLECTION)
            .whereLessThan("checkInTime", cutoffTime)
            .get()
            .await()

        var deletedRecords = 0
        var deletedPhotos = 0

        snapshot.documents.chunked(500).forEach { batch ->
            val batchWrite = firestore.batch()

            batch.forEach { doc ->
                doc.getString("photoUrl")?.let { if (deletePhotoFromStorage(it)) deletedPhotos++ }
                doc.getString("exitPhotoUrl")?.let { if (deletePhotoFromStorage(it)) deletedPhotos++ }
                batchWrite.delete(doc.reference)
                deletedRecords++
            }

            batchWrite.commit().await()
        }

        return Pair(deletedRecords, deletedPhotos)
    }

    private suspend fun deletePhotoFromStorage(photoUrl: String): Boolean {
        return try {
            storage.getReferenceFromUrl(photoUrl).delete().await()
            true
        } catch (e: Exception) {
            false
        }
    }

    private suspend fun cleanOldArchives(): Int {
        val cutoffTime = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -StorageConfig.ARCHIVE_RETENTION_DAYS)
        }.timeInMillis

        val snapshot = firestore.collection(ARCHIVES_COLLECTION)
            .whereLessThan("createdAt", cutoffTime)
            .get()
            .await()

        var deletedCount = 0

        snapshot.documents.forEach { doc ->
            try {
                val fileName = doc.getString("fileName")
                if (fileName != null) {
                    storage.reference.child("archives").child(fileName).delete().await()
                }
                doc.reference.delete().await()
                deletedCount++
            } catch (e: Exception) {
                Log.w(TAG, "Failed to delete archive: ${doc.id}", e)
            }
        }

        return deletedCount
    }

    suspend fun getStorageStats(): StorageStats {
        val localVisitors = visitorDao.getAllVisitors().first()
        val localPhotoCount = countLocalPhotos()
        val localStorageSize = calculateLocalStorageSize()

        val cloudCount = try {
            firestore.collection(VISITORS_COLLECTION).get().await().size()
        } catch (e: Exception) {
            0
        }

        val archiveSnapshot = try {
            firestore.collection(ARCHIVES_COLLECTION).get().await()
        } catch (e: Exception) {
            null
        }

        val archiveCount = archiveSnapshot?.size() ?: 0
        val archiveSize = archiveSnapshot?.documents?.sumOf { doc ->
            doc.getLong("fileSize") ?: 0L
        } ?: 0L

        return StorageStats(
            localRecords = localVisitors.size,
            localPhotosCount = localPhotoCount,
            localStorageMB = localStorageSize / (1024 * 1024),
            cloudRecords = cloudCount,
            estimatedCloudStorageMB = (cloudCount * StorageConfig.MAX_PHOTO_SIZE_KB).toLong() / 1024,
            archiveCount = archiveCount,
            archiveSizeMB = archiveSize / (1024 * 1024)
        )
    }

    private fun countLocalPhotos(): Int {
        val photoDir = context.getExternalFilesDir(null)
        return photoDir?.listFiles()?.count {
            it.name.startsWith("VISITOR_") && it.extension == "jpg"
        } ?: 0
    }

    private fun calculateLocalStorageSize(): Long {
        fun calculateDirectorySize(directory: File?): Long {
            if (directory == null || !directory.exists()) return 0
            var size = 0L
            directory.listFiles()?.forEach { file ->
                size += if (file.isDirectory) calculateDirectorySize(file) else file.length()
            }
            return size
        }
        return calculateDirectorySize(context.getExternalFilesDir(null))
    }

    private fun documentToVisitor(data: Map<String, Any>, id: String): Visitor? {
        return try {
            Visitor(
                id = 0,
                visitorName = data["visitorName"] as? String ?: return null,
                phoneNumber = data["phoneNumber"] as? String,
                idType = (data["idType"] as? String)?.let { IdType.valueOf(it) },
                idNumber = data["idNumber"] as? String,
                purpose = data["purpose"] as? String,
                destination = Destination(
                    id = data["destinationId"] as? String ?: "",
                    type = DestinationType.valueOf((data["destinationType"] as? String ?: "plot").uppercase()),
                    name = data["destinationName"] as? String ?: ""
                ),
                checkInTime = data["checkInTime"] as? Long ?: 0,
                checkOutTime = data["checkOutTime"] as? Long,
                photoPath = data["photoUrl"] as? String,
                exitPhotoPath = data["exitPhotoUrl"] as? String,
                expectedDuration = data["expectedDuration"] as? String,
                escortRequired = data["escortRequired"] as? Boolean ?: false,
                isSynced = true,
                serverId = id
            )
        } catch (e: Exception) {
            null
        }
    }

    // Keep all existing VisitorRepository interface implementations
    override suspend fun saveVisitor(visitor: Visitor): Result<Long> {
        return try {
            val entity = visitor.toEntity()
            val localId = visitorDao.insertVisitor(entity)
            Result.success(localId)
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
        return visitorDao.getVisitorByIdFlow(id).map { it?.toDomain() }
    }

    override suspend fun checkoutVisitor(id: Long, checkOutTime: Long, exitPhotoPath: String?): Result<Unit> {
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
                    // Upload visitor data to Firestore
                    val visitorData = hashMapOf(
                        "visitorName" to entity.visitorName,
                        "phoneNumber" to entity.phoneNumber,
                        "idType" to entity.idType,
                        "idNumber" to entity.idNumber,
                        "purpose" to entity.purpose,
                        "destinationType" to entity.destinationType,
                        "destinationId" to entity.destinationId,
                        "destinationName" to entity.destinationName,
                        "checkInTime" to entity.checkInTime,
                        "checkOutTime" to entity.checkOutTime,
                        "expectedDuration" to entity.expectedDuration,
                        "escortRequired" to entity.escortRequired,
                        "createdAt" to entity.createdAt,
                        "updatedAt" to entity.updatedAt
                    )

                    // Upload photos to Firebase Storage if they exist
                    val photoUrl = entity.photoPath?.let { uploadPhotoToStorage(it, entity.id, "checkin") }
                    val exitPhotoUrl = entity.exitPhotoPath?.let { uploadPhotoToStorage(it, entity.id, "checkout") }

                    visitorData["photoUrl"] = photoUrl
                    visitorData["exitPhotoUrl"] = exitPhotoUrl

                    // Add or update document in Firestore
                    val docRef = if (entity.serverId != null) {
                        firestore.collection(VISITORS_COLLECTION).document(entity.serverId)
                    } else {
                        firestore.collection(VISITORS_COLLECTION).document()
                    }

                    docRef.set(visitorData).await()

                    // Update local entity to mark as synced
                    val updatedEntity = entity.copy(
                        isSynced = true,
                        serverId = docRef.id,
                        updatedAt = System.currentTimeMillis()
                    )
                    visitorDao.updateVisitor(updatedEntity)

                    syncedCount++
                    Log.d(TAG, "Synced visitor: ${entity.visitorName} (ID: ${entity.id})")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to sync visitor: ${entity.id}", e)
                }
            }

            Result.success(syncedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun uploadPhotoToStorage(localPath: String, visitorId: Long, type: String): String? {
        return try {
            val file = File(localPath)
            if (!file.exists()) {
                Log.w(TAG, "Photo file does not exist: $localPath")
                return null
            }

            Log.d(TAG, "Uploading photo: $localPath (size: ${file.length()} bytes)")
            val fileName = "visitor_${visitorId}_${type}_${System.currentTimeMillis()}.jpg"
            val storageRef = storage.reference.child("visitor_photos").child(fileName)

            val uploadTask = storageRef.putFile(android.net.Uri.fromFile(file)).await()
            Log.d(TAG, "Photo uploaded successfully: $fileName")

            val downloadUrl = storageRef.downloadUrl.await().toString()
            Log.d(TAG, "Photo URL: $downloadUrl")

            downloadUrl
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload photo: $localPath - ${e.message}", e)
            // Return null so sync continues even if photo upload fails
            null
        }
    }

    override fun getDestinations(type: DestinationType): Flow<List<Destination>> {
        return destinationDao.getDestinationsByType(type.name.lowercase())
            .map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun refreshDestinations(type: DestinationType): Result<Unit> {
        return try {
            // Fetch destinations from Firestore
            val snapshot = firestore.collection("destinations")
                .whereEqualTo("type", type.name.lowercase())
                .get()
                .await()

            // Convert to entities and update local database
            snapshot.documents.forEach { doc ->
                val entity = com.example.visitormanagement.data.local.entity.DestinationEntity(
                    id = doc.id,
                    type = doc.getString("type") ?: type.name.lowercase(),
                    name = doc.getString("name") ?: "",
                    details = doc.getString("details"),
                    ownerPhone = doc.getString("ownerPhone")
                )
                destinationDao.insertDestination(entity)
            }

            Log.i(TAG, "Refreshed ${snapshot.size()} destinations of type $type from cloud")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to refresh destinations", e)
            Result.failure(e)
        }
    }

    // New method to sync destinations TO cloud
    suspend fun syncDestinationsToCloud(): Result<Int> {
        return try {
            val allDestinations = destinationDao.getAllDestinations()
            var syncedCount = 0

            allDestinations.forEach { entity ->
                try {
                    val destinationData = hashMapOf(
                        "type" to entity.type,
                        "name" to entity.name,
                        "details" to entity.details,
                        "ownerPhone" to entity.ownerPhone
                    )

                    firestore.collection("destinations")
                        .document(entity.id)
                        .set(destinationData)
                        .await()

                    syncedCount++
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to sync destination: ${entity.id}", e)
                }
            }

            Log.i(TAG, "Synced $syncedCount destinations to cloud")
            Result.success(syncedCount)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync destinations to cloud", e)
            Result.failure(e)
        }
    }

    // New method to sync destinations FROM cloud
    suspend fun syncDestinationsFromCloud(): Result<Int> {
        return try {
            val snapshot = firestore.collection("destinations")
                .get()
                .await()

            var syncedCount = 0

            snapshot.documents.forEach { doc ->
                try {
                    val entity = com.example.visitormanagement.data.local.entity.DestinationEntity(
                        id = doc.id,
                        type = doc.getString("type") ?: "",
                        name = doc.getString("name") ?: "",
                        details = doc.getString("details"),
                        ownerPhone = doc.getString("ownerPhone")
                    )
                    destinationDao.insertDestination(entity)
                    syncedCount++
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to sync destination from cloud: ${doc.id}", e)
                }
            }

            Log.i(TAG, "Synced $syncedCount destinations from cloud")
            Result.success(syncedCount)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync destinations from cloud", e)
            Result.failure(e)
        }
    }

    // Combined manual sync method
    suspend fun performManualSync(): Result<ManualSyncReport> {
        val report = ManualSyncReport()

        try {
            Log.i(TAG, "Starting manual sync...")

            // 1. Sync visitors TO cloud
            val visitorResult = syncVisitors()
            report.visitorsSynced = visitorResult.getOrDefault(0)

            // 2. Sync destinations TO cloud
            val destToCloudResult = syncDestinationsToCloud()
            report.destinationsSyncedToCloud = destToCloudResult.getOrDefault(0)

            // 3. Sync destinations FROM cloud
            val destFromCloudResult = syncDestinationsFromCloud()
            report.destinationsSyncedFromCloud = destFromCloudResult.getOrDefault(0)

            report.success = true
            Log.i(TAG, report.summary())

            return Result.success(report)
        } catch (e: Exception) {
            Log.e(TAG, "Manual sync failed", e)
            report.success = false
            report.errorMessage = e.message
            return Result.failure(e)
        }
    }

    override suspend fun login(username: String, password: String): Result<String> {
        return Result.success("mock_token")
    }

    // Add extension functions for entity mapping (copy from existing VisitorRepositoryImpl)
    private fun Visitor.toEntity() = com.example.visitormanagement.data.local.entity.VisitorEntity(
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

    private fun com.example.visitormanagement.data.local.entity.VisitorEntity.toDomain() = Visitor(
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

    private fun com.example.visitormanagement.data.local.entity.DestinationEntity.toDomain() = Destination(
        id = id,
        type = DestinationType.valueOf(type.uppercase()),
        name = name,
        details = details,
        ownerPhone = ownerPhone
    )
}
