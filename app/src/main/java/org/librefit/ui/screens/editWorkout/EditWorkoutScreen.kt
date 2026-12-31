/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.editWorkout

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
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
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.models.Weight
import org.librefit.nav.Route
import org.librefit.ui.components.ExerciseCard
import org.librefit.ui.components.LibreFitLazyColumn
import org.librefit.ui.components.LibreFitScaffold
import org.librefit.ui.components.animations.DumbbellLottie
import org.librefit.ui.components.dialogs.ConfirmDialog
import org.librefit.ui.components.modalBottomSheets.InfoModalBottomSheet
import org.librefit.ui.models.UiExercise
import org.librefit.ui.models.UiExerciseDC
import org.librefit.ui.models.UiExerciseWithSets
import org.librefit.ui.models.UiSet
import org.librefit.ui.models.UiWorkout
import org.librefit.ui.screens.shared.SharedViewModel
import org.librefit.ui.theme.LibreFitTheme
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun SharedTransitionScope.EditWorkoutScreen(
    sharedViewModel: SharedViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToInfoExercise: (Long, String) -> Unit,
    onNavigateToAddExercises: () -> Unit,
    onNavigateToBeforeSavingScreen: (Long) -> Unit,
    onNavigateToSuccessScreen: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
    route: Route.EditWorkoutScreen,
    viewModel: EditWorkoutScreenViewModel = koinViewModel { parametersOf(route) }
) {

    val workout by viewModel.workout.collectAsStateWithLifecycle()

    val exercises by viewModel.exercises.collectAsStateWithLifecycle()

    val useScrollWheelForInput by viewModel.useScrollWheelForInput.collectAsStateWithLifecycle()

    val showExercisesImages by viewModel.showExercisesImages.collectAsStateWithLifecycle()

    val dismissInputAutomatically by viewModel.dismissScrollWheelInputAutomatically.collectAsStateWithLifecycle()

    val defaultBarWeight by viewModel.defaultBarWeight.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        sharedViewModel.getSelectedExercisesList().forEach(viewModel::addExerciseWithSets)
    }

    val idExerciseToDelete = rememberSaveable { mutableStateOf<Long?>(null) }

    idExerciseToDelete.value?.let {
        ConfirmDialog(
            title = stringResource(R.string.delete_exercise_question),
            text = stringResource(if (viewModel.getTypeOfEdit() == true) R.string.warning_delete_exercise_from_routine else R.string.confirm_delete),
            confirmText = stringResource(R.string.delete),
            onConfirm = {
                viewModel.deleteExercise(it)
                idExerciseToDelete.value = null
            },
            onDismiss = {
                idExerciseToDelete.value = null
            }
        )
    }

    EditWorkoutScreenContent(
        onNavigateBack = onNavigateBack,
        onNavigateToInfoExercise = onNavigateToInfoExercise,
        onNavigateToAddExercises = onNavigateToAddExercises,
        onNavigateToBeforeSavingScreen = onNavigateToBeforeSavingScreen,
        onNavigateToSuccessScreen = onNavigateToSuccessScreen,
        animatedVisibilityScope = animatedVisibilityScope,
        typeOfEdit = viewModel.getTypeOfEdit(),
        exercisesWithSets = exercises,
        workout = workout,
        isTitleTooLong = viewModel.isTitleTooLong(),
        isTitleEmpty = viewModel.isTitleEmpty(),
        dismissInputAutomatically = dismissInputAutomatically,
        useScrollWheelForInput = useScrollWheelForInput,
        showExercisesImages = showExercisesImages,
        defaultBarWeight = defaultBarWeight,
        updateTitle = viewModel::updateTitle,
        updateNotes = viewModel::updateNotes,
        updateSetTime = viewModel::updateSetTime,
        updateSetReps = viewModel::updateSetReps,
        updateSetLoad = viewModel::updateSetLoad,
        updateSetCompleted = viewModel::updateSetCompleted,
        deleteSet = viewModel::deleteSet,
        addSetToExercise = viewModel::addSetToExercise,
        deleteExercise = { id ->
            idExerciseToDelete.value = id
        },
        updateExerciseNotes = viewModel::updateExerciseNotes,
        updateExerciseRestTime = viewModel::updateExerciseRestTime,
        updateExerciseSetMode = viewModel::updateExerciseSetMode,
        moveExercise = viewModel::moveExercise,
        saveWorkoutWithExercisesInDB = viewModel::saveWorkoutWithExercisesInDB,
        saveDefaultBarWeight = viewModel::saveDefaultBarWeight
    )

}

