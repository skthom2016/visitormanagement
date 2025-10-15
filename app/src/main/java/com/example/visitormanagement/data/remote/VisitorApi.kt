package com.example.visitormanagement.data.remote

import com.example.visitormanagement.data.remote.dto.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface VisitorApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @Multipart
    @POST("api/visitors")
    suspend fun createVisitor(
        @Part("data") data: RequestBody,
        @Part photo: MultipartBody.Part?
    ): Response<VisitorResponse>

    @Multipart
    @PATCH("api/visitors/{id}/checkout")
    suspend fun checkoutVisitor(
        @Path("id") id: String,
        @Part("data") data: RequestBody,
        @Part exitPhoto: MultipartBody.Part?
    ): Response<VisitorResponse>

    @GET("api/destinations")
    suspend fun getDestinations(
        @Query("type") type: String
    ): Response<List<DestinationResponse>>

    @GET("api/visitors")
    suspend fun getVisitors(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<List<VisitorResponse>>
}
