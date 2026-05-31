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

class SendMoneyActivity : ComponentActivity() {
    private val viewModel: WalletViewModel by viewModels {
        WalletViewModel.factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_send_money)

        val session = SessionManager.get(this)
        if (session == null) {
            finish()
            return
        }
        findViewById<TextView>(R.id.depositUserName).text = session.fullName
        findViewById<TextView>(R.id.depositUserEmail).text = session.email

        findViewById<ImageView>(R.id.backButton).setOnClickListener {
            finish()
        }

        val depositButton = findViewById<TextView>(R.id.depositButton)
        lifecycleScope.launch {
            viewModel.state.collect { state ->
                depositButton.isEnabled = !state.loading
                depositButton.text = if (state.loading) "Guardando..." else "Ingresar dinero"
                state.message?.let {
                    showMessage(it)
                    val completed = state.completed
                    viewModel.clearTransientState()
                    if (completed) finish()
                }
            }
        }

        depositButton.setOnClickListener {
            val amount = findViewById<EditText>(R.id.depositAmountInput).text.toString()
            val note = findViewById<EditText>(R.id.depositNoteInput).text.toString().trim()
            viewModel.deposit(amount, note)
        }
    }
}
