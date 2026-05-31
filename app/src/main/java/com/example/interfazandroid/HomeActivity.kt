package com.example.interfazandroid

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.interfazandroid.ui.wallet.WalletViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

class HomeActivity : ComponentActivity() {
    private val viewModel: WalletViewModel by viewModels {
        WalletViewModel.factory(applicationContext)
    }
    private val chileLocale = Locale.forLanguageTag("es-CL")
    private val transactionDateFormatter = DateTimeFormatter
        .ofPattern("dd MMM HH:mm", chileLocale)
        .withZone(ZoneId.systemDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        findViewById<ImageView>(R.id.profileButton).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        findViewById<TextView>(R.id.sendMoneyButton).setOnClickListener {
            startActivity(Intent(this, RequestMoneyActivity::class.java))
        }
        findViewById<TextView>(R.id.addMoneyButton).setOnClickListener {
            startActivity(Intent(this, SendMoneyActivity::class.java))
        }
        findViewById<TextView>(R.id.emptyCaseButton).setOnClickListener {
            startActivity(Intent(this, HomeEmptyActivity::class.java))
        }

        lifecycleScope.launch {
            viewModel.state.collect { state ->
                state.session?.let {
                    findViewById<TextView>(R.id.greetingText).text = "Hola, ${it.firstName}"
                }
                state.dashboard?.let {
                    findViewById<TextView>(R.id.balanceAmountText).text = MoneyFormatter.clp(it.balance)
                    renderTransactions(it.transactions)
                }
                state.message?.let {
                    showMessage(it)
                    viewModel.clearTransientState()
                    if (it.contains("Sesion", ignoreCase = true)) {
                        startActivity(Intent(this@HomeActivity, LoginActivity::class.java))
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

    private fun renderTransactions(transactions: List<WalletTransaction>) {
        val container = findViewById<LinearLayout>(R.id.transactionContainer)
        container.removeAllViews()

        if (transactions.isEmpty()) {
            container.addView(emptyTransactionRow())
            return
        }

        transactions.forEach { transaction ->
            val title = when (transaction.type) {
                "DEPOSIT" -> "Ingreso de dinero"
                "TRANSFER_IN" -> "Recibido de ${transaction.senderName}"
                else -> "Enviado a ${transaction.receiverName}"
            }
            val signedAmount = when (transaction.type) {
                "TRANSFER_OUT" -> "-${MoneyFormatter.clp(transaction.amount)}"
                else -> "+${MoneyFormatter.clp(transaction.amount)}"
            }
            val amountColor = if (transaction.type == "TRANSFER_OUT") {
                Color.rgb(217, 92, 92)
            } else {
                Color.rgb(69, 209, 62)
            }
            val personName = when (transaction.type) {
                "TRANSFER_OUT" -> transaction.receiverName
                "TRANSFER_IN" -> transaction.senderName
                else -> "Alke Wallet"
            }

            container.addView(
                transactionRow(
                    title = title,
                    note = transaction.note,
                    date = formatTransactionDate(transaction.createdAt),
                    amount = signedAmount,
                    amountColor = amountColor,
                    initials = initialsFor(personName),
                    typeMark = if (transaction.type == "TRANSFER_OUT") "-" else "+"
                )
            )
        }
    }

    private fun emptyTransactionRow(): LinearLayout {
        return transactionRow(
            title = "Sin movimientos",
            note = "Aun no existen transacciones",
            date = "",
            amount = "",
            amountColor = Color.GRAY,
            initials = "AW",
            typeMark = ""
        )
    }

    private fun transactionRow(
        title: String,
        note: String,
        date: String,
        amount: String,
        amountColor: Int,
        initials: String,
        typeMark: String
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(18), 0, dp(18))
        }

        row.addView(TextView(this).apply {
            text = initials
            gravity = Gravity.CENTER
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(33, 150, 216))
            background = oval(Color.rgb(234, 248, 254))
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply {
                marginEnd = dp(12)
            }
        })

        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        info.addView(TextView(this).apply {
            text = title
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(30, 37, 44))
        })
        info.addView(TextView(this).apply {
            text = note.ifBlank { "Movimiento wallet" }
            textSize = 12f
            setTextColor(Color.rgb(141, 152, 161))
        })
        if (date.isNotBlank()) {
            info.addView(TextView(this).apply {
                text = date
                textSize = 11f
                setTextColor(Color.rgb(141, 152, 161))
            })
        }
        row.addView(info)

        val amountGroup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        if (typeMark.isNotBlank()) {
            amountGroup.addView(TextView(this).apply {
                text = typeMark
                gravity = Gravity.CENTER
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                background = oval(amountColor)
                layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply {
                    marginEnd = dp(8)
                }
            })
        }
        amountGroup.addView(TextView(this).apply {
            text = amount
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(amountColor)
        })
        row.addView(amountGroup)
        return row
    }

    private fun initialsFor(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return "AW"
        return parts.take(2).joinToString("") { it.take(1) }.uppercase(chileLocale)
    }

    private fun formatTransactionDate(value: String): String {
        return try {
            transactionDateFormatter.format(Instant.parse(value))
        } catch (_: Exception) {
            value.take(16).replace("T", " ")
        }
    }

    private fun oval(color: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
