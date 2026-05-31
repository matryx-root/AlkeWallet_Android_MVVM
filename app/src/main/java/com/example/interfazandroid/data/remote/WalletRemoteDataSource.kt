package com.example.interfazandroid.data.remote

import com.example.interfazandroid.DashboardData
import com.example.interfazandroid.ServerUnavailableException
import com.example.interfazandroid.UserSession
import com.example.interfazandroid.WalletTransaction
import com.example.interfazandroid.data.remote.dto.ApiErrorDto
import com.example.interfazandroid.data.remote.dto.DashboardResponseDto
import com.example.interfazandroid.data.remote.dto.LoginRequestDto
import com.example.interfazandroid.data.remote.dto.MoneyRequestDto
import com.example.interfazandroid.data.remote.dto.OperationResponseDto
import com.example.interfazandroid.data.remote.dto.RegisterRequestDto
import com.example.interfazandroid.data.remote.dto.RemoteTransactionDto
import com.example.interfazandroid.data.remote.dto.RemoteUserDto
import com.example.interfazandroid.data.remote.dto.SessionResponseDto
import com.example.interfazandroid.data.remote.dto.TransferRequestDto
import com.google.gson.Gson
import com.google.gson.JsonElement
import java.io.IOException
import retrofit2.HttpException

class WalletRemoteDataSource(
    private val services: List<WalletApiService>,
    private val gson: Gson = Gson()
) {
    suspend fun login(email: String, password: String): UserSession {
        return callRemote {
            it.login(LoginRequestDto(email = email, password = password))
        }.toSession()
    }

    suspend fun register(firstName: String, lastName: String, email: String, password: String): UserSession {
        return callRemote {
            it.register(
                RegisterRequestDto(
                    firstName = firstName,
                    lastName = lastName,
                    email = email,
                    password = password
                )
            )
        }.toSession()
    }

    suspend fun logout(token: String) {
        callRemote {
            it.logout(token.authorizationHeader())
        }
    }

    suspend fun dashboard(session: UserSession): DashboardData {
        return callRemote {
            it.dashboard(session.accessToken.authorizationHeader(), session.id)
        }.toDashboard()
    }

    suspend fun deposit(session: UserSession, amount: Long, note: String): OperationResponseDto {
        return callRemote {
            it.deposit(
                session.accessToken.authorizationHeader(),
                session.id,
                MoneyRequestDto(amount = amount, note = note)
            )
        }
    }

    suspend fun transfer(session: UserSession, toEmail: String, amount: Long, note: String): OperationResponseDto {
        return callRemote {
            it.transfer(
                session.accessToken.authorizationHeader(),
                TransferRequestDto(
                    fromUserId = session.id,
                    toEmail = toEmail,
                    amount = amount,
                    note = note
                )
            )
        }
    }

    suspend fun healthCheck(): Boolean {
        return try {
            callRemote { it.healthCheck() }
            true
        } catch (e: Exception) {
            false
        }
    }

    private suspend fun <T> callRemote(block: suspend (WalletApiService) -> T): T {
        var lastNetworkError: IOException? = null
        services.forEach { service ->
            try {
                return block(service)
            } catch (error: IOException) {
                lastNetworkError = error
            } catch (error: HttpException) {
                throw IllegalStateException(error.publicMessage())
            }
        }
        throw ServerUnavailableException(lastNetworkError?.message ?: ServerUnavailableException().message.orEmpty())
    }

    private fun HttpException.publicMessage(): String {
        val body = response()?.errorBody()?.string().orEmpty()
        if (body.isBlank()) return message()
        return runCatching {
            gson.fromJson(body, ApiErrorDto::class.java).error
        }.getOrNull().takeUnless { it.isNullOrBlank() } ?: message()
    }

    private fun SessionResponseDto.toSession(): UserSession {
        return user.toSession(accessToken)
    }

    private fun RemoteUserDto.toSession(token: String): UserSession {
        val parts = firstAndLastName()
        return UserSession(
            id = id,
            firstName = parts.first,
            lastName = parts.second,
            email = email,
            accessToken = token
        )
    }

    private fun DashboardResponseDto.toDashboard(): DashboardData {
        return DashboardData(
            balance = user.balanceClp.asLongClp(),
            transactions = transactions.map { it.toModel() }
        )
    }

    private fun RemoteTransactionDto.toModel(): WalletTransaction {
        return WalletTransaction(
            id = id,
            type = type,
            amount = amountClp.asLongClp(),
            note = note.orEmpty(),
            senderName = senderName.orEmpty(),
            receiverName = receiverName.orEmpty(),
            createdAt = createdAt.orEmpty()
        )
    }

    private fun RemoteUserDto.firstAndLastName(): Pair<String, String> {
        val first = firstName.orEmpty().trim()
        val last = lastName.orEmpty().trim()
        return first to last
    }

    private fun String.authorizationHeader(): String = "Bearer $this"

    private fun JsonElement?.asLongClp(): Long {
        if (this == null || isJsonNull) return 0L
        return runCatching { asLong }
            .recoverCatching { asDouble.toLong() }
            .recoverCatching { asString.toDouble().toLong() }
            .getOrDefault(0L)
    }
}