@Composable
private fun SharedTransitionScope.EditWorkoutScreenContent(
    onNavigateBack: () -> Unit,
    onNavigateToInfoExercise: (Long, String) -> Unit,
    onNavigateToAddExercises: () -> Unit,
    onNavigateToBeforeSavingScreen: (Long) -> Unit,
    onNavigateToSuccessScreen: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
    typeOfEdit: Boolean?,
    exercisesWithSets: List<UiExerciseWithSets>,
    workout: UiWorkout,
    isTitleTooLong: Boolean,
    isTitleEmpty: Boolean,
    dismissInputAutomatically: Boolean,
    useScrollWheelForInput: Boolean,
    showExercisesImages: Boolean?,
    defaultBarWeight: Double?,
    updateTitle: (String) -> Unit,
    updateNotes: (String) -> Unit,
    deleteSet: (Long) -> Unit,
    updateSetTime: (Int, Long) -> Unit,
    updateSetReps: (Int, Long) -> Unit,
    updateSetLoad: (Weight, Long) -> Unit,
    updateSetCompleted: (Boolean, Long) -> Unit,
    addSetToExercise: (Long) -> Unit,
    deleteExercise: (Long) -> Unit,
    updateExerciseNotes: (String, Long) -> Unit,
    updateExerciseRestTime: (Int, Long) -> Unit,
    updateExerciseSetMode: (SetMode, Long) -> Unit,
    moveExercise: (Int, Int) -> Unit,
    saveWorkoutWithExercisesInDB: () -> Unit,
    saveDefaultBarWeight: (Double) -> Unit,
) {

    var showConfirmDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = !showConfirmDialog && exercisesWithSets.isNotEmpty()) {
        showConfirmDialog = true
    }

    if (showConfirmDialog) {
        ConfirmDialog(
            title = stringResource(
                if (typeOfEdit == null) R.string.quit_routine_creation_question
                else R.string.discard_changes_question
            ),
            text = stringResource(
                if (typeOfEdit == null) R.string.exit_create_routine else R.string.discard_changes_text
            ),
            confirmText = stringResource(
                if (typeOfEdit == null) R.string.quit_dialog else R.string.discard_dialog
            ),
            onConfirm = {
                onNavigateBack()
                showConfirmDialog = false
            },
            onDismiss = { showConfirmDialog = false }
        )
    }


    var infoMode by remember { mutableStateOf(InfoMode.DISMISS) }
    val onInfoModeChange = remember {
        { newValue: InfoMode ->
            infoMode = newValue
        }
    }

    InfoModalBottomSheet(infoMode) { infoMode = InfoMode.DISMISS }

    val lazyListState = rememberLazyListState()
    val hapticFeedback = LocalHapticFeedback.current
    // We track the exercise id so a release event from one card can't clear the collapse state while another card is still being pressed or dragged.

    var isReorderingEnabled by rememberSaveable { mutableStateOf(false) }

    // True while any card's collapse/expand size transition is actually running
    // (reported by ExerciseCard via MutableTransitionState.isIdle, no timers). During
    // this window the items move only because their height changes, so their placement
    // animation must be disabled to avoid it fighting the height animation and making
    // off-screen items replay stale placement animations when they enter the viewport.
    // Outside this window (e.g. while actually dragging) the placement animation stays
    // on so items smoothly slide aside during reorder swaps.
    var transitioningCardIds by remember { mutableStateOf(setOf<Long>()) }
    val isSizeTransitioning = transitioningCardIds.isNotEmpty()

    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        // Get IDs from the dragged keys
        val fromId = from.key as? Long ?: return@rememberReorderableLazyListState
        val toId = to.key as? Long ?: return@rememberReorderableLazyListState

        // Find their actual positions in your domain list
        val fromIndex = exercisesWithSets.indexOfFirst { it.exercise.id == fromId }
        val toIndex = exercisesWithSets.indexOfFirst { it.exercise.id == toId }

        if (fromIndex != -1 && toIndex != -1) {
            moveExercise(fromIndex, toIndex)
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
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
                    updateTitle(text)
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
                    updateNotes(text)
                }
            }
    }

    LibreFitScaffold(
        title = AnnotatedString(
            when (typeOfEdit) {
                null -> stringResource(R.string.create_routine)
                true -> stringResource(R.string.edit_routine)
                false -> stringResource(R.string.edit_workout)
            }
        ),
        navigateBack = {
            if (exercisesWithSets.isEmpty()) {
                onNavigateBack()
            } else {
                showConfirmDialog = true
            }
        },
        actions = persistentListOf({
            if (typeOfEdit == false) {
                onNavigateToBeforeSavingScreen(workout.id)
            } else {
                saveWorkoutWithExercisesInDB()
                onNavigateToSuccessScreen()
            }
        }),
        actionsDescription = persistentListOf(
            if (typeOfEdit == false) stringResource(R.string.done)
            else stringResource(R.string.save)
        ),
        actionsEnabled = persistentListOf(!isTitleEmpty && !isTitleTooLong && (typeOfEdit != false || exercisesWithSets.isNotEmpty())),
        fabIcon = painterResource(R.drawable.ic_add),
        fabAction = onNavigateToAddExercises,
        fabDescription = stringResource(R.string.add_exercise),
        fabText = stringResource(R.string.add_exercise),
    ) { innerPadding ->
        LibreFitLazyColumn(innerPadding = innerPadding, lazyListState = lazyListState) {
            item {
                OutlinedTextField(
                    shape = MaterialTheme.shapes.large,
                    state = titleTextFieldState,
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    trailingIcon = {
                        if (isTitleTooLong || isTitleEmpty) {
                            Icon(
                                painter = painterResource(R.drawable.ic_warning),
                                contentDescription = stringResource(R.string.warning)
                            )
                        }
                    },
                    isError = isTitleTooLong || isTitleEmpty,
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
                HorizontalDivider()
            }
            if (exercisesWithSets.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DumbbellLottie()
                        Text(
                            text = stringResource(id = R.string.start_adding_exercises),
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = exercisesWithSets,
                    key = { _, e -> e.exercise.id }
                ) { _, exerciseWithSets ->
                    ReorderableItem(
                        reorderableLazyListState,
                        key = exerciseWithSets.exercise.id,
                        // Disable the placement animation only while the cards' height is
                        // transitioning (collapse/expand); keep it while dragging so items
                        // smoothly slide aside when swaps happen.
                        animateItemModifier = if (isSizeTransitioning)
                            Modifier.animateItem(placementSpec = null) else Modifier.animateItem()
                    ) { isDragging ->

                        val interactionSource = remember { MutableInteractionSource() }
                        // Safety net: if this card leaves composition mid-transition (deleted,
                        // scrolled out of the viewport, screen popped), its ExerciseCard
                        // LaunchedEffect is cancelled before it can report the transition end,
                        // which would leave the ID in transitioningCardIds forever and keep
                        // placement animation disabled for every item. Removing the ID on
                        // disposal is idempotent (minus of an absent element is a no-op).
                        DisposableEffect(exerciseWithSets.exercise.id) {
                            onDispose {
                                transitioningCardIds -= exerciseWithSets.exercise.id
                            }
                        }
                        ExerciseCard(
                            animatedVisibilityScope = animatedVisibilityScope,
                            exerciseWithSets = exerciseWithSets,
                            workout = typeOfEdit == false,
                            addSet = addSetToExercise,
                            isDragging = isDragging,
                            useScrollWheelForInput = useScrollWheelForInput,
                            showExercisesImages = showExercisesImages,
                            dismissScrollWheelInputAutomatically = dismissInputAutomatically,
                            onDetail = onNavigateToInfoExercise,
                            onDelete = deleteExercise,
                            isCollapsed = isReorderingEnabled,
                            dragHandleModifier = Modifier.draggableHandle(
                                interactionSource = interactionSource,
                                onDragStarted = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                                },
                                onDragStopped = {
                                    isReorderingEnabled = false
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                }
                            ),
                            defaultBarWeight = defaultBarWeight,
                            onReorderRequest = { isReorderingEnabled = true },
                            deleteSet = deleteSet,
                            updateExerciseNotes = updateExerciseNotes,
                            updateExerciseRestTime = updateExerciseRestTime,
                            updateExerciseSetMode = updateExerciseSetMode,
                            showInfo = onInfoModeChange,
                            updateSetTime = updateSetTime,
                            updateSetReps = updateSetReps,
                            updateSetLoad = updateSetLoad,
                            updateSetCompleted = updateSetCompleted,
                            saveDefaultBarWeight = saveDefaultBarWeight,
                            onSizeTransitionChange = { isTransitioning ->
                                transitioningCardIds = if (isTransitioning) {
                                    transitioningCardIds + exerciseWithSets.exercise.id
                                } else {
                                    transitioningCardIds - exerciseWithSets.exercise.id
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview(device = "id:medium_phone")
@Composable
private fun EditWorkoutScreenPreview() {
    /**
     * Returns `null` when a new routine is created, `true` when a routine is edited and `false` when
     * a past workout is edited
     */
    val typeOfEdit = null

    LibreFitTheme(dynamicColor = false, themeMode = ThemeMode.DARK) {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                EditWorkoutScreenContent(
                    onNavigateBack = {},
                    onNavigateToInfoExercise = { _, _ -> },
                    onNavigateToAddExercises = {},
                    onNavigateToBeforeSavingScreen = {},
                    onNavigateToSuccessScreen = {},
                    animatedVisibilityScope = this,
                    typeOfEdit = typeOfEdit,
                    exercisesWithSets = persistentListOf(
                        UiExerciseWithSets(
                            exercise = UiExercise(setMode = SetMode.DURATION, restTime = 0),
                            exerciseDC = UiExerciseDC(
                                name = "Running, Treadmill",
                                images = persistentListOf("Running_Treadmill/0.webp"),
                                equipment = Equipment.OTHER,
                                category = Category.CARDIO
                            ),
                            sets = persistentListOf(UiSet(elapsedTime = 600))
                        ),
                        UiExerciseWithSets(
                            exercise = UiExercise(setMode = SetMode.LOAD, restTime = 120),
                            exerciseDC = UiExerciseDC(
                                name = "Barbell Bench Press - Medium Grip",
                                images = persistentListOf("Barbell_Bench_Press_-_Medium_Grip/0.webp"),
                                equipment = Equipment.MACHINE,
                                category = Category.STRENGTH
                            ),
                            sets = persistentListOf(
                                UiSet(load = Weight.kilograms(80.0), reps = 8),
                                UiSet(load = Weight.kilograms(80.0), reps = 8),
                                UiSet(load = Weight.kilograms(80.0), reps = 9)
                            )
                        )
                    ),
                    workout = UiWorkout(title = "\uD83C\uDFCB Upper body"),
                    isTitleTooLong = false,
                    isTitleEmpty = false,
                    useScrollWheelForInput = false,
                    dismissInputAutomatically = false,
                    showExercisesImages = null,
                    defaultBarWeight = null,
                    updateTitle = { _ -> },
                    updateNotes = { _ -> },
                    addSetToExercise = { _ -> },
                    deleteExercise = { _ -> },
                    deleteSet = { _ -> },
                    saveWorkoutWithExercisesInDB = { },
                    updateExerciseNotes = { _, _ -> },
                    updateExerciseRestTime = { _, _ -> },
                    updateExerciseSetMode = { _, _ -> },
                    moveExercise = { _, _ -> },
                    updateSetTime = { _, _ -> },
                    updateSetReps = { _, _ -> },
                    updateSetLoad = { _, _ -> },
                    updateSetCompleted = { _, _ -> },
                    saveDefaultBarWeight = {}
                )
            }
        }
    }
}
