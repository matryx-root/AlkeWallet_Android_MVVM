package com.example.interfazandroid

import android.app.Application

class AlkeWalletApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ApiClient.init(this)
    }
}
