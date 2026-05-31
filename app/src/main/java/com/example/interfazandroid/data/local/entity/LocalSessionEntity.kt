package com.example.interfazandroid.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_session")
data class LocalSessionEntity(
    @PrimaryKey val id: Int = 1,
    val userId: Int,
    val firstName: String,
    val lastName: String,
    val email: String,
    val accessToken: String,
    val updatedAt: Long = System.currentTimeMillis()
)
