package com.example.interfazandroid

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.interfazandroid.ui.auth.AuthViewModel
import kotlinx.coroutines.launch

class LoginActivity : ComponentActivity() {
    private val viewModel: AuthViewModel by viewModels {
        AuthViewModel.factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val emailInput = findViewById<EditText>(R.id.emailInput)
        val passwordInput = findViewById<EditText>(R.id.passwordInput)
        val loginButton = findViewById<TextView>(R.id.loginButton)
        passwordInput.enablePasswordVisibilityToggle()

        lifecycleScope.launch {
            viewModel.state.collect { state ->
                loginButton.isEnabled = !state.loading
                loginButton.text = if (state.loading) "Ingresando..." else "Login"
                state.message?.let {
                    showMessage(it)
                    viewModel.clearTransientState()
                }
                state.session?.let {
                    startActivity(Intent(this@LoginActivity, HomeActivity::class.java))
                    finish()
                }
            }
        }

        loginButton.setOnClickListener {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            viewModel.login(email, password)
        }
        findViewById<TextView>(R.id.goToSignupButton).setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }
}
