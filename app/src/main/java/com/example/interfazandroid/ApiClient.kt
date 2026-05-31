package com.example.interfazandroid

import android.content.Context
import kotlinx.coroutines.runBlocking

data class WalletTransaction(
    val id: Long?,
    val type: String,
    val amount: Long,
    val note: String,
    val senderName: String,
    val receiverName: String,
    val createdAt: String
)

data class DashboardData(
    val balance: Long,
    val transactions: List<WalletTransaction>
)

object ApiClient {
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun login(email: String, password: String): UserSession = runBlocking {
        AppContainer.remote().login(email, password)
    }

    fun register(firstName: String, lastName: String, email: String, password: String): UserSession = runBlocking {
        AppContainer.remote().register(firstName, lastName, email, password)
    }

    fun dashboard(userId: Int): DashboardData = runBlocking {
        val session = requireSession(userId)
        AppContainer.remote().dashboard(session)
    }

    fun deposit(userId: Int, amount: Long, note: String) = runBlocking {
        val session = requireSession(userId)
        AppContainer.remote().deposit(session, amount, note)
    }

    fun transfer(fromUserId: Int, toEmail: String, amount: Long, note: String) = runBlocking {
        val session = requireSession(fromUserId)
        AppContainer.remote().transfer(session, toEmail, amount, note)
    }

    fun logout() = runBlocking {
        val token = appContext?.let { SessionManager.get(it)?.accessToken }.orEmpty()
        if (token.isNotBlank()) AppContainer.remote().logout(token)
    }

    private fun requireSession(userId: Int): UserSession {
        val context = appContext ?: throw AuthenticationRequiredException()
        val session = SessionManager.get(context) ?: throw AuthenticationRequiredException()
        if (session.id != userId) throw AuthenticationRequiredException("Sesion local no corresponde al usuario activo")
        return session
    }
}
