package com.example.interfazandroid.data.repository

import android.content.Context
import com.example.interfazandroid.SessionManager
import com.example.interfazandroid.UserSession
import java.net.URLEncoder

interface ProfileRepositoryContract {
    fun currentSession(): UserSession?
    fun avatarUrl(session: UserSession): String
    suspend fun logout()
    suspend fun isWalletOnline(): Boolean
}

class ProfileRepository(
    private val context: Context,
    private val walletRepository: WalletRepositoryContract
) : ProfileRepositoryContract {
    override fun currentSession(): UserSession? = SessionManager.get(context)

    override fun avatarUrl(session: UserSession): String {
        val seed = URLEncoder.encode(session.fullName.ifBlank { session.email }, "UTF-8")
        return "https://api.dicebear.com/9.x/initials/png?seed=$seed&backgroundColor=eaf8fe&fontWeight=700"
    }

    override suspend fun logout() {
        walletRepository.logout()
    }

    override suspend fun isWalletOnline(): Boolean {
        return walletRepository.isOnline()
    }
}
