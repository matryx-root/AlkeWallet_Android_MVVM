package com.example.interfazandroid

import android.content.Context
import com.example.interfazandroid.data.remote.RetrofitWalletClient
import com.example.interfazandroid.data.remote.WalletRemoteDataSource
import com.example.interfazandroid.data.repository.AuthRepository
import com.example.interfazandroid.data.repository.ProfileRepository
import com.example.interfazandroid.data.repository.WalletLocalRepository
import com.example.interfazandroid.data.repository.WalletRepository

object AppContainer {
    @Volatile
    private var remoteDataSource: WalletRemoteDataSource? = null

    fun remote(): WalletRemoteDataSource {
        return remoteDataSource ?: synchronized(this) {
            remoteDataSource ?: WalletRemoteDataSource(
                RetrofitWalletClient.createServices()
            ).also { remoteDataSource = it }
        }
    }

    fun local(context: Context): WalletLocalRepository = WalletLocalRepository.get(context)

    fun authRepository(context: Context): AuthRepository {
        val appContext = context.applicationContext
        return AuthRepository(appContext, remote(), local(appContext))
    }

    fun walletRepository(context: Context): WalletRepository {
        val appContext = context.applicationContext
        return WalletRepository(appContext, remote(), local(appContext))
    }

    fun profileRepository(context: Context): ProfileRepository {
        val appContext = context.applicationContext
        return ProfileRepository(appContext, walletRepository(appContext))
    }
}
