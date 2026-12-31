/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.beforeSaving

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import org.librefit.R
import org.librefit.enums.InfoMode
import org.librefit.enums.SetMode
import org.librefit.enums.exercise.Category
import org.librefit.enums.exercise.Equipment
import org.librefit.enums.userPreferences.RoutineUpdateMode
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.models.Weight
import org.librefit.nav.Route
import org.librefit.ui.components.HeadlineText
import org.librefit.ui.components.LibreFitButton
import org.librefit.ui.components.LibreFitLazyColumn
import org.librefit.ui.components.LibreFitScaffold
import org.librefit.ui.components.dialogs.ConfirmDialog
import org.librefit.ui.components.modalBottomSheets.InputModalBottomSheet
import org.librefit.ui.models.InputModalBottomSheetState
import org.librefit.ui.models.UiExercise
import org.librefit.ui.models.UiExerciseDC
import org.librefit.ui.models.UiExerciseWithSets
import org.librefit.ui.models.UiSet
import org.librefit.ui.models.UiWorkout
import org.librefit.ui.models.autoUnitSuffix
import org.librefit.ui.models.doubleValue
import org.librefit.ui.models.doubleValueAsString
import org.librefit.ui.models.toWeight
import org.librefit.ui.theme.LibreFitTheme
import org.librefit.util.Formatter
import org.librefit.util.textFieldTransformations.TimeInputTransformation
import org.librefit.util.textFieldTransformations.TimeOutputTransformation
import kotlin.time.Duration.Companion.seconds

@Composable
fun SharedTransitionScope.BeforeSavingScreen(
    onNavigateBack: () -> Unit,
    onNavigateToInfoWorkout: (Long) -> Unit,
    onNavigateToSuccessScreen: () -> Unit,
    route: Route.BeforeSavingScreen,
    viewModel: BeforeSavingScreenViewModel = koinViewModel { parametersOf(route) },
    animatedVisibilityScope: AnimatedVisibilityScope,
) {

    val volume by viewModel.volume.collectAsStateWithLifecycle()

    val workout by viewModel.workout.collectAsStateWithLifecycle()

    val exercises by viewModel.exercises.collectAsStateWithLifecycle()

    val routine by viewModel.routine.collectAsStateWithLifecycle()

    val useScrollWheelForInput by viewModel.useScrollWheelForInput.collectAsStateWithLifecycle()

    val dismissScrollWheelInputAutomatically by viewModel.dismissScrollWheelInputAutomatically.collectAsStateWithLifecycle()

    val routineUpdateMode by viewModel.routineUpdateMode.collectAsStateWithLifecycle()


    val showUnlikeRoutineDialog = remember { mutableStateOf(false) }

    if (showUnlikeRoutineDialog.value) {
        ConfirmDialog(
            title = stringResource(R.string.unlink_routine_question),
            text = stringResource(R.string.unlink_routine_text),
            onConfirm = {
                viewModel.detachWorkoutFromRoutine()
                showUnlikeRoutineDialog.value = false
            },
            onDismiss = { showUnlikeRoutineDialog.value = false }
        )
    }


    val datePickerState = rememberDatePickerState()
    val showDatePickerDialog = remember { mutableStateOf(false) }

    if (showDatePickerDialog.value) {
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog.value = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateCompletedDate(datePickerState.selectedDateMillis)
                        showDatePickerDialog.value = false
                    }
                ) {
                    Text(stringResource(R.string.ok_dialog))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog.value = false }) {
                    Text(stringResource(R.string.cancel_dialog))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    var inputModalBottomSheetState by remember { mutableStateOf<InputModalBottomSheetState?>(null) }

    inputModalBottomSheetState?.let {
        InputModalBottomSheet(
            state = it,
            onValueChange = { newState ->
                if (newState is InputModalBottomSheetState.HoursMinutesSeconds) {
                    inputModalBottomSheetState = newState
                    viewModel.setTimeElapsed(newState.totalSeconds)
                }
            },
            onDismiss = {
                inputModalBottomSheetState = null
            },
            dismissAutomatically = dismissScrollWheelInputAutomatically
        )
    }


    val showUpdateRoutineDialog = remember { mutableStateOf(false) }

    if (showUpdateRoutineDialog.value) {
        ConfirmDialog(
            title = stringResource(R.string.update_routine_question),
            text = stringResource(R.string.update_routine_text),
            dismissText = stringResource(R.string.dont_update),
            onConfirm = {
                viewModel.saveExercisesWithWorkout(updateRoutine = true)
                showUpdateRoutineDialog.value = false
                onNavigateToSuccessScreen()
            },
            onDismiss = {
                viewModel.saveExercisesWithWorkout(updateRoutine = false)
                showUpdateRoutineDialog.value = false
                onNavigateToSuccessScreen()
            }
        )
    }


    BeforeSavingScreenContent(
        onNavigateBack = onNavigateBack,
        onNavigateToInfoWorkout = onNavigateToInfoWorkout,
        onNavigateToSuccessScreen = onNavigateToSuccessScreen,
        showUnlikeRoutineDialog = { showUnlikeRoutineDialog.value = true },
        showDatePickerDialog = { showDatePickerDialog.value = true },
        exercises = exercises,
        workout = workout,
        routine = routine,
        volumeExercises = volume,
        animatedVisibilityScope = animatedVisibilityScope,
        useScrollWheelForInput = useScrollWheelForInput,
        askToUpdateRoutine = routineUpdateMode == RoutineUpdateMode.ASK && routine.title != "",
        isTitleTooLong = viewModel.isTitleTooLong(),
        isTitleEmpty = viewModel.isTitleEmpty(),
        updateWorkoutTitle = viewModel::updateWorkoutTitle,
        updateWorkoutNotes = viewModel::updateWorkoutNotes,
        saveExercisesWithWorkout = {
            viewModel.saveExercisesWithWorkout(
                updateRoutine = routineUpdateMode == RoutineUpdateMode.ALWAYS
            )
        },
        setTimeElapsed = viewModel::setTimeElapsed,
        onInputModalBottomSheetRequest = {
            inputModalBottomSheetState = it
        },
        showUpdateRoutineDialog = { showUpdateRoutineDialog.value = true }
    )
}

