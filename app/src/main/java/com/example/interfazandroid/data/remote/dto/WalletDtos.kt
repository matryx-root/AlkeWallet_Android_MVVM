package com.example.interfazandroid.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class LoginRequestDto(
    val email: String,
    val password: String
)

data class RegisterRequestDto(
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String
)

data class MoneyRequestDto(
    val amount: Long,
    val note: String
)

data class TransferRequestDto(
    val fromUserId: Int,
    val toEmail: String,
    val amount: Long,
    val note: String
)

data class SessionResponseDto(
    val user: RemoteUserDto,
    val accessToken: String
)

data class DashboardResponseDto(
    val user: RemoteUserDto,
    val transactions: List<RemoteTransactionDto> = emptyList()
)

data class OperationResponseDto(
    val ok: Boolean = true,
    val user: RemoteUserDto? = null
)

data class RemoteUserDto(
    val id: Int,
    val firstName: String? = null,
    val lastName: String? = null,
    val email: String,
    @SerializedName("balance_clp") val balanceClp: JsonElement? = null
)

data class RemoteTransactionDto(
    val id: Long? = null,
    val type: String,
    @SerializedName("amount_clp") val amountClp: JsonElement,
    val note: String? = null,
    @SerializedName("sender_name") val senderName: String? = null,
    @SerializedName("receiver_name") val receiverName: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class ApiErrorDto(
    val error: String? = null
)

data class HealthResponseDto(
    val ok: Boolean = true,
    val database: String? = null
)
