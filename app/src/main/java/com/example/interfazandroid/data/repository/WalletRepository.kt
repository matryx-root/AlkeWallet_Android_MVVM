package com.example.interfazandroid.data.repository

import android.content.Context
import com.example.interfazandroid.AuthenticationRequiredException
import com.example.interfazandroid.DashboardData
import com.example.interfazandroid.ServerUnavailableException
import com.example.interfazandroid.SessionManager
import com.example.interfazandroid.UserSession
import com.example.interfazandroid.data.remote.WalletRemoteDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class DashboardSource {
    ONLINE,
    CACHE
}

data class WalletDashboardResult(
    val session: UserSession,
    val dashboard: DashboardData,
    val source: DashboardSource
)

interface WalletRepositoryContract {
    suspend fun activeSession(): UserSession?
    suspend fun cachedDashboard(): WalletDashboardResult?
    suspend fun dashboard(): WalletDashboardResult
    suspend fun deposit(amount: Long, note: String): WalletDashboardResult
    suspend fun transfer(toEmail: String, amount: Long, note: String): WalletDashboardResult
    suspend fun logout()
    suspend fun isOnline(): Boolean
}

class WalletRepository(
    private val context: Context,
    private val remoteDataSource: WalletRemoteDataSource,
    private val localRepository: WalletLocalRepository
) : WalletRepositoryContract {
    override suspend fun activeSession(): UserSession? = withContext(Dispatchers.IO) {
        SessionManager.get(context) ?: localRepository.getActiveSession()?.also {
            SessionManager.save(context, it)
        }
    }

    override suspend fun cachedDashboard(): WalletDashboardResult? = withContext(Dispatchers.IO) {
        val session = requireSession()
        localRepository.getCachedDashboard(session)?.let {
            WalletDashboardResult(session, it, DashboardSource.CACHE)
        }
    }

    override suspend fun dashboard(): WalletDashboardResult = withContext(Dispatchers.IO) {
        val session = requireSession()
        val cached = localRepository.getCachedDashboard(session)
        if (cached != null && shouldUseCacheOnly()) {
            return@withContext WalletDashboardResult(session, cached, DashboardSource.CACHE)
        }
        try {
            val dashboard = remoteDataSource.dashboard(session)
            localRepository.saveDashboard(session, dashboard)
            clearOfflineCooldown()
            WalletDashboardResult(session, dashboard, DashboardSource.ONLINE)
        } catch (error: ServerUnavailableException) {
            markServerUnavailable()
            cached ?: throw error
            WalletDashboardResult(session, cached, DashboardSource.CACHE)
        }
    }

    override suspend fun deposit(amount: Long, note: String): WalletDashboardResult = withContext(Dispatchers.IO) {
        val session = requireSession()
        if (shouldUseCacheOnly()) throw ServerUnavailableException()
        try {
            remoteDataSource.deposit(session, amount, note.ifBlank { "Ingreso de dinero" })
            clearOfflineCooldown()
        } catch (error: ServerUnavailableException) {
            markServerUnavailable()
            throw error
        }
        dashboard()
    }

    override suspend fun transfer(toEmail: String, amount: Long, note: String): WalletDashboardResult =
        withContext(Dispatchers.IO) {
            val session = requireSession()
            if (shouldUseCacheOnly()) throw ServerUnavailableException()
            try {
                remoteDataSource.transfer(session, toEmail, amount, note.ifBlank { "Transferencia" })
                clearOfflineCooldown()
            } catch (error: ServerUnavailableException) {
                markServerUnavailable()
                throw error
            }
            dashboard()
        }

    override suspend fun logout() = withContext(Dispatchers.IO) {
        val token = SessionManager.get(context)?.accessToken.orEmpty()
        if (token.isNotBlank()) {
            runCatching { remoteDataSource.logout(token) }
        }
        SessionManager.clear(context)
        localRepository.clearSession()
    }

    override suspend fun isOnline(): Boolean {
        val online = remoteDataSource.healthCheck()
        if (online) {
            clearOfflineCooldown()
        } else {
            markServerUnavailable()
        }
        return online
    }

    private fun requireSession(): UserSession {
        return SessionManager.get(context) ?: localRepository.getActiveSession() ?: throw AuthenticationRequiredException()
    }

    private fun shouldUseCacheOnly(): Boolean {
        return System.currentTimeMillis() < retryOnlineAfterMs
    }

    private fun markServerUnavailable() {
        retryOnlineAfterMs = System.currentTimeMillis() + OFFLINE_RETRY_COOLDOWN_MS
    }

    private fun clearOfflineCooldown() {
        retryOnlineAfterMs = 0L
    }

    private companion object {
        private const val OFFLINE_RETRY_COOLDOWN_MS = 15_000L

        @Volatile
        private var retryOnlineAfterMs: Long = 0L
    }
}
