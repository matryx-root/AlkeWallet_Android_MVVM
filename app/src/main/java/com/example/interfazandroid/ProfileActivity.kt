package com.example.interfazandroid

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.interfazandroid.ui.profile.ProfileViewModel
import com.squareup.picasso.Picasso
import kotlinx.coroutines.launch

class ProfileActivity : ComponentActivity() {
    private val viewModel: ProfileViewModel by viewModels {
        ProfileViewModel.factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        findViewById<ImageView>(R.id.backButton).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.logoutButton).setOnClickListener {
            viewModel.logout()
        }

        lifecycleScope.launch {
            viewModel.state.collect { state ->
                state.session?.let { session ->
                    findViewById<TextView>(R.id.profileInitials).text = session.initials
                    findViewById<TextView>(R.id.profileName).text = session.fullName
                    findViewById<TextView>(R.id.profileEmail).text = session.email
                    state.avatarUrl?.let { avatarUrl ->
                        Picasso.get()
                            .load(avatarUrl)
                            .placeholder(R.drawable.bg_profile_photo)
                            .error(R.drawable.bg_profile_photo)
                            .into(findViewById<ImageView>(R.id.profileAvatarImage))
                    }
                }
                state.message?.let {
                    showMessage(it)
                    viewModel.clearMessage()
                }
                if (state.loggedOut) {
                    val intent = Intent(this@ProfileActivity, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                }
            }
        }
        viewModel.loadProfile()
    }
}
