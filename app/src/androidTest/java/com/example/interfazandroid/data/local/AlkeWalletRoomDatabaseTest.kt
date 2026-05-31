package com.example.interfazandroid.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.interfazandroid.DashboardData
import com.example.interfazandroid.UserSession
import com.example.interfazandroid.WalletTransaction
import com.example.interfazandroid.data.local.database.AlkeWalletRoomDatabase
import com.example.interfazandroid.data.repository.WalletLocalRepository
import com.example.interfazandroid.data.security.PlainTokenCodec
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlkeWalletRoomDatabaseTest {
    private lateinit var database: AlkeWalletRoomDatabase
    private lateinit var repository: WalletLocalRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AlkeWalletRoomDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WalletLocalRepository(database, PlainTokenCodec)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun roomPersistsSessionProfileAndTransactions() {
        val session = UserSession(1, "Valentina", "Alvarez", "valentina@alke.cl", "token")
        repository.saveSession(session)
        repository.saveDashboard(
            session,
            DashboardData(
                balance = 100000,
                transactions = listOf(
                    WalletTransaction(10, "DEPOSIT", 100000, "Deposito test", "", "Valentina Alvarez", "2026-05-25T10:00:00.000Z")
                )
            )
        )

        val activeSession = repository.getActiveSession()
        val cachedDashboard = repository.getCachedDashboard(session)

        assertNotNull(activeSession)
        assertEquals("valentina@alke.cl", activeSession?.email)
        assertEquals("token", activeSession?.accessToken)
        assertEquals(100000L, cachedDashboard?.balance)
        assertEquals(1, cachedDashboard?.transactions?.size)
    }
}