@Composable
fun SharedTransitionScope.BeforeSavingScreenContent(
    onNavigateBack: () -> Unit,
    onNavigateToInfoWorkout: (Long) -> Unit,
    onNavigateToSuccessScreen: () -> Unit,
    showUnlikeRoutineDialog: () -> Unit,
    showDatePickerDialog: () -> Unit,
    exercises: List<UiExerciseWithSets>,
    workout: UiWorkout,
    routine: UiWorkout,
    volumeExercises: Weight,
    isTitleTooLong: Boolean,
    isTitleEmpty: Boolean,
    animatedVisibilityScope: AnimatedVisibilityScope,
    useScrollWheelForInput: Boolean,
    askToUpdateRoutine: Boolean,
    updateWorkoutTitle: (String) -> Unit,
    updateWorkoutNotes: (String) -> Unit,
    saveExercisesWithWorkout: () -> Unit,
    setTimeElapsed: (Int) -> Unit,
    onInputModalBottomSheetRequest: (InputModalBottomSheetState) -> Unit,
    showUpdateRoutineDialog: () -> Unit,
) {
    val timeTextFieldState = rememberTextFieldState(
        initialText = Formatter.formatTime(workout.timeElapsed).filter { it != ':' }
    )
    val inputTransformation = remember { TimeInputTransformation(true) }
    val outputTransformation = remember { TimeOutputTransformation(true) }

    // Sync elapsed time with time text field
    LaunchedEffect(workout.timeElapsed) {
        val formatted =
            Formatter.formatTime(workout.timeElapsed).filter { it != ':' }
        if (timeTextFieldState.text.toString() != formatted) {
            // Update ONLY when state differs and user apply previous set but when he edited with the keyboard
            timeTextFieldState.setTextAndPlaceCursorAtEnd(formatted)
        }
    }

    // Sync time text field with elapsed time
    LaunchedEffect(timeTextFieldState) {
        snapshotFlow { timeTextFieldState.text.toString() }.collectLatest { rawText ->
            val padded = rawText.padStart(6, '0')
            val seconds = padded.takeLast(2)
            val minutes = padded.dropLast(2).takeLast(2)
            val hours = padded.dropLast(4).takeLast(2)
            val newValue = Formatter.parseTimeInputToSeconds(
                input = "$hours:$minutes:$seconds"
            )
            if (newValue != workout.timeElapsed) {
                setTimeElapsed(newValue)
            }
        }
    }

    val titleTextFieldState = rememberTextFieldState(initialText = workout.title)
    // External writes (async load) must reach the buffer; compare against the current
    // text so self-writes from typing never move the cursor mid-edit.
    LaunchedEffect(workout.title) {
        if (titleTextFieldState.text.toString() != workout.title) {
            titleTextFieldState.setTextAndPlaceCursorAtEnd(workout.title)
        }
    }
    val currentWorkoutTitle by rememberUpdatedState(workout.title)
    LaunchedEffect(titleTextFieldState) {
        snapshotFlow { titleTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collectLatest { text ->
                if (text != currentWorkoutTitle) {
                    updateWorkoutTitle(text)
                }
            }
    }

    val notesTextFieldState = rememberTextFieldState(initialText = workout.notes)
    LaunchedEffect(workout.notes) {
        if (notesTextFieldState.text.toString() != workout.notes) {
            notesTextFieldState.setTextAndPlaceCursorAtEnd(workout.notes)
        }
    }
    val currentWorkoutNotes by rememberUpdatedState(workout.notes)
    LaunchedEffect(notesTextFieldState) {
        snapshotFlow { notesTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collectLatest { text ->
                if (text != currentWorkoutNotes) {
                    updateWorkoutNotes(text)
                }
            }
    }

    val completedDateText = Formatter.getShortDateFromLocalDate(workout.completed)
    val completedDateTextFieldState = rememberTextFieldState(initialText = completedDateText)
    LaunchedEffect(completedDateText) {
        if (completedDateTextFieldState.text.toString() != completedDateText) {
            completedDateTextFieldState.setTextAndPlaceCursorAtEnd(completedDateText)
        }
    }

    val volumeText = volumeExercises.doubleValueAsString()
    val volumeTextFieldState = rememberTextFieldState(initialText = volumeText)
    LaunchedEffect(volumeText) {
        if (volumeTextFieldState.text.toString() != volumeText) {
            volumeTextFieldState.setTextAndPlaceCursorAtEnd(volumeText)
        }
    }

    val exercisesCountText = "${exercises.size}"
    val exercisesCountTextFieldState = rememberTextFieldState(initialText = exercisesCountText)
    LaunchedEffect(exercisesCountText) {
        if (exercisesCountTextFieldState.text.toString() != exercisesCountText) {
            exercisesCountTextFieldState.setTextAndPlaceCursorAtEnd(exercisesCountText)
        }
    }

    val totalSetsText = "${exercises.sumOf { it.sets.size }}"
    val totalSetsTextFieldState = rememberTextFieldState(initialText = totalSetsText)
    LaunchedEffect(totalSetsText) {
        if (totalSetsTextFieldState.text.toString() != totalSetsText) {
            totalSetsTextFieldState.setTextAndPlaceCursorAtEnd(totalSetsText)
        }
    }

    val completedSetsText =
        "${exercises.sumOf { exercise -> exercise.sets.filter { it.completed }.size }}"
    val completedSetsTextFieldState = rememberTextFieldState(initialText = completedSetsText)
    LaunchedEffect(completedSetsText) {
        if (completedSetsTextFieldState.text.toString() != completedSetsText) {
            completedSetsTextFieldState.setTextAndPlaceCursorAtEnd(completedSetsText)
        }
    }

    LibreFitScaffold(
        title = AnnotatedString(stringResource(R.string.overview)),
        navigateBack = onNavigateBack,
        actions = persistentListOf({
            if (askToUpdateRoutine) {
                showUpdateRoutineDialog()
            } else {
                saveExercisesWithWorkout()
                onNavigateToSuccessScreen()
            }
        }),
        actionsDescription = persistentListOf(stringResource(R.string.save)),
        actionsEnabled = persistentListOf(!isTitleEmpty && !isTitleTooLong)
    ) { innerPadding ->
        LibreFitLazyColumn(innerPadding = innerPadding) {
            item {
                OutlinedTextField(
                    shape = MaterialTheme.shapes.large,
                    state = titleTextFieldState,
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    trailingIcon = {
                        if (isTitleEmpty || isTitleTooLong) {
                            Icon(
                                painter = painterResource(R.drawable.ic_warning),
                                contentDescription = stringResource(R.string.warning)
                            )
                        }
                    },
                    isError = isTitleEmpty || isTitleTooLong,
                    label = { Text(text = stringResource(id = R.string.title)) },
                    supportingText = {
                        when {
                            isTitleTooLong -> {
                                Text(stringResource(R.string.title_length_exceeded_30))
                            }

                            isTitleEmpty -> {
                                Text(stringResource(R.string.title_cannot_be_empty))
                            }
                        }
                    }
                )
            }
            item {
                OutlinedTextField(
                    shape = MaterialTheme.shapes.large,
                    state = notesTextFieldState,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(id = R.string.notes)) },
                )
            }
            item {
                HeadlineText(stringResource(R.string.statistics), InfoMode.BEFORE_SAVING_STATS)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        modifier = Modifier.weight(0.5f),
                    ) {
                        OutlinedTextField(
                            readOnly = useScrollWheelForInput,
                            shape = MaterialTheme.shapes.large,
                            state = timeTextFieldState,
                            label = { Text(stringResource(R.string.elapsed_time)) },
                            lineLimits = TextFieldLineLimits.SingleLine,
                            inputTransformation = inputTransformation,
                            outputTransformation = outputTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        if (useScrollWheelForInput) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(top = 7.dp) // Thin offset to match inner shape
                                    .clip(MaterialTheme.shapes.largeIncreased)
                                    .clickable {
                                        onInputModalBottomSheetRequest(
                                            workout.timeElapsed.seconds.toComponents { hours, minutes, seconds, _ ->
                                                InputModalBottomSheetState.HoursMinutesSeconds(
                                                    hours = hours.toInt(),
                                                    minutes = minutes,
                                                    seconds = seconds
                                                )
                                            }
                                        )
                                    }
                            ) { }
                        }
                    }
                    OutlinedTextField(
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(0.5f),
                        state = completedDateTextFieldState,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        label = { Text(stringResource(R.string.label_when)) },
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = showDatePickerDialog) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_date_range),
                                    contentDescription = stringResource(R.string.select_date)
                                )
                            }
                        }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    OutlinedTextField(
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(0.5f),
                        state = volumeTextFieldState,
                        label = { Text(stringResource(R.string.volume)) },
                        suffix = { Text(autoUnitSuffix()) },
                        readOnly = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                    )
                    OutlinedTextField(
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(0.5f),
                        state = exercisesCountTextFieldState,
                        label = { Text(stringResource(R.string.exercises)) },
                        readOnly = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    OutlinedTextField(
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(0.5f),
                        state = totalSetsTextFieldState,
                        label = { Text(stringResource(R.string.total_sets)) },
                        readOnly = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                    )
                    OutlinedTextField(
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(0.5f),
                        state = completedSetsTextFieldState,
                        label = { Text(stringResource(R.string.completed_sets)) },
                        readOnly = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                    )
                }
            }

            if (routine.title != "") {
                item {
                    HeadlineText(stringResource(R.string.linked_routine))
                }
                item {
                    ElevatedCard(
                        shape = MaterialTheme.shapes.extraLargeIncreased,
                        onClick = { onNavigateToInfoWorkout(routine.id) },
                        modifier = Modifier
                            .sharedBounds(
                                sharedContentState = rememberSharedContentState(routine.id),
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = routine.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.sharedElement(
                                            sharedContentState = rememberSharedContentState(
                                                routine.id.toString() + routine.title
                                            ),
                                            animatedVisibilityScope = animatedVisibilityScope
                                        )
                                    )
                                    Text(
                                        text = stringResource(R.string.creation_date) + ": " +
                                                Formatter.getLongDateFromLocalDate(routine.created),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = showUnlikeRoutineDialog
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_unlink),
                                        contentDescription = stringResource(R.string.delete)
                                    )
                                }
                            }

                            LibreFitButton(
                                elevated = false,
                                text = stringResource(R.string.open_this_routine),
                                icon = painterResource(R.drawable.ic_open_new)
                            ) { onNavigateToInfoWorkout(routine.id) }
                        }
                    }
                }
            }


            item {
                HeadlineText(stringResource(R.string.exercises))
            }

            item {
                ElevatedCard(shape = MaterialTheme.shapes.extraLargeIncreased) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = stringResource(R.string.completed_sets),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        exercises.forEachIndexed { index, exercise ->
                            if (index != 0) {
                                HorizontalDivider()
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = exercise.exerciseDC.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text("${exercise.sets.count { s -> s.completed }} / ${exercise.sets.count()}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(device = "id:medium_phone")
@Composable
private fun BeforeSavingScreenPreview() {
    val e = listOf(
        UiExerciseWithSets(),
        UiExerciseWithSets(),
        UiExerciseWithSets(),
        UiExerciseWithSets(),
        UiExerciseWithSets(
            exercise = UiExercise(setMode = SetMode.DURATION, restTime = 0, notes="Easy pace just to warm up"),
            exerciseDC = UiExerciseDC(
                name = "Running, Treadmill",
                images = persistentListOf("Running_Treadmill/0.webp"),
                equipment = Equipment.OTHER,
                category = Category.CARDIO
            ),
            sets = persistentListOf(
                UiSet(elapsedTime = 605, completed = true))
        ),
        UiExerciseWithSets(
            exercise = UiExercise(
                setMode = SetMode.LOAD,
                restTime = 120,
            ),
            exerciseDC = UiExerciseDC(
                name = "Barbell Bench Press - Medium Grip",
                images = persistentListOf("Barbell_Bench_Press_-_Medium_Grip/0.webp"),
                equipment = Equipment.MACHINE,
                category = Category.STRENGTH
            ),
            sets = persistentListOf(
                UiSet(load = Weight.kilograms(80.0), reps = 8, completed = true),
                UiSet(load = Weight.kilograms(80.0), reps = 9, completed = true),
                UiSet(load = Weight.kilograms(80.0), reps = 9, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 8, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 9, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 9, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 8, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 9, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 9, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 8, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 9, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 9, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 8, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 9, completed = true),
                UiSet(load = Weight.kilograms(50.0), reps = 9, completed = true),
            )
        ),
        UiExerciseWithSets(
            exercise = UiExercise(
                setMode = SetMode.BODYWEIGHT,
                restTime = 120,
            ),
            exerciseDC = UiExerciseDC(
                name = "Pushups",
                images = persistentListOf("Pushups/0.webp"),
                equipment = Equipment.BODY_ONLY,
                category = Category.STRENGTH
            ),
            sets = persistentListOf(
                UiSet(reps = 9, completed = true),
                UiSet(reps = 8, completed = true),
                UiSet(reps = 9, completed = true),
            )
        ),
        UiExerciseWithSets(
            exercise = UiExercise(
                setMode = SetMode.DURATION,
                restTime = 120,
            ),
            exerciseDC = UiExerciseDC(
                name = "Chest And Front Of Shoulder Stretch",
                images = persistentListOf("Chest_And_Front_Of_Shoulder_Stretch/0.webp"),
                equipment = Equipment.BODY_ONLY,
                category = Category.STRETCHING
            ),
            sets = persistentListOf(
                UiSet(elapsedTime = 127, completed = true),
            )
        )
    )

    val volume = e.sumOf { eWs -> eWs.sets.sumOf { it.load.doubleValue() * it.reps } }.toWeight()

    LibreFitTheme(dynamicColor = false, themeMode = ThemeMode.DARK) {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                BeforeSavingScreenContent(
                    onNavigateBack = {},
                    onNavigateToInfoWorkout = {},
                    onNavigateToSuccessScreen = {},
                    showUnlikeRoutineDialog = {},
                    showDatePickerDialog = {},
                    exercises = e,
                    workout = UiWorkout(
                        title = "\uD83C\uDFCB Upper body",
                        notes = "Feeling well today",
                        timeElapsed = 3689
                    ),
                    routine = UiWorkout(title = "\uD83C\uDFCB Upper body"),
                    volumeExercises = volume,
                    isTitleTooLong = false,
                    isTitleEmpty = false,
                    useScrollWheelForInput = true,
                    askToUpdateRoutine = false,
                    updateWorkoutTitle = {},
                    updateWorkoutNotes = {},
                    saveExercisesWithWorkout = {},
                    setTimeElapsed = {},
                    animatedVisibilityScope = this,
                    onInputModalBottomSheetRequest = {},
                    showUpdateRoutineDialog = {}
                )
            }
        }
    }
}
