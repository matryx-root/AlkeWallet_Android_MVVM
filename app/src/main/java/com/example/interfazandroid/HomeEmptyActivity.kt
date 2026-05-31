package com.example.interfazandroid

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.interfazandroid.ui.wallet.WalletViewModel
import kotlinx.coroutines.launch

class HomeEmptyActivity : ComponentActivity() {
    private val viewModel: WalletViewModel by viewModels {
        WalletViewModel.factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home_empty)

        findViewById<ImageView>(R.id.profileButton).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        findViewById<TextView>(R.id.sendMoneyButton).setOnClickListener {
            startActivity(Intent(this, RequestMoneyActivity::class.java))
        }
        findViewById<TextView>(R.id.addMoneyButton).setOnClickListener {
            startActivity(Intent(this, SendMoneyActivity::class.java))
        }

        lifecycleScope.launch {
            viewModel.state.collect { state ->
                state.session?.let {
                    findViewById<TextView>(R.id.greetingText).text = "Hola, ${it.firstName}"
                }
                state.dashboard?.let {
                    findViewById<TextView>(R.id.balanceAmountText).text = MoneyFormatter.clp(it.balance)
                }
                state.message?.let {
                    showMessage(it)
                    viewModel.clearTransientState()
                    if (it.contains("Sesion", ignoreCase = true)) {
                        startActivity(Intent(this@HomeEmptyActivity, LoginActivity::class.java))
                        finish()
                    }
                }
            }
        }
    }

override fun onResume() {
        super.onResume()
        viewModel.loadDashboard()
    }
}
