package com.example.interfazandroid

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.TextView

class WelcomeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        findViewById<TextView>(R.id.createAccountButton).setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
        findViewById<TextView>(R.id.haveAccountButton).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }
    }
}
