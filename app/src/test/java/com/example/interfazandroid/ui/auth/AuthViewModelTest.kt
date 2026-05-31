package com.example.interfazandroid.ui.auth

import com.example.interfazandroid.MainDispatcherRule
import com.example.interfazandroid.UserSession
import com.example.interfazandroid.data.repository.AuthRepositoryContract
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun loginEmitsSessionWhenCredentialsAreValid() = runTest {
        val viewModel = AuthViewModel(FakeAuthRepository())

        viewModel.login("valentina@alke.cl", "123456")
        advanceUntilIdle()

        assertNotNull(viewModel.state.value.session)
        assertEquals("valentina@alke.cl", viewModel.state.value.session?.email)
    }

    @Test
    fun loginShowsValidationMessageWhenFieldsAreEmpty() = runTest {
        val viewModel = AuthViewModel(FakeAuthRepository())

        viewModel.login("", "")

        assertEquals("Ingresa correo y contrasena", viewModel.state.value.message)
    }

    @Test
    fun registerRejectsDifferentPasswords() = runTest {
        val viewModel = AuthViewModel(FakeAuthRepository())

        viewModel.register("Ana", "Perez", "ana@alke.cl", "123456", "654321")

        assertEquals("Las contrasenas no coinciden", viewModel.state.value.message)
    }

    @Test
    fun registerCallsRepositoryWhenFormIsValid() = runTest {
        val repository = FakeAuthRepository()
        val viewModel = AuthViewModel(repository)

        viewModel.register("Ana", "Perez", "ana@alke.cl", "123456", "123456")
        advanceUntilIdle()

        assertTrue(repository.registerCalled)
        assertEquals("ana@alke.cl", viewModel.state.value.session?.email)
    }

    private class FakeAuthRepository : AuthRepositoryContract {
        var registerCalled = false

        override suspend fun login(email: String, password: String): UserSession {
            return UserSession(1, "Valentina", "Alvarez", email, "token")
        }

        override suspend fun register(
            firstName: String,
            lastName: String,
            email: String,
            password: String
        ): UserSession {
            registerCalled = true
            return UserSession(2, firstName, lastName, email, "token")
        }
    }
}
