package com.example.visitormanagement.domain.model

data class Visitor(
    val id: Long = 0,
    val visitorName: String,
    val phoneNumber: String? = null,
    val idType: IdType? = null,
    val idNumber: String? = null,
    val purpose: String? = null,
    val destination: Destination,
    val checkInTime: Long,
    val checkOutTime: Long? = null,
    val photoPath: String? = null,
    val exitPhotoPath: String? = null,
    val expectedDuration: String? = null,
    val escortRequired: Boolean = false,
    val isSynced: Boolean = false,
    val serverId: String? = null
)

enum class IdType(val displayName: String) {
    AADHAR("Aadhar Card"),
    DRIVING_LICENSE("Driving License"),
    PASSPORT("Passport"),
    OTHER("Other")
}

data class Destination(
    val id: String,
    val type: DestinationType,
    val name: String,
    val details: String? = null,
    val ownerPhone: String? = null
)

enum class DestinationType(val displayName: String) {
    PLOT("Plot Number"),
    RESIDENT("Resident Name"),
    OFFICE("Office")
}
