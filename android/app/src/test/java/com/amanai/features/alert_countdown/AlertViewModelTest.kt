package com.amanai.features.alert_countdown

import com.amanai.data.AlertStatus
import com.amanai.data.GlobalAlertState
import com.amanai.data.local.PreferenceManager
import com.amanai.network.AlertRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlertViewModelTest {

    private lateinit var repository: AlertRepository
    private lateinit var preferenceManager: PreferenceManager
    private lateinit var viewModel: AlertViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        preferenceManager = mockk(relaxed = true)
        every { preferenceManager.alertDelay } returns 24
        
        viewModel = AlertViewModel(
            preferenceManager = preferenceManager,
            alertRepository = repository
        )
        GlobalAlertState.reset()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `test countdown finishes and triggers alert`() = runTest {
        viewModel.startCountdown()
        
        // We start with 24
        assertEquals(24, viewModel.secondsRemaining.value)
        
        // Advance 25 seconds
        advanceTimeBy(25000) 
        
        assertEquals(0, viewModel.secondsRemaining.value)
        assertEquals(AlertStatus.SENT, GlobalAlertState.status.value)
        coVerify { repository.sendAlert(any()) }
    }

    @Test
    fun `test cancelCountdown stops the timer`() = runTest {
        viewModel.startCountdown()
        advanceTimeBy(5000)
        viewModel.cancelCountdown()
        
        val pausedSeconds = viewModel.secondsRemaining.value
        advanceTimeBy(10000)
        
        assertEquals(pausedSeconds, viewModel.secondsRemaining.value)
        assertEquals(AlertStatus.IDLE, GlobalAlertState.status.value)
    }
}
