package com.example.interfazandroid

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        lifecycleScope.launch {
            delay(2200)
            val session = SessionManager.get(this@SplashActivity) ?: withContext(Dispatchers.IO) {
                AppContainer.local(applicationContext).getActiveSession()
            }?.also {
                SessionManager.save(this@SplashActivity, it)
            }
            val nextActivity = if (session == null) {
                WelcomeActivity::class.java
            } else {
                HomeActivity::class.java
            }
            startActivity(Intent(this@SplashActivity, nextActivity))
            finish()
        }
    }
}
