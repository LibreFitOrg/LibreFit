/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.workout

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ElevatedToggleButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarDefaults.ScreenOffset
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import org.librefit.R
import org.librefit.enums.InfoMode
import org.librefit.enums.PreviousPerformanceSet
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
import org.librefit.ui.components.rememberStickyHeaderScrollConnection
import org.librefit.ui.components.rememberStickyHeaderScrollState
import org.librefit.ui.models.UiExercise
import org.librefit.ui.models.UiExerciseDC
import org.librefit.ui.models.UiExerciseWithSets
import org.librefit.ui.models.UiSet
import org.librefit.ui.screens.shared.SharedViewModel
import org.librefit.ui.theme.LibreFitTheme
import org.librefit.util.Formatter
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun SharedTransitionScope.WorkoutScreen(
    onNavigateBack: () -> Unit,
    onNavigateToBeforeSavingScreen: (Long) -> Unit,
    onNavigateToAddExercises: () -> Unit,
    onNavigateToInfoExercise: (Long, String) -> Unit,
    sharedViewModel: SharedViewModel,
    animatedVisibilityScope: AnimatedVisibilityScope,
    route: Route.WorkoutScreen,
    viewModel: WorkoutScreenViewModel = koinViewModel { parametersOf(route) }
) {

    LaunchedEffect(Unit) {
        //It adds the selected exercises from AddExerciseScreen
        sharedViewModel.getSelectedExercisesList().forEach(viewModel::addExerciseWithSets)
    }

    val timeElapsed by viewModel.timeElapsed.collectAsStateWithLifecycle()

    val isStopwatchPaused by viewModel.isStopwatchPaused.collectAsStateWithLifecycle()

    val exercisesWithSets by viewModel.exercises.collectAsStateWithLifecycle()

    val keepWorkoutScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()

    val restTime by viewModel.restTime.collectAsStateWithLifecycle()

    val idSetWithRunningStopwatch by viewModel.idSetWithRunningStopwatch.collectAsStateWithLifecycle()

    val workoutProgress by viewModel.workoutProgress.collectAsStateWithLifecycle()

    val previousPerformances by viewModel.previousPerformances.collectAsStateWithLifecycle()

    val restTimerProgress by viewModel.restTimerProgress.collectAsStateWithLifecycle()

    val runningWorkoutId by viewModel.runningWorkoutId.collectAsStateWithLifecycle()

    val isHeaderSticky by viewModel.isHeaderSticky.collectAsStateWithLifecycle()

    val useScrollWheelForInput by viewModel.useScrollWheelForInput.collectAsStateWithLifecycle()

    val showExercisesImages by viewModel.displayExercisesImages.collectAsStateWithLifecycle()

    val dismissScrollWheelInputAutomatically by viewModel.dismissScrollWheelInputAutomatically.collectAsStateWithLifecycle()

    val defaultBarWeight by viewModel.defaultBarWeight.collectAsStateWithLifecycle()


    //It keeps the screen turned on
    val currentView = LocalView.current

    DisposableEffect(keepWorkoutScreenOn) {
        if (keepWorkoutScreenOn) {
            currentView.keepScreenOn = true
        }
        onDispose {
            currentView.keepScreenOn = false
        }
    }


    val infoMode = remember { mutableStateOf(InfoMode.DISMISS) }

    InfoModalBottomSheet(infoMode.value) { infoMode.value = InfoMode.DISMISS }


    val idExerciseToDelete = rememberSaveable { mutableStateOf<Long?>(null) }

    idExerciseToDelete.value?.let {
        ConfirmDialog(
            title = stringResource(R.string.delete_exercise_question),
            text = stringResource(R.string.confirm_delete),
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


    BackHandler {
        viewModel.stopWorkoutService()
        onNavigateBack()
    }

    LibreFitScaffold(
        title = AnnotatedString(stringResource(R.string.workout)),
        navigateBack = {
            viewModel.stopWorkoutService()
            onNavigateBack()
        },
        actions = persistentListOf({
            onNavigateToBeforeSavingScreen(runningWorkoutId)
        }),
        actionsEnabled = persistentListOf(!exercisesWithSets.isEmpty()),
        actionsDescription = persistentListOf(stringResource(R.string.done)),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    start = innerPadding.calculateLeftPadding(LayoutDirection.Ltr),
                    end = innerPadding.calculateRightPadding(LayoutDirection.Ltr)
                )
                // Clips the list translated by the sticky header scroll behavior, so the
                // hidden header disappears underneath the app bar instead of drawing over it
                .clipToBounds()
        ) {
            FloatingWorkoutActionBar(
                restTimerProgress = restTimerProgress,
                restTime = restTime,
                modifyRestTime = viewModel::modifyRestTime,
                fabAction = onNavigateToAddExercises
            )
            WorkoutScreenContent(
                animatedVisibilityScope = animatedVisibilityScope,
                exercisesWithSets = exercisesWithSets,
                previousPerformances = previousPerformances,
                idSetWithRunningStopwatch = idSetWithRunningStopwatch,
                timeElapsed = timeElapsed,
                isStopwatchPaused = isStopwatchPaused,
                workoutProgress = workoutProgress,
                isHeaderSticky = isHeaderSticky,
                useScrollWheelForInput = useScrollWheelForInput,
                dismissScrollWheelInputAutomatically = dismissScrollWheelInputAutomatically,
                showExercisesImages = showExercisesImages,
                defaultBarWeight = defaultBarWeight,
                toggleStopwatch = viewModel::toggleStopwatch,
                updateIdSetWithRunningStopwatch = viewModel::updateIdSetWithRunningStopwatch,
                onSelectedExerciseIdChange = { id, idExerciseDC ->
                    onNavigateToInfoExercise(id, idExerciseDC)
                },
                updateSetTime = viewModel::updateSetTime,
                updateSetReps = viewModel::updateSetReps,
                updateSetLoad = viewModel::updateSetLoad,
                updateSetCompleted = viewModel::updateSetCompleted,
                addSetToExercise = viewModel::addSetToExercise,
                deleteSet = viewModel::deleteSet,
                updateExerciseNotes = viewModel::updateExerciseNotes,
                updateExerciseRestTime = viewModel::updateExerciseRestTime,
                updateExerciseSetMode = viewModel::updateExerciseSetMode,
                deleteExercise = { id ->
                    idExerciseToDelete.value = id
                },
                moveExercise = viewModel::moveExercise,
                showInfo = { infoMode.value = it },
                applyPreviousSetPerformance = viewModel::applyPreviousSetPerformance,
                saveDefaultBarWeight = viewModel::saveDefaultBarWeight
            )
        }
    }




    // Keep track of focus to play alter sound or not
    LifecycleResumeEffect(Unit) {
        viewModel.updateFocus(isFocused = true)
        onPauseOrDispose {
            viewModel.updateFocus(isFocused = false)
        }
    }
}


