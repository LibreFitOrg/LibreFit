/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.editWorkout

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.librefit.MainDispatcherRule
import org.librefit.db.dao.WorkoutDao
import org.librefit.db.entity.Exercise
import org.librefit.db.entity.Set
import org.librefit.db.entity.Workout
import org.librefit.db.relations.ExerciseWithSets
import org.librefit.db.relations.WorkoutWithExercisesAndSets
import org.librefit.db.repository.UserPreferencesRepository
import org.librefit.db.repository.WorkoutRepository
import org.librefit.enums.WorkoutState
import org.librefit.models.Weight
import org.librefit.nav.Route
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Guards against the `snapshotFlow` initial-emission regression: composing a screen with
 * an unloaded ViewModel must not write default values back, and re-applying an unchanged
 * value (initial emission on first composition, or LazyColumn scroll-off/on re-entry)
 * must not re-trigger `syncToRepository()` persistence, while genuine changes propagate
 * exactly once.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EditWorkoutSyncGuardTest {

    private val mainDispatcherRule = MainDispatcherRule()

    private val workoutDao: WorkoutDao = mockk()
    private val userPreferencesRepository: UserPreferencesRepository = mockk()
    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var workoutRepository: WorkoutRepository
    private lateinit var viewModel: EditWorkoutScreenViewModel

    private val exerciseId = 42L
    private val setId = 7L

    private val loaded = WorkoutWithExercisesAndSets(
        workout = Workout(
            id = 1L,
            title = "Loaded title",
            notes = "Loaded notes",
            state = WorkoutState.COMPLETED,
        ),
        exercisesWithSets = listOf(
            ExerciseWithSets(
                exercise = Exercise(id = exerciseId, notes = "Exercise note", workoutId = 1L),
                sets = listOf(
                    Set(
                        id = setId,
                        reps = 8,
                        load = Weight.kilograms(80.0),
                        exerciseId = exerciseId,
                    ),
                ),
            ),
        ),
    )

    @BeforeTest
    fun setUpMainDispatcher() {
        mainDispatcherRule.setUp()
    }

    @AfterTest
    fun tearDownMainDispatcher() {
        mainDispatcherRule.tearDown()
    }

    private fun createViewModel() {
        every { workoutDao.getWorkoutsByState(any()) } returns MutableStateFlow(emptyList())
        every { workoutDao.getWorkoutsByStateAndOrderedByCompleted(any()) } returns
                MutableStateFlow(emptyList())
        every { workoutDao.getWorkoutsWithExercisesAndSetsByStateAndOrderedByCompleted(any()) } returns
                MutableStateFlow(emptyList())
        every { workoutDao.getWorkoutsWithExercisesAndSetsByState(any()) } returns
                MutableStateFlow(emptyList())
        coEvery { workoutDao.getWorkoutWithExercisesAndSets(1L) } returns loaded
        coEvery { workoutDao.getWorkoutFromRoutineIDAndState(any(), any()) } returns null

        every { userPreferencesRepository.showExercisesImages } returns MutableStateFlow(true)
        every { userPreferencesRepository.useScrollWheelForInput } returns MutableStateFlow(false)
        every { userPreferencesRepository.dismissScrollWheelInputAutomatically } returns
                MutableStateFlow(false)
        every { userPreferencesRepository.defaultBarWeight } returns MutableStateFlow(null)

        workoutRepository = WorkoutRepository(workoutDao)

        viewModel = EditWorkoutScreenViewModel(
            route = Route.EditWorkoutScreen(workoutId = 1L),
            workoutRepository = workoutRepository,
            ioDispatcher = testDispatcher,
            userPreferencesRepository = userPreferencesRepository,
        )
    }

    @Test
    fun `loaded values are present after async load`() = runTest {
        createViewModel()
        advanceUntilIdle()

        assertEquals("Loaded title", viewModel.workout.value.title)
        assertEquals("Loaded notes", viewModel.workout.value.notes)
        val exercise = viewModel.exercises.value.first { it.exercise.id == exerciseId }
        assertEquals("Exercise note", exercise.exercise.notes)
        assertEquals(8, exercise.sets.first { it.id == setId }.reps)
        assertEquals(Weight.kilograms(80.0), exercise.sets.first { it.id == setId }.load)
    }

    @Test
    fun `unchanged title notes exercise notes reps and load do not sync to repository`() = runTest {
        createViewModel()
        advanceUntilIdle()

        // Initial emissions / scroll re-entry re-apply the loaded values.
        viewModel.updateTitle("Loaded title")
        viewModel.updateNotes("Loaded notes")
        viewModel.updateExerciseNotes("Exercise note", exerciseId)
        viewModel.updateSetReps(8, setId)
        viewModel.updateSetLoad(Weight.kilograms(80.0), setId)
        advanceUntilIdle()

        assertEquals("Loaded title", viewModel.workout.value.title)
        assertEquals("Loaded notes", viewModel.workout.value.notes)
        // syncToRepository never ran for unchanged values: the pending-workout cache
        // (the repository's observable sync target) is still empty.
        assertEquals(null, workoutRepository.getPendingWorkout())
    }

    @Test
    fun `genuine title change propagates exactly once and syncs once`() = runTest {
        createViewModel()
        advanceUntilIdle()

        viewModel.updateTitle("New title")
        advanceUntilIdle()

        assertEquals("New title", viewModel.workout.value.title)
        assertEquals(
            "New title",
            workoutRepository.getPendingWorkout()?.workout?.title,
        )

        // Re-applying the same value (collector re-entry) must not overwrite the cache
        // with a default: value and cache stay consistent.
        viewModel.updateTitle("New title")
        advanceUntilIdle()
        assertEquals("New title", viewModel.workout.value.title)
        assertEquals(
            "New title",
            workoutRepository.getPendingWorkout()?.workout?.title,
        )
    }

    @Test
    fun `genuine reps load and exercise notes changes propagate`() = runTest {
        createViewModel()
        advanceUntilIdle()

        viewModel.updateSetReps(12, setId)
        viewModel.updateSetLoad(Weight.kilograms(100.0), setId)
        viewModel.updateExerciseNotes("Updated note", exerciseId)
        advanceUntilIdle()

        val exercise = viewModel.exercises.value.first { it.exercise.id == exerciseId }
        val set = exercise.sets.first { it.id == setId }
        assertEquals(12, set.reps)
        assertEquals(Weight.kilograms(100.0), set.load)
        assertEquals("Updated note", exercise.exercise.notes)
    }

    private fun setReps(): Int = viewModel.exercises.value
        .first { it.exercise.id == exerciseId }
        .sets.first { it.id == setId }
        .reps

    private suspend fun pendingSetReps(): Int = workoutRepository.getPendingWorkout()
        ?.exercisesWithSets?.first { it.exercise.id == exerciseId }
        ?.sets?.first { it.id == setId }
        ?.reps ?: -1

    @Test
    fun `blank reps persists zero and cannot resurrect on prefilled set`() = runTest {
        createViewModel()
        advanceUntilIdle()
        assertEquals(8, setReps())
        assertEquals(null, workoutRepository.getPendingWorkout())

        // Clearing the field writes 0 (collector maps blank -> 0); 0 != 8 syncs once.
        viewModel.updateSetReps(0, setId)
        advanceUntilIdle()
        assertEquals(0, setReps())
        assertEquals(0, pendingSetReps())

        // Re-applying blank (0) is a no-op that leaves the cache untouched.
        viewModel.updateSetReps(0, setId)
        advanceUntilIdle()
        assertEquals(0, setReps())
        assertEquals(0, pendingSetReps())

        // The next prefilled set copies the last set, so it now starts at 0 reps
        // instead of resurrecting the deleted value.
        viewModel.addSetToExercise(exerciseId)
        advanceUntilIdle()
        val newSet = viewModel.exercises.value
            .first { it.exercise.id == exerciseId }
            .sets.last()
        assertEquals(0, newSet.reps)
    }
}
