/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.workout

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.librefit.MainDispatcherRule
import org.librefit.db.repository.DatasetRepository
import org.librefit.db.repository.UserPreferencesRepository
import org.librefit.db.repository.WorkoutRepository
import org.librefit.helpers.SoundPlayer
import org.librefit.nav.Route
import org.librefit.services.WorkoutServiceManager
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Regression test for the `ForegroundServiceDidNotStartInTimeException` crash on
 * exiting the Workout screen via Back.
 *
 * Back navigation calls `stopWorkoutService()` and then, on disposal,
 * `updateFocus(false)`. Once the service has been stopped, that dispose-time
 * focus update must not be forwarded to [WorkoutServiceManager] — it would
 * resurrect the just-stopped service. Forward navigation (no stop) must still
 * forward focus because the service keeps running in the background.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutScreenViewModelStopLatchTest {

    private val mainDispatcherRule = MainDispatcherRule()
    private val testDispatcher = UnconfinedTestDispatcher()

    private val workoutServiceManager: WorkoutServiceManager = mockk(relaxed = true)
    private val userPreferences: UserPreferencesRepository = mockk()
    private val workoutRepository: WorkoutRepository = mockk()
    private val datasetRepository: DatasetRepository = mockk()
    private val soundPlayer: SoundPlayer = mockk(relaxed = true)

    @BeforeTest
    fun setUp() {
        mainDispatcherRule.setUp()
        every { userPreferences.restTimerSoundOn } returns MutableStateFlow(true)
        every { userPreferences.workoutScreenOn } returns MutableStateFlow(false)
        every { userPreferences.isWorkoutHeaderSticky } returns MutableStateFlow(false)
        every { userPreferences.useScrollWheelForInput } returns MutableStateFlow(false)
        every { userPreferences.dismissScrollWheelInputAutomatically } returns
                MutableStateFlow(false)
        every { userPreferences.showExercisesImages } returns MutableStateFlow(true)
        every { userPreferences.defaultBarWeight } returns MutableStateFlow(null)
    }

    @AfterTest
    fun tearDown() {
        mainDispatcherRule.tearDown()
    }

    private fun createViewModel() = WorkoutScreenViewModel(
        route = Route.WorkoutScreen(workoutId = 0L),
        userPreferences = userPreferences,
        workoutServiceManager = workoutServiceManager,
        workoutRepository = workoutRepository,
        datasetRepository = datasetRepository,
        soundPlayer = soundPlayer,
        ioDispatcher = testDispatcher,
        mainDispatcher = testDispatcher,
    )

    @Test
    fun `updateFocus after stopWorkoutService is not forwarded to the service`() {
        val viewModel = createViewModel()

        // init starts the stopwatch exactly once.
        verify(exactly = 1) { workoutServiceManager.startStopwatch() }

        // Back path: stop first, then the dispose callback reports loss of focus.
        viewModel.stopWorkoutService()
        viewModel.updateFocus(isFocused = false)

        verify(exactly = 1) { workoutServiceManager.stopService() }
        verify(exactly = 0) { workoutServiceManager.updateFocus(any()) }
    }

    @Test
    fun `updateFocus before any stop is forwarded to the running service`() {
        val viewModel = createViewModel()

        // Forward navigation / app backgrounding: service keeps running.
        viewModel.updateFocus(isFocused = false)
        viewModel.updateFocus(isFocused = true)

        verify(exactly = 1) { workoutServiceManager.updateFocus(false) }
        verify(exactly = 1) { workoutServiceManager.updateFocus(true) }
        verify(exactly = 0) { workoutServiceManager.stopService() }
    }
}
