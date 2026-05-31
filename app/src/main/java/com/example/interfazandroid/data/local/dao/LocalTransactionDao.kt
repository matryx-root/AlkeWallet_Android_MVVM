package com.example.interfazandroid.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.interfazandroid.data.local.entity.LocalTransactionEntity

@Dao
interface LocalTransactionDao {
    @Insert
    fun insertAll(transactions: List<LocalTransactionEntity>)

    @Query("SELECT * FROM local_transaction WHERE userId = :userId ORDER BY createdAt DESC, localId DESC")
    fun getByUserId(userId: Int): List<LocalTransactionEntity>

    @Query("DELETE FROM local_transaction WHERE userId = :userId")
    fun deleteByUserId(userId: Int)

    @Query("DELETE FROM local_transaction")
    fun clearAll()
}
