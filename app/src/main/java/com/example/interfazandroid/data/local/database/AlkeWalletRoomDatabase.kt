package com.example.interfazandroid.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.interfazandroid.data.local.dao.LocalProfileDao
import com.example.interfazandroid.data.local.dao.LocalSessionDao
import com.example.interfazandroid.data.local.dao.LocalTransactionDao
import com.example.interfazandroid.data.local.entity.LocalProfileEntity
import com.example.interfazandroid.data.local.entity.LocalSessionEntity
import com.example.interfazandroid.data.local.entity.LocalTransactionEntity

@Database(
    entities = [
        LocalSessionEntity::class,
        LocalProfileEntity::class,
        LocalTransactionEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AlkeWalletRoomDatabase : RoomDatabase() {
    abstract fun sessionDao(): LocalSessionDao
    abstract fun profileDao(): LocalProfileDao
    abstract fun transactionDao(): LocalTransactionDao

    companion object {
        const val DATABASE_NAME = "alkewallet_MVVM.db"

        @Volatile
        private var instance: AlkeWalletRoomDatabase? = null

        fun getInstance(context: Context): AlkeWalletRoomDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlkeWalletRoomDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
        }
    }
}
