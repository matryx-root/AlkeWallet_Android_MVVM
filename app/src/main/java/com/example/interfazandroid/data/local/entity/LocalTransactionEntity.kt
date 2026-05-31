package com.example.interfazandroid.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "local_transaction",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["createdAt"])
    ]
)
data class LocalTransactionEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val remoteId: Long?,
    val userId: Int,
    val type: String,
    val amountClp: Long,
    val note: String,
    val senderName: String,
    val receiverName: String,
    val createdAt: String,
    val cachedAt: Long = System.currentTimeMillis()
)
