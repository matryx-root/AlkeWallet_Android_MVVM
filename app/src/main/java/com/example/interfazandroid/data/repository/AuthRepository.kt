package com.example.interfazandroid.data.repository

import android.content.Context
import com.example.interfazandroid.ServerUnavailableException
import com.example.interfazandroid.SessionManager
import com.example.interfazandroid.UserSession
import com.example.interfazandroid.data.remote.WalletRemoteDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface AuthRepositoryContract {
    suspend fun login(email: String, password: String): UserSession
    suspend fun register(firstName: String, lastName: String, email: String, password: String): UserSession
}

class AuthRepository(
    private val context: Context,
    private val remoteDataSource: WalletRemoteDataSource,
    private val localRepository: WalletLocalRepository
) : AuthRepositoryContract {
    override suspend fun login(email: String, password: String): UserSession = withContext(Dispatchers.IO) {
        try {
            val session = remoteDataSource.login(email, password)
            SessionManager.save(context, session)
            localRepository.saveSession(session)
            session
        } catch (error: ServerUnavailableException) {
            val cachedSession = localRepository.getOfflineSessionByEmail(email)
            if (cachedSession != null) {
                SessionManager.save(context, cachedSession)
                cachedSession
            } else {
                throw ServerUnavailableException(
                    "Sin conexion al servidor. Para usar offline, inicia sesion online al menos una vez con este usuario."
                )
            }
        }
    }

    override suspend fun register(
        firstName: String,
        lastName: String,
        email: String,
        password: String
    ): UserSession = withContext(Dispatchers.IO) {
        val session = remoteDataSource.register(firstName, lastName, email, password)
        SessionManager.save(context, session)
        localRepository.saveSession(session)
        session
    }
}
