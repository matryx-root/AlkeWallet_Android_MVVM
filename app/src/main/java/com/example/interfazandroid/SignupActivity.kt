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

class SignupActivity : ComponentActivity() {
    private val viewModel: AuthViewModel by viewModels {
        AuthViewModel.factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        val firstNameInput = findViewById<EditText>(R.id.firstNameInput)
        val lastNameInput = findViewById<EditText>(R.id.lastNameInput)
        val emailInput = findViewById<EditText>(R.id.signupEmailInput)
        val passwordInput = findViewById<EditText>(R.id.signupPasswordInput)
        val confirmPasswordInput = findViewById<EditText>(R.id.signupConfirmPasswordInput)
        val signupButton = findViewById<TextView>(R.id.signupButton)
        passwordInput.enablePasswordVisibilityToggle()
        confirmPasswordInput.enablePasswordVisibilityToggle()

        lifecycleScope.launch {
            viewModel.state.collect { state ->
                signupButton.isEnabled = !state.loading
                signupButton.text = if (state.loading) "Creando cuenta..." else "Enviar Datos"
                state.message?.let {
                    showMessage(it)
                    viewModel.clearTransientState()
                }
                state.session?.let {
                    startActivity(Intent(this@SignupActivity, HomeActivity::class.java))
                    finish()
                }
            }
        }

        signupButton.setOnClickListener {
            val firstName = firstNameInput.text.toString().trim()
            val lastName = lastNameInput.text.toString().trim()
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            val confirmPassword = confirmPasswordInput.text.toString()
            viewModel.register(firstName, lastName, email, password, confirmPassword)
        }
        findViewById<TextView>(R.id.goToLoginButton).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
