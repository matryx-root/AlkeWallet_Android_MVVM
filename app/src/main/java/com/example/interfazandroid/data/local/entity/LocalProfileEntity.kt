package com.example.interfazandroid.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "local_profile",
    indices = [
        Index(value = ["email"], unique = true)
    ]
)
data class LocalProfileEntity(
    @PrimaryKey val userId: Int,
    val firstName: String,
    val lastName: String,
    val email: String,
    val balanceClp: Long,
    val profileImageUrl: String?,
    val updatedAt: Long = System.currentTimeMillis()
)
