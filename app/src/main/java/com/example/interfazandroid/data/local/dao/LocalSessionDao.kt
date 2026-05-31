package com.example.interfazandroid.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.interfazandroid.data.local.entity.LocalSessionEntity

@Dao
interface LocalSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(session: LocalSessionEntity)

    @Query("SELECT * FROM local_session WHERE id = 1 LIMIT 1")
    fun getActiveSession(): LocalSessionEntity?

    @Query("DELETE FROM local_session")
    fun clear()
}
