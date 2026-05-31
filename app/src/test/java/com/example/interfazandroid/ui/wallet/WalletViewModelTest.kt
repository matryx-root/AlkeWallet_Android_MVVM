package com.example.interfazandroid.ui.wallet

import com.example.interfazandroid.DashboardData
import com.example.interfazandroid.MainDispatcherRule
import com.example.interfazandroid.UserSession
import com.example.interfazandroid.WalletTransaction
import com.example.interfazandroid.data.repository.DashboardSource
import com.example.interfazandroid.data.repository.WalletDashboardResult
import com.example.interfazandroid.data.repository.WalletRepositoryContract
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WalletViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun loadDashboardCanRenderOfflineCache() = runTest {
        val viewModel = WalletViewModel(FakeWalletRepository(DashboardSource.CACHE))

        viewModel.loadDashboard()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.offline)
        assertEquals(124500L, viewModel.state.value.dashboard?.balance)
        assertEquals("Mostrando datos locales sin conexion", viewModel.state.value.message)
    }

    @Test
    fun loadDashboardShowsRoomCacheBeforeSlowRemoteFinishes() = runTest {
        val viewModel = WalletViewModel(
            FakeWalletRepository(
                source = DashboardSource.ONLINE,
                remoteDelayMs = 5_000,
                cachedBeforeRemote = true
            )
        )

        viewModel.loadDashboard()
        runCurrent()

        assertTrue(viewModel.state.value.offline)
        assertFalse(viewModel.state.value.loading)
        assertEquals(124500L, viewModel.state.value.dashboard?.balance)
        assertEquals("Mostrando datos locales sin conexion", viewModel.state.value.message)

        advanceTimeBy(5_000)
        runCurrent()

        assertFalse(viewModel.state.value.offline)
        assertEquals(124500L, viewModel.state.value.dashboard?.balance)
    }

    @Test
    fun depositRejectsInvalidAmountBeforeRepositoryCall() = runTest {
        val repository = FakeWalletRepository(DashboardSource.ONLINE)
        val viewModel = WalletViewModel(repository)

        viewModel.deposit("0", "")

        assertFalse(repository.depositCalled)
        assertEquals("Ingresa un monto valido", viewModel.state.value.message)
    }

    @Test
    fun transferMarksOperationCompletedWhenRepositorySucceeds() = runTest {
        val repository = FakeWalletRepository(DashboardSource.ONLINE)
        val viewModel = WalletViewModel(repository)

        viewModel.transfer("javier@alke.cl", "1.000", "Prueba")
        advanceUntilIdle()

        assertTrue(repository.transferCalled)
        assertTrue(viewModel.state.value.completed)
        assertEquals("Transferencia realizada", viewModel.state.value.message)
    }

    private class FakeWalletRepository(
        private val source: DashboardSource,
        private val remoteDelayMs: Long = 0,
        private val cachedBeforeRemote: Boolean = false
    ) : WalletRepositoryContract {
        var depositCalled = false
        var transferCalled = false
        private val session = UserSession(1, "Valentina", "Alvarez", "valentina@alke.cl", "token")
        private val dashboard = DashboardData(
            balance = 124500,
            transactions = listOf(
                WalletTransaction(1, "DEPOSIT", 124500, "Saldo inicial", "", "Valentina Alvarez", "2026-05-25T10:00:00.000Z")
            )
        )

        override suspend fun activeSession(): UserSession? = session

        override suspend fun cachedDashboard(): WalletDashboardResult? {
            return if (cachedBeforeRemote) {
                WalletDashboardResult(session, dashboard, DashboardSource.CACHE)
            } else {
                null
            }
        }

        override suspend fun dashboard(): WalletDashboardResult {
            if (remoteDelayMs > 0) delay(remoteDelayMs)
            return WalletDashboardResult(session, dashboard, source)
        }

        override suspend fun deposit(amount: Long, note: String): WalletDashboardResult {
            depositCalled = true
            return WalletDashboardResult(session, dashboard, source)
        }

        override suspend fun transfer(toEmail: String, amount: Long, note: String): WalletDashboardResult {
            transferCalled = true
            return WalletDashboardResult(session, dashboard, source)
        }

        override suspend fun logout() = Unit

        override suspend fun isOnline(): Boolean = true
    }
}
