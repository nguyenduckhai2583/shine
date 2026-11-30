package com.example.shine.core.data.repository

import com.example.shine.core.data.security.PasswordHasher
import com.example.shine.core.data.testdoubles.FakeAuthApi
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.model.SignInStatus
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryImplTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var local: SessionLocalDataSource
    private lateinit var authApi: FakeAuthApi
    private lateinit var repository: AuthRepositoryImpl

    @Before
    fun setUp() {
        local = testSessionLocalDataSource()
        authApi = FakeAuthApi()
        repository = AuthRepositoryImpl(
            api = authApi,
            local = local,
            passwordHasher = PasswordHasher(),
            ioDispatcher = testDispatcher,
        )
    }

    @Test
    fun signIn_success_savesSession() = runTest {
        val status = repository.signIn("user@test.com", "password").getOrThrow() as SignInStatus.Authenticated
        val session = status.session

        assertEquals("mock-token", session.token)
        assertEquals("mock-token", local.session.first()?.token)
    }

    @Test
    fun signIn_twoFactorRequired_returnsTwoFactorStatus() = runTest {
        authApi.requireTwoFactor = true

        val status = repository.signIn("user@test.com", "password").getOrThrow()
        assertTrue(status is SignInStatus.TwoFactorRequired)
        assertEquals("temp-token", (status as SignInStatus.TwoFactorRequired).tmpToken)
    }

    @Test
    fun signOut_clearsSession() = runTest {
        repository.signIn("user@test.com", "password").getOrThrow()
        assertEquals("mock-token", local.session.first()?.token)

        repository.signOut()

        assertNull(local.session.first())
    }

    @Test
    fun signOut_completesEvenIfCallingJobIsCancelled() = runTest(testDispatcher) {
        repository.signIn("user@test.com", "password").getOrThrow()

        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            repository.signOut()
        }
        job.cancel()
        job.join()

        assertNull(local.session.first())
    }
}
