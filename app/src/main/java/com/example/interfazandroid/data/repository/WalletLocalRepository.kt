package com.example.interfazandroid.data.repository

import android.content.Context
import com.example.interfazandroid.DashboardData
import com.example.interfazandroid.UserSession
import com.example.interfazandroid.WalletTransaction
import com.example.interfazandroid.data.local.database.AlkeWalletRoomDatabase
import com.example.interfazandroid.data.local.entity.LocalProfileEntity
import com.example.interfazandroid.data.local.entity.LocalSessionEntity
import com.example.interfazandroid.data.local.entity.LocalTransactionEntity
import com.example.interfazandroid.data.security.AndroidKeystoreTokenCodec
import com.example.interfazandroid.data.security.TokenCodec

class WalletLocalRepository(
    private val database: AlkeWalletRoomDatabase,
    private val tokenCodec: TokenCodec
) {
    fun saveSession(session: UserSession) {
        database.runInTransaction {
            val currentProfile = database.profileDao().getByUserId(session.id)
            database.sessionDao().upsert(
                LocalSessionEntity(
                    userId = session.id,
                    firstName = session.firstName,
                    lastName = session.lastName,
                    email = session.email,
                    accessToken = tokenCodec.encode(session.accessToken)
                )
            )
            database.profileDao().upsert(
                LocalProfileEntity(
                    userId = session.id,
                    firstName = session.firstName,
                    lastName = session.lastName,
                    email = session.email,
                    balanceClp = currentProfile?.balanceClp ?: 0,
                    profileImageUrl = currentProfile?.profileImageUrl
                )
            )
        }
    }

    fun getActiveSession(): UserSession? {
        return database.sessionDao().getActiveSession()?.let {
            UserSession(
                id = it.userId,
                firstName = it.firstName,
                lastName = it.lastName,
                email = it.email,
                accessToken = tokenCodec.decode(it.accessToken)
            )
        }
    }

    fun getOfflineSessionByEmail(email: String): UserSession? {
        val activeSession = getActiveSession()
        if (activeSession != null && activeSession.email.equals(email, ignoreCase = true)) {
            return activeSession
        }
        val profile = database.profileDao().getByEmail(email) ?: return null
        return UserSession(
            id = profile.userId,
            firstName = profile.firstName,
            lastName = profile.lastName,
            email = profile.email,
            accessToken = OFFLINE_ACCESS_TOKEN
        ).also { saveSession(it) }
    }

    fun saveDashboard(session: UserSession, dashboard: DashboardData) {
        database.runInTransaction {
            database.profileDao().upsert(
                LocalProfileEntity(
                    userId = session.id,
                    firstName = session.firstName,
                    lastName = session.lastName,
                    email = session.email,
                    balanceClp = dashboard.balance,
                    profileImageUrl = null
                )
            )
            database.transactionDao().deleteByUserId(session.id)
            database.transactionDao().insertAll(
                dashboard.transactions.map { it.toEntity(session.id) }
            )
        }
    }

    fun getCachedDashboard(session: UserSession): DashboardData? {
        val profile = database.profileDao().getByUserId(session.id)
        val transactions = database.transactionDao().getByUserId(session.id)
        if (profile == null && transactions.isEmpty()) return null
        return DashboardData(
            balance = profile?.balanceClp ?: 0,
            transactions = transactions.map { it.toModel() }
        )
    }

    fun clearSession() {
        database.sessionDao().clear()
    }

    private fun WalletTransaction.toEntity(userId: Int): LocalTransactionEntity {
        return LocalTransactionEntity(
            remoteId = id,
            userId = userId,
            type = type,
            amountClp = amount,
            note = note,
            senderName = senderName,
            receiverName = receiverName,
            createdAt = createdAt
        )
    }

    private fun LocalTransactionEntity.toModel(): WalletTransaction {
        return WalletTransaction(
            id = remoteId,
            type = type,
            amount = amountClp,
            note = note,
            senderName = senderName,
            receiverName = receiverName,
            createdAt = createdAt
        )
    }

    companion object {
        private const val OFFLINE_ACCESS_TOKEN = "offline-cache-session"

        @Volatile
        private var instance: WalletLocalRepository? = null

        fun get(context: Context): WalletLocalRepository {
            return instance ?: synchronized(this) {
                instance ?: WalletLocalRepository(
                    AlkeWalletRoomDatabase.getInstance(context),
                    AndroidKeystoreTokenCodec(context.applicationContext)
                ).also { instance = it }
            }
        }
    }
}