@Composable
private fun SharedTransitionScope.WorkoutScreenContent(
    animatedVisibilityScope: AnimatedVisibilityScope,
    exercisesWithSets: List<UiExerciseWithSets>,
    previousPerformances: List<List<PreviousPerformanceSet>?>,
    timeElapsed: Int,
    isStopwatchPaused: Boolean,
    workoutProgress: Pair<Int, Int>,
    idSetWithRunningStopwatch: Long?,
    isHeaderSticky: Boolean,
    useScrollWheelForInput: Boolean,
    showExercisesImages: Boolean?,
    dismissScrollWheelInputAutomatically: Boolean,
    defaultBarWeight: Double?,
    toggleStopwatch: () -> Unit,
    updateIdSetWithRunningStopwatch: (Long?) -> Unit,
    addSetToExercise: (Long) -> Unit,
    updateSetTime: (Int, Long) -> Unit,
    updateSetReps: (Int, Long) -> Unit,
    updateSetLoad: (Weight, Long) -> Unit,
    updateSetCompleted: (Boolean, Long) -> Unit,
    deleteSet: (Long) -> Unit,
    updateExerciseNotes: (String, Long) -> Unit,
    updateExerciseRestTime: (Int, Long) -> Unit,
    updateExerciseSetMode: (SetMode, Long) -> Unit,
    deleteExercise: (Long) -> Unit,
    moveExercise: (Int, Int) -> Unit,
    onSelectedExerciseIdChange: (Long, String) -> Unit,
    showInfo: (InfoMode) -> Unit,
    applyPreviousSetPerformance: (Long) -> Unit,
    saveDefaultBarWeight: (Double) -> Unit,
) {
    val lazyListState = rememberLazyListState()
    val hapticFeedback = LocalHapticFeedback.current

    // Appear/disappear behavior of the sticky header while the list is scrolled
    val headerScrollState = rememberStickyHeaderScrollState()
    val headerScrollConnection = rememberStickyHeaderScrollConnection(
        state = headerScrollState,
        isEnabled = isHeaderSticky
    )

    // Synchronizes the list scroll position with the header scroll state so that when
    // positioned at the top of the list, the header item scrolls naturally without lagging.
    LaunchedEffect(lazyListState, headerScrollState) {
        snapshotFlow { lazyListState.firstVisibleItemIndex to lazyListState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                headerScrollState.updateScrollPosition(
                    isAtTop = index == 0,
                    firstVisibleItemScrollOffset = offset
                )
            }
    }

    // Ensures the header is fully re-appeared whenever the sticky preference is disabled
    LaunchedEffect(isHeaderSticky) {
        if (!isHeaderSticky) headerScrollState.expand()
    }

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

    LibreFitLazyColumn(
        modifier = Modifier.nestedScroll(headerScrollConnection),
        lazyListState = lazyListState
    ) {
        val headerContent: @Composable LazyItemScope.() -> Unit = {
            ElevatedCard(
                modifier = Modifier
                    .graphicsLayer { translationY = headerScrollState.translationY }
                    .onSizeChanged { headerScrollState.onHeaderSizeChanged(it.height) },
                shape = MaterialTheme.shapes.extraLargeIncreased
            ) {
                Column(
                    modifier = Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val animatedProgress = animateFloatAsState(
                        targetValue = workoutProgress.let { p ->
                            p.first.toFloat() / (p.second.takeUnless { it == 0 }
                                ?: 1) // Avoid 0 division
                        },
                        animationSpec = WavyProgressIndicatorDefaults.ProgressAnimationSpec,
                        label = "AnimatedProgressForWavyIndicator"
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.completed_sets) + ": ${workoutProgress.first}/${workoutProgress.second}",
                        )
                        LinearWavyProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            progress = { animatedProgress.value },
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        //Play/Pause button
                        ElevatedToggleButton(
                            checked = !isStopwatchPaused,
                            onCheckedChange = { toggleStopwatch() },
                            shapes = ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.size)
                        ) {
                            Icon(
                                painter = painterResource(if (isStopwatchPaused) R.drawable.ic_play_arrow else R.drawable.ic_pause),
                                contentDescription = stringResource(if (isStopwatchPaused) R.string.pause else R.string.resume),
                            )
                        }

                        Text(
                            text = stringResource(R.string.elapsed_time) + ": " + Formatter.formatTime(
                                timeElapsed
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }

            }
        }

        if (isHeaderSticky) {
            stickyHeader { headerContent() }
        } else {
            item { headerContent() }
        }
        if (exercisesWithSets.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DumbbellLottie()
                    Text(
                        text = stringResource(id = R.string.add_to_empty_workout),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            itemsIndexed(
                items = exercisesWithSets,
                key = { _, exercise -> exercise.exercise.id }
            ) { i, exerciseWithSets ->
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
                        previousPerformances = previousPerformances.getOrNull(i),
                        idSetWithRunningStopwatch = idSetWithRunningStopwatch,
                        useScrollWheelForInput = useScrollWheelForInput,
                        workout = true,
                        addSet = addSetToExercise,
                        onDetail = onSelectedExerciseIdChange,
                        onDelete = deleteExercise,
                        showExercisesImages = showExercisesImages,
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
                        isDragging = isDragging,
                        defaultBarWeight = defaultBarWeight,
                        dismissScrollWheelInputAutomatically = dismissScrollWheelInputAutomatically,
                        onReorderRequest = { isReorderingEnabled = true },
                        deleteSet = deleteSet,
                        showInfo = showInfo,
                        updateIdSetWithRunningStopwatch = updateIdSetWithRunningStopwatch,
                        updateExerciseNotes = updateExerciseNotes,
                        updateExerciseRestTime = updateExerciseRestTime,
                        updateExerciseSetMode = updateExerciseSetMode,
                        updateSetTime = updateSetTime,
                        updateSetReps = updateSetReps,
                        updateSetLoad = updateSetLoad,
                        updateSetCompleted = updateSetCompleted,
                        applyPreviousSetPerformance = applyPreviousSetPerformance,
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


@Composable
private fun BoxScope.FloatingWorkoutActionBar(
    restTimerProgress: Float,
    restTime: Int,
    modifyRestTime: (Boolean) -> Unit,
    fabAction: () -> Unit
) {
    HorizontalFloatingToolbar(
        expanded = restTime != 0,
        floatingActionButton = {
            FloatingToolbarDefaults.StandardFloatingActionButton(
                onClick = fabAction
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.add_exercise)
                )
            }
        },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .offset(y = -ScreenOffset, x = -ScreenOffset)
            .zIndex(1f),
    ) {
        val animatedTimerProgress = animateFloatAsState(
            targetValue = restTimerProgress,
            animationSpec = WavyProgressIndicatorDefaults.ProgressAnimationSpec,
            label = "progressTimerAnimation"
        )
        //Rest timer
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconSize = remember { 48.dp }
            Text(
                modifier = Modifier.padding(start = 10.dp),
                text = stringResource(R.string.rest)
            )
            Box(
                contentAlignment = Alignment.Center
            ) {
                CircularWavyProgressIndicator(
                    modifier = Modifier.size(iconSize),
                    progress = { animatedTimerProgress.value },
                )
                Text("$restTime")
            }

            val interactionSources = remember { List(2) { MutableInteractionSource() } }
            ButtonGroup(
                overflowIndicator = {}
            ) {
                customItem(
                    buttonGroupContent = {
                        IconButton(
                            modifier = Modifier.animateWidth(interactionSources[0]),
                            onClick = { modifyRestTime(false) },
                            enabled = restTime > 0,
                            shapes = IconButtonDefaults.shapes(),
                            interactionSource = interactionSources[0]
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_replay_10),
                                contentDescription = stringResource(R.string.add_ten_seconds),
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    },
                    menuContent = {}
                )
                customItem(
                    buttonGroupContent = {
                        IconButton(
                            modifier = Modifier.animateWidth(interactionSources[1]),
                            onClick = { modifyRestTime(true) },
                            enabled = restTime > 0,
                            shapes = IconButtonDefaults.shapes(),
                            interactionSource = interactionSources[1]
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_forward_10),
                                contentDescription = stringResource(R.string.reduce_ten_seconds),
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    },
                    menuContent = {}
                )
            }


        }
    }
}

@Preview(device = "id:medium_phone")
@Composable
private fun WorkoutScreenPreview() {
    val e = listOf(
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
    val workoutProgress = e.sumOf { it.sets.count { s -> s.completed } } to e.sumOf { it.sets.size }
    LibreFitTheme(dynamicColor = false, themeMode = ThemeMode.DARK) {
        SharedTransitionLayout {
            AnimatedVisibility(true) {
                LibreFitScaffold(
                    title = AnnotatedString(stringResource(R.string.workout)),
                    navigateBack = {},
                    actions = persistentListOf({}),
                    actionsEnabled = persistentListOf(e.isNotEmpty()),
                    actionsDescription = persistentListOf(stringResource(R.string.done)),
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        WorkoutScreenContent(
                            animatedVisibilityScope = this@AnimatedVisibility,
                            exercisesWithSets = e,
                            previousPerformances = listOf(
                                listOf(
                                    PreviousPerformanceSet(time = 612)
                                ),
                                listOf(
                                    PreviousPerformanceSet(load = Weight.kilograms(80.0), reps = 7),
                                    PreviousPerformanceSet(load = Weight.kilograms(80.0), reps = 8),
                                    PreviousPerformanceSet(load = Weight.kilograms(80.0), reps = 8)
                                ),
                                listOf(
                                    PreviousPerformanceSet(reps = 7),
                                    PreviousPerformanceSet(reps = 8),
                                    PreviousPerformanceSet(reps = 8)
                                ),
                                listOf(
                                    PreviousPerformanceSet(time = 143),
                                )
                            ),
                            idSetWithRunningStopwatch = null,
                            updateIdSetWithRunningStopwatch = {},
                            timeElapsed = 3686,
                            isStopwatchPaused = false,
                            workoutProgress = workoutProgress,
                            isHeaderSticky = true,
                            useScrollWheelForInput = true,
                            showExercisesImages = null,
                            dismissScrollWheelInputAutomatically = false,
                            defaultBarWeight = null,
                            toggleStopwatch = {},
                            addSetToExercise = {},
                            updateSetTime = { _, _ -> },
                            updateSetReps = { _, _ -> },
                            updateSetLoad = { _, _ -> },
                            updateSetCompleted = { _, _ -> },
                            deleteSet = {},
                            updateExerciseNotes = { _, _ -> },
                            updateExerciseRestTime = { _, _ -> },
                            updateExerciseSetMode = { _, _ -> },
                            deleteExercise = {},
                            moveExercise = { _, _ -> },
                            onSelectedExerciseIdChange = { _, _ -> },
                            showInfo = {},
                            applyPreviousSetPerformance = {},
                            saveDefaultBarWeight = {}
                        )
                        FloatingWorkoutActionBar(
                            restTimerProgress = 97f / 120,
                            restTime = 0,
                            modifyRestTime = {},
                            fabAction = {}
                        )
                    }
                }
            }
        }
    }

}
