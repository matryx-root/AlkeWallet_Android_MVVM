package com.example.interfazandroid.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.interfazandroid.data.local.entity.LocalProfileEntity

@Dao
interface LocalProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(profile: LocalProfileEntity)

    @Query("SELECT * FROM local_profile WHERE userId = :userId LIMIT 1")
    fun getByUserId(userId: Int): LocalProfileEntity?

    @Query("SELECT * FROM local_profile WHERE lower(email) = lower(:email) LIMIT 1")
    fun getByEmail(email: String): LocalProfileEntity?

    @Query("DELETE FROM local_profile")
    fun clearAll()
}
