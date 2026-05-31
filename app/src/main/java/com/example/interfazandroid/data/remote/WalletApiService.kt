package com.example.interfazandroid.data.remote

import com.example.interfazandroid.data.remote.dto.DashboardResponseDto
import com.example.interfazandroid.data.remote.dto.LoginRequestDto
import com.example.interfazandroid.data.remote.dto.MoneyRequestDto
import com.example.interfazandroid.data.remote.dto.OperationResponseDto
import com.example.interfazandroid.data.remote.dto.RegisterRequestDto
import com.example.interfazandroid.data.remote.dto.SessionResponseDto
import com.example.interfazandroid.data.remote.dto.TransferRequestDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface WalletApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): SessionResponseDto

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequestDto): SessionResponseDto

    @POST("auth/logout")
    suspend fun logout(@Header("Authorization") authorization: String): OperationResponseDto

    @GET("users/{userId}/dashboard")
    suspend fun dashboard(
        @Header("Authorization") authorization: String,
        @Path("userId") userId: Int
    ): DashboardResponseDto

    @POST("accounts/{userId}/deposit")
    suspend fun deposit(
        @Header("Authorization") authorization: String,
        @Path("userId") userId: Int,
        @Body request: MoneyRequestDto
    ): OperationResponseDto

    @POST("transfers")
    suspend fun transfer(
        @Header("Authorization") authorization: String,
        @Body request: TransferRequestDto
    ): OperationResponseDto

    @GET("health")
    suspend fun healthCheck(): com.example.interfazandroid.data.remote.dto.HealthResponseDto
}
