package com.example.visitormanagement.data.remote.dto

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    val username: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val userId: String,
    val role: String
)

data class VisitorRequest(
    @SerializedName("visitor_name") val visitorName: String,
    @SerializedName("phone_number") val phoneNumber: String?,
    @SerializedName("id_type") val idType: String?,
    @SerializedName("id_number") val idNumber: String?,
    val purpose: String?,
    @SerializedName("destination_type") val destinationType: String,
    @SerializedName("destination_id") val destinationId: String,
    @SerializedName("destination_name") val destinationName: String,
    @SerializedName("check_in_time") val checkInTime: Long,
    @SerializedName("expected_duration") val expectedDuration: String?,
    @SerializedName("escort_required") val escortRequired: Boolean
)

data class VisitorResponse(
    val id: String,
    @SerializedName("visitor_name") val visitorName: String,
    @SerializedName("check_in_time") val checkInTime: Long,
    @SerializedName("check_out_time") val checkOutTime: Long?,
    @SerializedName("photo_url") val photoUrl: String?
)

data class CheckoutRequest(
    @SerializedName("check_out_time") val checkOutTime: Long
)

data class DestinationResponse(
    val id: String,
    val type: String,
    val name: String,
    val details: String?,
    @SerializedName("owner_phone") val ownerPhone: String?
)
