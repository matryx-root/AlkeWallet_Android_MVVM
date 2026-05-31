package com.example.interfazandroid

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.interfazandroid.ui.wallet.WalletViewModel
import kotlinx.coroutines.launch

class RequestMoneyActivity : ComponentActivity() {
    private val viewModel: WalletViewModel by viewModels {
        WalletViewModel.factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_request_money)

        val session = SessionManager.get(this)
        if (session == null) {
            finish()
            return
        }
        findViewById<TextView>(R.id.transferUserName).text = session.fullName
        findViewById<TextView>(R.id.transferUserEmail).text = session.email

        findViewById<ImageView>(R.id.backButton).setOnClickListener {
            finish()
        }

        val transferButton = findViewById<TextView>(R.id.transferButton)
        lifecycleScope.launch {
            viewModel.state.collect { state ->
                transferButton.isEnabled = !state.loading
                transferButton.text = if (state.loading) "Enviando..." else "Enviar dinero"
                state.message?.let {
                    showMessage(it)
                    val completed = state.completed
                    viewModel.clearTransientState()
                    if (completed) finish()
                }
            }
        }

        transferButton.setOnClickListener {
            val recipientEmail = findViewById<EditText>(R.id.recipientEmailInput).text.toString().trim()
            val amount = findViewById<EditText>(R.id.transferAmountInput).text.toString()
            val note = findViewById<EditText>(R.id.transferNoteInput).text.toString().trim()
            viewModel.transfer(recipientEmail, amount, note)
        }
    }
}
