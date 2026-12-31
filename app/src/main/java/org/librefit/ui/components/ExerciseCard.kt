/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.Wallpapers
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.librefit.R
import org.librefit.enums.InfoMode
import org.librefit.enums.PreviousPerformanceSet
import org.librefit.enums.SetMode
import org.librefit.enums.exercise.Equipment
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.models.Weight
import org.librefit.nav.LocalUnitSystem
import org.librefit.ui.components.modalBottomSheets.BarbellCalculatorModalBottomSheet
import org.librefit.ui.components.modalBottomSheets.InputModalBottomSheet
import org.librefit.ui.models.InputModalBottomSheetState
import org.librefit.ui.models.UiExercise
import org.librefit.ui.models.UiExerciseDC
import org.librefit.ui.models.UiExerciseWithSets
import org.librefit.ui.models.UiSet
import org.librefit.ui.models.autoUnitSuffix
import org.librefit.ui.models.doubleValue
import org.librefit.ui.models.formatToText
import org.librefit.ui.theme.LibreFitTheme
import org.librefit.util.Formatter
import org.librefit.util.Formatter.getDecimalDigitsAsInteger
import org.librefit.util.textFieldTransformations.NumericInputTransformation
import org.librefit.util.textFieldTransformations.TimeInputTransformation
import org.librefit.util.textFieldTransformations.TimeOutputTransformation
import org.librefit.util.textFieldTransformations.WeightInputTransformation
import org.librefit.util.textFieldTransformations.WeightOutputTransformation
import org.librefit.util.textFieldTransformations.toWeightDigitsBuffer
import org.librefit.util.textFieldTransformations.weightBufferToWeight
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

/**
 * A custom [ElevatedCard] designed to display an [UiExerciseWithSets] with a uniform appearance across
 * the app.
 *
 * @param modifier A [Modifier] applied to the card's root (e.g. shadow/elevation).
 * List placement animation is not applied here: hosts own it via `ReorderableItem`'s
 * `animateItemModifier` so it can be gated while this card's size transition runs
 * (see [onSizeTransitionChange]).
 * @param animatedVisibilityScope Used for image's animation transition
 * @param exerciseWithSets An instance of [UiExerciseWithSets] containing all the relevant information
 * required for the card display.
 * @param previousPerformances When not null and not empty, it displays the performances of previous set next
 * to the associated set. The strings should be already formatted and ready to be displayed.
 * @param addSet A lambda function invoked when the "Add set" button is clicked.
 * @param onDetail A lambda function triggered when the exercise's name or image is clicked, which should open
 * the [org.librefit.ui.screens.infoExercise.InfoExerciseScreen].
 * @param onDelete A lambda function executed when the *Delete* icon is clicked, it should result in
 * the removal of the card.
 * @param isCollapsed When `true`, the card collapses its editable body to provide clearer reorder feedback. So it's true only when reordering one of exercises in the list.
 * @param dragHandleModifier Modifier applied to the optional drag handle.
 * @param onReorderRequest A lambda triggered when the `reorder` option from dropdown menu is pressed.
 * @param interactionSource Optional [MutableInteractionSource] shared with the host's
 * `draggableHandle`, which emits `DragInteraction.Start` while this card is dragged. Forwarded
 * to the card so Material 3 animates the token dragged elevation (1.dp → 8.dp); `null` keeps
 * the card at its rest elevation (e.g. previews). Click handling is a no-op: every control
 * inside the card is independently clickable, and `enabled` must stay `true` even while
 * collapsed so the card never resolves disabled colors during reorder.
 * @param useScrollWheelForInput If `true`, [InputModalBottomSheet] appears instead of keyboard
 * @param dismissScrollWheelInputAutomatically If both this and [useScrollWheelForInput] are `true`, the [InputModalBottomSheet] will be dismissed automatically after first edit.
 * @param showExercisesImages If `true`, it shows image of exercise
 * @param updateExerciseNotes A function to update notes based on [UiExercise.id]. For more details, refer to
 * [org.librefit.ui.screens.workout.WorkoutScreenViewModel.updateExerciseNotes] and
 * [org.librefit.ui.screens.editWorkout.EditWorkoutScreenViewModel.updateExerciseNotes].
 * @param updateExerciseRestTime A function to update rest time based on [UiExercise.id]. For more details, refer to
 * [org.librefit.ui.screens.workout.WorkoutScreenViewModel.updateExerciseRestTime] and
 * [org.librefit.ui.screens.editWorkout.EditWorkoutScreenViewModel.updateExerciseRestTime].
 * @param updateExerciseSetMode A function to update the set mode based on.
 * For more details, refer to [org.librefit.ui.screens.workout.WorkoutScreenViewModel.updateExerciseSetMode]
 * and [org.librefit.ui.screens.editWorkout.EditWorkoutScreenViewModel.updateExerciseSetMode].
 * @param updateSetLoad A function to update load based on [UiSet.id]. For more details, refer to
 * [org.librefit.ui.screens.workout.WorkoutScreenViewModel.updateSetLoad] and
 * [org.librefit.ui.screens.editWorkout.EditWorkoutScreenViewModel.updateSetLoad].
 * @param updateSetReps A function to update reps based on [UiSet.id]. For more details, refer to
 * [org.librefit.ui.screens.workout.WorkoutScreenViewModel.updateSetReps] and
 * [org.librefit.ui.screens.editWorkout.EditWorkoutScreenViewModel.updateSetReps].
 * @param updateSetTime A function to update time based on [UiSet.id].. For more details, refer to
 * [org.librefit.ui.screens.workout.WorkoutScreenViewModel.updateSetTime] and
 * [org.librefit.ui.screens.editWorkout.EditWorkoutScreenViewModel.updateSetTime].
 * @param updateSetCompleted A function to update completed state based on [UiSet.id]. For more details, refer to
 * [org.librefit.ui.screens.workout.WorkoutScreenViewModel.updateSetCompleted] and
 * [org.librefit.ui.screens.editWorkout.EditWorkoutScreenViewModel.updateSetCompleted].
 * @param deleteSet A function called when the user swipes the set to remove it.
 * @param showInfo A lambda function executed when info icon next to "type of set" or "rest time" text
 * is clicked. The passed parameter is used by [org.librefit.ui.components.modalBottomSheets.InfoModalBottomSheet] to show the relevant information.
 * @param idSetWithRunningStopwatch The ID of the set whose stopwatch is currently active. This ensures
 * only one timer runs at a time. The composable will display a running stopwatch for the
 * set matching this ID. Pass null if no timer is active. This parameter is only used when [workout] is `true`.
 * @param updateIdSetWithRunningStopwatch A callback invoked when the user interacts with a set with a
 * running stopwatch. It provides the ID of the set that should become active, or null to stop the current timer.
 * This parameter is only used when [workout] is `true`.
 * @param workout A Boolean flag indicating whether a checkbox should be displayed next to each set.
 * @param applyPreviousSetPerformance Triggered when the user clicks the previous set performance
 * (on the left to the set counter) * and should update the current set with the values of the previous set.
 * @param saveDefaultBarWeight A function invoked when the user saves a default barbell weight from
 * the barbell calculator.
 * @param onSizeTransitionChange A callback invoked with `true` when the collapse/expand size
 * transition starts and `false` when it ends (the [MutableTransitionState] becomes idle). The start
 * is reported synchronously in the same frame as the transition begins; the end is reported once
 * the animation completes. List hosts pass this to disable placement animation while any card's
 * size transition is running, so it cannot fight the height change. Reports are idempotent: the
 * caller should track the card's ID in a set (add on `true`, remove on `false`) and additionally
 * remove the ID when the card leaves composition mid-transition, since a disposed card can no
 * longer report the end.
 */
@Composable
fun SharedTransitionScope.ExerciseCard(
    modifier: Modifier = Modifier,
    animatedVisibilityScope: AnimatedVisibilityScope,
    exerciseWithSets: UiExerciseWithSets,
    previousPerformances: List<PreviousPerformanceSet>? = null,
    workout: Boolean = false,
    idSetWithRunningStopwatch: Long? = null,
    addSet: (Long) -> Unit,
    onDetail: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    isCollapsed: Boolean = false,
    dragHandleModifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
    useScrollWheelForInput: Boolean,
    dismissScrollWheelInputAutomatically: Boolean,
    showExercisesImages: Boolean?,
    defaultBarWeight: Double?,
    onReorderRequest: () -> Unit,
    deleteSet: (Long) -> Unit,
    updateExerciseNotes: (String, Long) -> Unit,
    updateExerciseRestTime: (Int, Long) -> Unit,
    updateExerciseSetMode: (SetMode, Long) -> Unit,
    updateSetTime: (Int, Long) -> Unit,
    updateSetReps: (Int, Long) -> Unit,
    updateSetLoad: (Weight, Long) -> Unit,
    updateSetCompleted: (Boolean, Long) -> Unit,
    showInfo: (InfoMode) -> Unit,
    updateIdSetWithRunningStopwatch: (Long?) -> Unit = {},
    applyPreviousSetPerformance: (Long) -> Unit = {},
    saveDefaultBarWeight: (Double) -> Unit,
    onSizeTransitionChange: (Boolean) -> Unit = {},
) {
    val unit = autoUnitSuffix()

    var showMenu by rememberSaveable { mutableStateOf(false) }

    // Drives the collapse/expand AnimatedVisibility below and lets the caller observe
    // when the size transition is actually running (!isIdle) instead of guessing
    // with a timer. The caller disables the list's placement animation during this
    // window so it cannot fight the height change.
    val collapseState = remember { MutableTransitionState(!isCollapsed) }
    collapseState.targetState = !isCollapsed
    // Report the start of the transition synchronously (same frame as the targetState
    // write above): snapshotFlow would lag by a snapshot apply, by which time the
    // placement animation it gates has already started. isIdle flips to false the
    // moment targetState diverges from currentState, so this fires immediately.
    // SideEffect runs after composition commits in the same frame; the repeated
    // `true` reports on later recompositions are idempotent for the caller.
    SideEffect {
        if (!collapseState.isIdle) onSizeTransitionChange(true)
    }
    // End-of-transition reporting only: the start is signalled synchronously above.
    LaunchedEffect(collapseState) {
        snapshotFlow { !collapseState.isIdle }
            .collect { isTransitioning ->
                if (!isTransitioning) onSizeTransitionChange(false)
            }
    }

    val shape = MaterialTheme.shapes.extraLarge
    ElevatedCard(
        onClick = {},
        interactionSource = interactionSource,
        modifier = modifier,
        shape = shape,
        elevation = CardDefaults.elevatedCardElevation(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(enabled = !isCollapsed) {
                            onDetail(exerciseWithSets.exercise.id, exerciseWithSets.exerciseDC.id)
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val model =
                        remember(exerciseWithSets.exerciseDC.images) { exerciseWithSets.exerciseDC.images.firstOrNull() }
                    if (showExercisesImages == true) {
                        AsyncImage(
                            model = model?.let { "file:///android_asset/${it}" },
                            fallback = painterResource(R.drawable.no_image),
                            contentDescription = exerciseWithSets.exerciseDC.name,
                            contentScale = ContentScale.Crop,
                            colorFilter = if (model == null) ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant) else null,
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .sharedElement(
                                    sharedContentState = rememberSharedContentState(
                                        key = exerciseWithSets.exercise.id.toString() + exerciseWithSets.exerciseDC.id
                                    ),
                                    animatedVisibilityScope = animatedVisibilityScope
                                )
                                .size(50.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                    }
                    Text(
                        text = exerciseWithSets.exerciseDC.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                AnimatedContent(
                    targetState = isCollapsed,
                    label = "DragHandleTransition",
                ) { isReordering ->
                    if (isReordering) {
                        IconButton(
                            modifier = dragHandleModifier,
                            onClick = {}
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_drag_handle),
                                contentDescription = stringResource(R.string.reorder)
                            )
                        }
                    } else {
                        Box {
                            IconButton(
                                onClick = { showMenu = true }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_more_options),
                                    contentDescription = stringResource(R.string.more_options)
                                )
                            }
                            DropdownMenuPopup(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(0, 1)
                                ) {
                                    DropdownMenuItem(
                                        onClick = {
                                            showMenu = false
                                            onReorderRequest()
                                        },
                                        text = { Text(stringResource(R.string.reorder)) },
                                        shape = MenuDefaults.leadingItemShape,
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_reorder),
                                                contentDescription = null
                                            )
                                        }
                                    )
                                    DropdownMenuItem(
                                        onClick = {
                                            showMenu = false
                                            onDelete(exerciseWithSets.exercise.id)
                                        },
                                        text = { Text(stringResource(R.string.delete)) },
                                        shape = MenuDefaults.trailingItemShape,
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_delete),
                                                contentDescription = null
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visibleState = collapseState) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val notesTextFieldState = rememberTextFieldState(
                        initialText = exerciseWithSets.exercise.notes
                    )
                    // External writes (async load) must reach the buffer; compare against
                    // the current text so self-writes from typing never move the cursor.
                    LaunchedEffect(exerciseWithSets.exercise.notes) {
                        val external = exerciseWithSets.exercise.notes
                        if (notesTextFieldState.text.toString() != external) {
                            notesTextFieldState.setTextAndPlaceCursorAtEnd(external)
                        }
                    }
                    val currentExerciseNotes by rememberUpdatedState(exerciseWithSets.exercise.notes)
                    LaunchedEffect(notesTextFieldState) {
                        snapshotFlow { notesTextFieldState.text.toString() }
                            .distinctUntilChanged()
                            .collectLatest { text ->
                                if (text != currentExerciseNotes) {
                                    updateExerciseNotes(text, exerciseWithSets.exercise.id)
                                }
                            }
                    }
                    OutlinedTextField(
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = stringResource(id = R.string.notes)) },
                        state = notesTextFieldState
                    )

                    //Rest timer slider
                    Column {
                        // Hoist the slider state as single source of truth
                        val sliderState = rememberSliderState(
                            value = exerciseWithSets.exercise.restTime.toFloat(),
                            trackRange = 0f..300f,
                            steps = 19 // 20 intervals -> exact multiples of 15 natively
                        )

                        // Keep state synced if restTime is modified externally (e.g., from the ViewModel)
                        LaunchedEffect(exerciseWithSets.exercise.restTime) {
                            if (!sliderState.isDragging) {
                                sliderState.value = exerciseWithSets.exercise.restTime.toFloat()
                            }
                        }

                        var showSlider by rememberSaveable { mutableStateOf(false) }
                        val haptic = LocalHapticFeedback.current

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    // Read more at InfoModalBottomSheet
                                    onClick = { showInfo(InfoMode.REST_TIMER) }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_info),
                                        contentDescription = stringResource(R.string.info)
                                    )
                                }
                                Text(
                                    stringResource(R.string.rest_time) + ": " + sliderState.value.roundToInt()
                                            + " " + stringResource(R.string.seconds).replaceFirstChar { it.lowercase() }
                                )
                            }
                            IconToggleButton(
                                checked = showSlider,
                                onCheckedChange = {
                                    showSlider = it
                                    haptic.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                                }
                            ) {
                                Icon(
                                    painter = painterResource(if (showSlider) R.drawable.ic_check else R.drawable.ic_edit),
                                    contentDescription = stringResource(if (showSlider) R.string.save else R.string.edit)
                                )
                            }
                        }
                        AnimatedVisibility(visible = showSlider) {
                            Slider(
                                state = sliderState,
                                // SliderState is controlled: write the gesture's candidate value back,
                                // otherwise the thumb never moves (SliderState API contract).
                                onValueChange = {
                                    sliderState.value = it
                                    // Tick once per discrete step crossed during a drag
                                    // (onValueChange only fires when the snapped value changes).
                                    if (sliderState.isDragging) {
                                        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    }
                                },
                                onValueChangeFinished = {
                                    // Only hit the ViewModel when the user finishes dragging/clicking
                                    updateExerciseRestTime(
                                        sliderState.value.roundToInt(),
                                        exerciseWithSets.exercise.id
                                    )
                                }
                            )
                        }
                    }

                    HorizontalDivider()

                    // Set mode selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(0.5f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            IconButton(
                                // Refer to InfoModalBottomSheet to know the reason behind this value.
                                // Do NOT change it.
                                onClick = { showInfo(InfoMode.TYPE_OF_SET) }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_info),
                                    contentDescription = stringResource(R.string.info) + ":"
                                )
                            }
                            Text(stringResource(R.string.type_of_set))
                        }

                        var expanded by remember { mutableStateOf(false) }


                        // Type of set selector
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = it },
                            modifier = Modifier
                                .padding(start = 10.dp, end = 10.dp)
                                .weight(0.5f)
                        ) {
                            val setModeText =
                                stringResource(Formatter.setModeToStringId(exerciseWithSets.exercise.setMode))
                            val setModeTextFieldState =
                                rememberTextFieldState(initialText = setModeText)
                            LaunchedEffect(setModeText) {
                                if (setModeTextFieldState.text.toString() != setModeText) {
                                    setModeTextFieldState.setTextAndPlaceCursorAtEnd(setModeText)
                                }
                            }
                            OutlinedTextField(
                                shape = MaterialTheme.shapes.large,
                                readOnly = true,
                                state = setModeTextFieldState,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                                },
                                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                // Allow DropdownMenuGroup to control styling, shape, and elevation
                                containerColor = Color.Transparent,
                                shadowElevation = 0.dp,
                                border = null
                            ) {
                                // Wrap items inside Expressive DropdownMenuGroup
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(0, 1)
                                ) {
                                    val itemCount = SetMode.entries.size

                                    SetMode.entries.forEachIndexed { index, mode ->
                                        val isSelected = mode == exerciseWithSets.exercise.setMode

                                        CheckableDropdownMenuItem(
                                            checked = isSelected,
                                            onCheckedChange = {
                                                expanded = false
                                                updateExerciseSetMode(
                                                    mode,
                                                    exerciseWithSets.exercise.id
                                                )
                                            },
                                            text = {
                                                Text(
                                                    text = stringResource(
                                                        Formatter.setModeToStringId(
                                                            mode
                                                        )
                                                    )
                                                )
                                            },
                                            // Expressive rounded shapes per item position in group
                                            shapes = MenuDefaults.itemShape(index, itemCount),
                                        )
                                    }

                                }
                            }
                        }
                    }

                    ElevatedCard(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    ) {
                        // Shared column spec: header and every set row use identical slots
                        // (see SetRowColumns) so labels stay aligned over their fields.
                        val setMode = exerciseWithSets.exercise.setMode
                        val hasLoad = setMode == SetMode.LOAD ||
                                setMode == SetMode.BODYWEIGHT_WITH_LOAD
                        val setRowColumns = SetRowColumns(
                            previous = if (!previousPerformances.isNullOrEmpty()) 1f else null,
                            load = if (hasLoad) 1.4f else null,
                            value = if (setMode == SetMode.DURATION) 1.2f else 1f,
                        )
                        SetRowHeader(
                            columns = setRowColumns,
                            setMode = setMode,
                            workout = workout,
                            unitSuffix = unit,
                        )

                        //Sets
                        Column(modifier = Modifier.animateContentSize()) {
                            exerciseWithSets.sets.forEachIndexed { i, set ->
                                key(set.id) {
                                    Set(
                                        i = i,
                                        set = set,
                                        previousSet = previousPerformances?.getOrNull(i),
                                        lastIndex = exerciseWithSets.sets.lastIndex,
                                        setMode = exerciseWithSets.exercise.setMode,
                                        isStopwatchRunning = idSetWithRunningStopwatch == null,
                                        isThisSetStopwatchRunning = idSetWithRunningStopwatch == set.id,
                                        workout = workout,
                                        useScrollWheelForInput = useScrollWheelForInput,
                                        dismissScrollWheelInputAutomatically = dismissScrollWheelInputAutomatically,
                                        deleteSet = deleteSet,
                                        updateIdSetWithRunningStopwatch = updateIdSetWithRunningStopwatch,
                                        updateSetTime = updateSetTime,
                                        updateSetReps = updateSetReps,
                                        updateSetLoad = updateSetLoad,
                                        updateSetCompleted = updateSetCompleted,
                                        applyPreviousSet = applyPreviousSetPerformance,
                                        columns = setRowColumns
                                    )
                                }
                            }
                        }
                    }

                    //Add set button + barbell calculator (if exercise requires barbell)

                    if (exerciseWithSets.exerciseDC.equipment != Equipment.BARBELL) {
                        LibreFitButton(
                            text = stringResource(id = R.string.add_set),
                            icon = painterResource(R.drawable.ic_add_circle),
                            onClick = { addSet(exerciseWithSets.exercise.id) },
                            elevated = false
                        )
                    } else {
                        var showBarbellCalculator by rememberSaveable { mutableStateOf(false) }

                        if (showBarbellCalculator) {
                            val lastSet = exerciseWithSets.sets.lastOrNull { !it.completed }
                                ?: exerciseWithSets.sets.lastOrNull()

                            BarbellCalculatorModalBottomSheet(
                                initialTargetWeight = lastSet?.load ?: Weight.auto(50.0),
                                defaultBarWeight = defaultBarWeight,
                                onSaveDefaultBarWeight = saveDefaultBarWeight
                            ) {
                                showBarbellCalculator = false
                            }
                        }

                        val interactionSources = remember { List(2) { MutableInteractionSource() } }
                        ButtonGroup(
                            overflowIndicator = {}
                        ) {
                            customItem(
                                buttonGroupContent = {
                                    OutlinedIconButton(
                                        onClick = {
                                            showBarbellCalculator = true
                                        },
                                        shapes = IconButtonDefaults.shapes(),
                                        interactionSource = interactionSources[0],
                                        modifier = Modifier.animateWidth(interactionSources[0])
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_barbell),
                                            contentDescription = stringResource(R.string.barbell_calculator)
                                        )
                                    }
                                },
                                menuContent = {}
                            )
                            customItem(
                                buttonGroupContent = {
                                    LibreFitButton(
                                        text = stringResource(id = R.string.add_set),
                                        icon = painterResource(R.drawable.ic_add_circle),
                                        onClick = { addSet(exerciseWithSets.exercise.id) },
                                        elevated = false,
                                        interactionSource = interactionSources[1],
                                        modifier = Modifier
                                            .weight(1f)
                                            .animateWidth(interactionSources[1])
                                    )
                                },
                                menuContent = {}
                            )
                        }
                    }


                }
            }
        }
    }
}

/** Fixed set-number slot, shared by header and rows. */
private val SetNumberSlotWidth = 30.dp

/** Checkbox / done-icon slot (48.dp touch target), shared by header and rows. */
private val SetTrailingSlotWidth = 48.dp

/** Horizontal inset applied identically to the header row and every set row. */
private val SetRowHorizontalPadding = 8.dp

private val LoadFieldMaxWidth = 120.dp
private val ValueFieldMaxWidth = 96.dp

/**
 * Weighted flexible columns of a set row, shared by the headline and every set row so
 * labels stay aligned over their fields. A null weight means the column is absent for
 * the current mode / availability (fixed # and trailing slots are constants above).
 *
 * @property previous Weight of the previous-performance column, or null when no previous
 * performances are shown.
 * @property load Weight of the load column, or null in BODYWEIGHT / DURATION modes.
 * @property value Weight of the reps (or time) column.
 */
private data class SetRowColumns(
    val previous: Float?,
    val load: Float?,
    val value: Float,
)

/**
 * Headline above the sets list. Uses exactly the slots and horizontal padding of a set
 * row in [Set], so each label is centered over its column.
 *
 * @param columns Shared column spec for header and rows.
 * @param setMode Current set mode, deciding which labels are shown.
 * @param workout Whether the trailing done column is shown.
 * @param unitSuffix Unit suffix appended to the load label, e.g. "kg".
 * @param modifier Modifier applied to the root row.
 */
@Composable
private fun SetRowHeader(
    columns: SetRowColumns,
    setMode: SetMode,
    workout: Boolean,
    unitSuffix: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SetRowHorizontalPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(SetNumberSlotWidth))
        columns.previous?.let { weight ->
            Box(modifier = Modifier.weight(weight), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.previous),
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (setMode == SetMode.DURATION) {
            Box(modifier = Modifier.weight(columns.value), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.time),
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            columns.load?.let { weight ->
                Box(modifier = Modifier.weight(weight), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.load) + " (" + unitSuffix + ")",
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Box(modifier = Modifier.weight(columns.value), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(id = R.string.reps),
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (workout) {
            Box(
                modifier = Modifier.width(SetTrailingSlotWidth),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = stringResource(R.string.done),
                )
            }
        }
    }
}

@Composable
private fun Set(
    i: Int,
    set: UiSet,
    previousSet: PreviousPerformanceSet? = null,
    lastIndex: Int,
    setMode: SetMode,
    isStopwatchRunning: Boolean,
    isThisSetStopwatchRunning: Boolean,
    workout: Boolean,
    useScrollWheelForInput: Boolean,
    dismissScrollWheelInputAutomatically: Boolean,
    deleteSet: (Long) -> Unit,
    updateSetTime: (Int, Long) -> Unit,
    updateSetReps: (Int, Long) -> Unit,
    updateSetLoad: (Weight, Long) -> Unit,
    updateSetCompleted: (Boolean, Long) -> Unit,
    updateIdSetWithRunningStopwatch: (Long?) -> Unit,
    applyPreviousSet: (Long) -> Unit,
    columns: SetRowColumns
) {
    val unitSystem = LocalUnitSystem.current

    val timeTextFieldState = rememberTextFieldState(
        initialText = Formatter.formateSecondsInMinutesAndSeconds(set.elapsedTime)
            .filter { it != ':' }
    )
    // Fixed-point digits buffer (e.g. "0011" for 0.11), like the time field: append-typing
    // edits the least significant digit, so the field never reformats mid-edit. Conversion
    // lives in WeightBuffer: values are rounded (not truncated) and never clamped, so a
    // loaded load above 999.99 is displayed faithfully; the cap only limits typed input.
    val weightTextFieldState = rememberTextFieldState(
        initialText = set.load.toWeightDigitsBuffer(unitSystem)
    )
    val repTextFieldState = rememberTextFieldState(initialText = set.reps.toString())

    // Sync weight with text field (external writers: bottom sheet, apply previous set, unit change).
    // Compare by parsed value so self-writes (from typing) never reformat the field mid-edit.
    LaunchedEffect(set.load, unitSystem) {
        val formatted = set.load.toWeightDigitsBuffer(unitSystem)
        if (weightTextFieldState.text.toString().weightBufferToWeight(unitSystem) != set.load) {
            weightTextFieldState.setTextAndPlaceCursorAtEnd(formatted)
        }
    }

    // Sync reps with text field. Compare by parsed value, treating blank as 0 (the
    // collector's contract), so a field cleared mid-edit is never rewritten to "0".
    LaunchedEffect(set.reps) {
        val formatted = set.reps.toString()
        val bufferValue = Formatter.parseIntegerFromString(repTextFieldState.text.toString()) ?: 0
        if (bufferValue != set.reps) {
            repTextFieldState.setTextAndPlaceCursorAtEnd(formatted)
        }
    }

    // Sync weight text field with load (blank writes 0.0, restoring the pre-migration contract).
    // Guard against unchanged values so composition (initial emission) or a scroll-off/on
    // re-entry never rewrites the load in the ViewModel or re-triggers repository sync.
    val currentLoad by rememberUpdatedState(set.load)
    LaunchedEffect(weightTextFieldState) {
        snapshotFlow { weightTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collectLatest { rawText ->
                val newLoad = rawText.weightBufferToWeight(unitSystem)
                if (newLoad != currentLoad) {
                    updateSetLoad(newLoad, set.id)
                }
            }
    }

    // Sync reps text field with reps. Blank writes 0 (like the weight field), so the
    // field and the model never diverge: clearing the field persists 0 instead of
    // silently keeping the last value (which a following prefilled set would resurrect).
    val currentReps by rememberUpdatedState(set.reps)
    LaunchedEffect(repTextFieldState) {
        snapshotFlow { repTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collectLatest { rawText ->
                val newReps = Formatter.parseIntegerFromString(rawText) ?: 0
                if (newReps != currentReps) {
                    updateSetReps(newReps, set.id)
                }
            }
    }

    // Sync elapsed time with time text field
    LaunchedEffect(set.elapsedTime) {
        val formatted =
            Formatter.formateSecondsInMinutesAndSeconds(set.elapsedTime).filter { it != ':' }
        if (timeTextFieldState.text.toString() != formatted) {
            timeTextFieldState.setTextAndPlaceCursorAtEnd(formatted)
        }
    }

    // Sync time text field with elapsed time
    LaunchedEffect(timeTextFieldState) {
        snapshotFlow { timeTextFieldState.text.toString() }.collectLatest { rawText ->
            val padded = rawText.padStart(4, '0')
            val seconds = padded.takeLast(2)
            val minutes = padded.dropLast(2).takeLast(2)
            val newValue = Formatter.parseTimeInputToSeconds(
                input = "$minutes:$seconds"
            )
            if (newValue != set.elapsedTime) {
                updateSetTime(newValue, set.id)
            }
        }
    }

    val swipeToDismissBoxState = rememberSwipeToDismissBoxState()

    var inputModalBottomSheetState by remember { mutableStateOf<InputModalBottomSheetState?>(null) }
    var inputSetId by rememberSaveable { mutableStateOf<Long?>(null) }

    inputModalBottomSheetState?.let {
        InputModalBottomSheet(
            state = it,
            onValueChange = { newState ->
                inputModalBottomSheetState = newState
                inputSetId?.let { id ->
                    when (newState) {
                        is InputModalBottomSheetState.Weight -> {
                            updateSetLoad(
                                Weight.auto(newState.totalWeight, unitSystem),
                                id
                            )
                        }

                        is InputModalBottomSheetState.Reps -> {
                            updateSetReps(newState.reps, id)
                        }

                        is InputModalBottomSheetState.MinutesSeconds -> {
                            updateSetTime(newState.totalSeconds, id)
                        }

                        else -> error("newState in ExerciseCard should not have this value: $newState")
                    }
                }
            },
            onDismiss = {
                inputModalBottomSheetState = null
                inputSetId = null
            },
            dismissAutomatically = dismissScrollWheelInputAutomatically
        )
    }

    val haptic = LocalHapticFeedback.current
    LaunchedEffect(swipeToDismissBoxState.currentValue) {
        if (swipeToDismissBoxState.currentValue != SwipeToDismissBoxValue.Settled) {
            haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        }
    }

    SwipeToDismissBox(
        state = swipeToDismissBoxState,
        onDismiss = { deleteSet(set.id) },
        backgroundContent = {
            val cornerShape = remember(i, lastIndex) {
                RoundedCornerShape(
                    topStart = CornerSize(if (i == 0) 50 else 0),
                    topEnd = CornerSize(if (i == 0) 50 else 0),
                    bottomEnd = CornerSize(if (i == lastIndex) 50 else 0),
                    bottomStart = CornerSize(if (i == lastIndex) 50 else 0),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(cornerShape)
                    .background(
                        when (swipeToDismissBoxState.dismissDirection) {
                            SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.errorContainer
                            SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                            SwipeToDismissBoxValue.Settled -> Color.Transparent
                        }
                    )
                    .padding(start = 10.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = when (swipeToDismissBoxState.dismissDirection) {
                    SwipeToDismissBoxValue.EndToStart -> Arrangement.End
                    SwipeToDismissBoxValue.Settled -> Arrangement.Start
                    SwipeToDismissBoxValue.StartToEnd -> Arrangement.Start
                }
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        val backgroundColor by animateColorAsState(
            targetValue = if (set.completed) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
            label = "animated_color_for_set_background"
        )
        val contentColor by animateColorAsState(
            targetValue = if (set.completed) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            label = "animated_color_for_set_content"
        )
        Row(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = CornerSize(if (i == 0) 45 else 0),
                        topEnd = CornerSize(if (i == 0) 45 else 0),
                        bottomEnd = CornerSize(
                            if (i == lastIndex) 45 else 0
                        ),
                        bottomStart = CornerSize(
                            if (i == lastIndex) 45 else 0
                        ),
                    )
                )
                .background(backgroundColor)
                .padding(horizontal = SetRowHorizontalPadding)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.width(SetNumberSlotWidth),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${i + 1}",
                    color = contentColor,
                )
            }

            // Reserve the previous-performance slot on every row when the spec has the
            // column, even if this set has no previous data, so load/reps/time stay
            // under their header labels.
            columns.previous?.let { weight ->
                Box(
                    modifier = Modifier.weight(weight),
                    contentAlignment = Alignment.Center,
                ) {
                    previousSet?.let { values ->
                        TextButton(
                            onClick = { applyPreviousSet(set.id) }
                        ) {
                            val (reps, load, time) = values
                            val text = when (setMode) {
                                SetMode.LOAD -> "${load.formatToText()}\n* $reps"
                                SetMode.BODYWEIGHT -> "$reps"
                                SetMode.BODYWEIGHT_WITH_LOAD -> "${load.formatToText()}\n* $reps"
                                SetMode.DURATION -> Formatter.formateSecondsInMinutesAndSeconds(time)
                            }
                            Text(
                                text = text,
                                color = contentColor,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            if (setMode == SetMode.DURATION) {
                Box(
                    modifier = Modifier.weight(columns.value),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                    if (workout) {

                        IconButton(
                            enabled = (isStopwatchRunning || isThisSetStopwatchRunning)
                                    && !set.completed,
                            colors = IconButtonDefaults.iconButtonColors(
                                contentColor = contentColor
                            ),
                            onClick = {
                                val newId = if (isThisSetStopwatchRunning) null else set.id
                                updateIdSetWithRunningStopwatch(newId)
                            }
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (isThisSetStopwatchRunning)
                                        R.drawable.ic_pause else R.drawable.ic_play_arrow
                                ),
                                contentDescription = if (isThisSetStopwatchRunning)
                                    stringResource(R.string.resume) else
                                    stringResource(R.string.pause)
                            )
                        }
                    }
                    //Time
                        // fill = false: take only the width the field needs (up to its max),
                        // but never more than the cell leaves after the play/pause button, so
                        // the pair fits the weighted cell instead of overflowing it.
                        Box(
                            modifier = Modifier.weight(1f, fill = false),
                            contentAlignment = Alignment.Center,
                        ) {
                        OutlinedTextField(
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.widthIn(max = ValueFieldMaxWidth),
                            state = timeTextFieldState,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            inputTransformation = TimeInputTransformation(),
                            outputTransformation = TimeOutputTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent,
                                focusedTextColor = contentColor,
                                unfocusedTextColor = contentColor,
                            ),
                            readOnly = useScrollWheelForInput,
                            contentPadding = OutlinedTextFieldDefaults.contentPaddingWithoutLabel(
                                start = 8.dp,
                                end = 8.dp,
                            )
                        )
                        if (useScrollWheelForInput) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(MaterialTheme.shapes.extraLarge)
                                    .clickable {
                                        set.elapsedTime.seconds.toComponents { _, minutes, seconds, _ ->
                                            inputModalBottomSheetState =
                                                InputModalBottomSheetState.MinutesSeconds(
                                                    minutes = minutes,
                                                    seconds = seconds
                                                )
                                        }
                                        inputSetId = set.id
                                    }
                            ) { }
                        }
                    }
                    }
                }
            } else {
                if (setMode == SetMode.LOAD || setMode == SetMode.BODYWEIGHT_WITH_LOAD) {
                    //Weight
                    Box(
                        modifier = Modifier.weight(columns.load ?: 1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box {
                            OutlinedTextField(
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.widthIn(max = LoadFieldMaxWidth),
                                state = weightTextFieldState,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    textAlign = TextAlign.Center
                                ),
                                lineLimits = TextFieldLineLimits.SingleLine,
                                inputTransformation = WeightInputTransformation(),
                                outputTransformation = WeightOutputTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedBorderColor = Color.Transparent,
                                    disabledBorderColor = Color.Transparent,
                                    focusedTextColor = contentColor,
                                    unfocusedTextColor = contentColor,
                                ),
                                readOnly = useScrollWheelForInput,
                                contentPadding =
                                    OutlinedTextFieldDefaults.contentPaddingWithoutLabel(
                                        start = 8.dp,
                                        end = 8.dp,
                                    )
                            )
                            if (useScrollWheelForInput) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(MaterialTheme.shapes.extraLarge)
                                        .clickable {
                                            val value = set.load.doubleValue(unitSystem)
                                            inputModalBottomSheetState =
                                                InputModalBottomSheetState.Weight.create(
                                                    integerWeight = value.toInt(),
                                                    decimalWeight = value.getDecimalDigitsAsInteger()
                                                )
                                            inputSetId = set.id
                                        }
                                ) { }
                            }
                        }
                    }
                }
                //Reps
                Box(
                    modifier = Modifier.weight(columns.value),
                    contentAlignment = Alignment.Center,
                ) {
                    Box {
                        OutlinedTextField(
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.widthIn(max = ValueFieldMaxWidth),
                            state = repTextFieldState,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                textAlign = TextAlign.Center
                            ),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            inputTransformation = NumericInputTransformation(maxDecimalDigits = 0),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent,
                                focusedTextColor = contentColor,
                                unfocusedTextColor = contentColor,
                            ),
                            readOnly = useScrollWheelForInput,
                            contentPadding =
                                OutlinedTextFieldDefaults.contentPaddingWithoutLabel(
                                    start = 8.dp,
                                    end = 8.dp,
                                )
                        )
                        if (useScrollWheelForInput) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(MaterialTheme.shapes.extraLarge)
                                    .clickable {
                                        inputModalBottomSheetState =
                                            InputModalBottomSheetState.Reps(
                                                reps = (repTextFieldState.text.toString()
                                                    .toIntOrNull()
                                                    ?: set.reps)
                                            )
                                        inputSetId = set.id
                                    }
                            ) { }
                        }
                    }
                }
            }

            if (workout) {
                Box(
                    modifier = Modifier.width(SetTrailingSlotWidth),
                    contentAlignment = Alignment.Center,
                ) {
                    Checkbox(
                        checked = set.completed,
                        onCheckedChange = { checked ->
                            if (isThisSetStopwatchRunning) {
                                updateIdSetWithRunningStopwatch(null)
                            }
                            updateSetCompleted(checked, set.id)
                        }
                    )
                }
            }
        }
    }

}


@Preview(wallpaper = Wallpapers.RED_DOMINATED_EXAMPLE)
@Composable
private fun ExerciseCardPreview() {
    val currentIdSetWithRunningSet = remember { mutableStateOf<Long?>(null) }

    val e = remember {
        mutableStateOf(
            UiExerciseWithSets(
                exercise = UiExercise(
                    notes = "This is a note!",
                    restTime = 90,
                    setMode = SetMode.LOAD
                ),
                sets = persistentListOf(UiSet(completed = true), UiSet(elapsedTime = 100)),
                exerciseDC = UiExerciseDC(
                    name = "Exercise name",
                    images = persistentListOf("3_4_Sit-Up/0.jpg"),
                    equipment = Equipment.BARBELL
                )
            )
        )
    }

    val previousPerformances = e.value.sets.map { _ ->
        when (e.value.exercise.setMode) {
            SetMode.BODYWEIGHT -> PreviousPerformanceSet(reps = 10)
            SetMode.DURATION -> PreviousPerformanceSet(time = 124)
            SetMode.BODYWEIGHT_WITH_LOAD -> PreviousPerformanceSet(
                reps = 10,
                load = Weight.kilograms(12.0)
            )

            SetMode.LOAD -> PreviousPerformanceSet(reps = 10, load = Weight.kilograms(12.0))
        }
    }

    LibreFitTheme(dynamicColor = true, themeMode = ThemeMode.DARK) {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                ExerciseCard(
                    animatedVisibilityScope = this,
                    exerciseWithSets = e.value,
                    previousPerformances = previousPerformances,
                    addSet = {
                        val newSets = e.value.sets.toMutableList() + UiSet()
                        e.value = e.value.copy(sets = newSets.toImmutableList())
                    },
                    onDetail = { _, _ -> },
                    onDelete = {},
                    deleteSet = { id ->
                        e.value = e.value.copy(sets = e.value.sets.filter { it.id != id }
                            .toImmutableList())
                        if (id == currentIdSetWithRunningSet.value) currentIdSetWithRunningSet.value =
                            null
                    },
                    showInfo = {},
                    idSetWithRunningStopwatch = currentIdSetWithRunningSet.value,
                    updateIdSetWithRunningStopwatch = { currentIdSetWithRunningSet.value = it },
                    workout = true,
                    useScrollWheelForInput = false,
                    dismissScrollWheelInputAutomatically = false,
                    showExercisesImages = false,
                    defaultBarWeight = null,
                    updateExerciseNotes = { notes, _ ->
                        e.value = e.value.copy(exercise = e.value.exercise.copy(notes = notes))
                    },
                    updateExerciseRestTime = { restTime, _ ->
                        e.value =
                            e.value.copy(exercise = e.value.exercise.copy(restTime = restTime))
                    },
                    updateExerciseSetMode = { setMode, _ ->
                        e.value = e.value.copy(exercise = e.value.exercise.copy(setMode = setMode))
                    },
                    updateSetTime = { time, id ->
                        e.value = e.value.copy(
                            sets = e.value.sets.map {
                                if (it.id == id) it.copy(elapsedTime = time) else it
                            }.toImmutableList()
                        )
                    },
                    updateSetReps = { reps, id ->
                        e.value = e.value.copy(
                            sets = e.value.sets.map {
                                if (it.id == id) it.copy(reps = reps) else it
                            }.toImmutableList()
                        )
                    },
                    updateSetLoad = { load, id ->
                        e.value = e.value.copy(
                            sets = e.value.sets.map {
                                if (it.id == id) it.copy(load = load) else it
                            }.toImmutableList()
                        )
                    },
                    updateSetCompleted = { completed, id ->
                        e.value = e.value.copy(
                            sets = e.value.sets.map {
                                if (it.id == id) it.copy(completed = completed) else it
                            }.toImmutableList()
                        )
                    },
                    applyPreviousSetPerformance = { id ->
                        val index = e.value.sets.indexOfFirst { it.id == id }
                        previousPerformances.getOrNull(index)?.let { p ->
                            e.value = e.value.copy(
                                sets = e.value.sets.map { set ->
                                    if (set.id == id) {
                                        when (e.value.exercise.setMode) {
                                            SetMode.BODYWEIGHT -> set.copy(reps = p.reps)
                                            SetMode.LOAD -> set.copy(load = p.load)
                                            SetMode.DURATION -> set.copy(elapsedTime = p.time)
                                            SetMode.BODYWEIGHT_WITH_LOAD -> set.copy(
                                                load = p.load,
                                                reps = p.reps
                                            )
                                        }
                                    } else set
                                }.toImmutableList()
                            )
                        }
                    },
                    onReorderRequest = {},
                    saveDefaultBarWeight = {},
                )
            }
        }
    }
}

@Composable
private fun ExerciseCardStaticPreview(
    setMode: SetMode,
    previousPerformances: List<PreviousPerformanceSet>?,
    workout: Boolean = true,
    dragged: Boolean = false,
) {
    val exerciseWithSets = UiExerciseWithSets(
        exercise = UiExercise(
            notes = "",
            restTime = 90,
            setMode = setMode
        ),
        sets = persistentListOf(UiSet(), UiSet(elapsedTime = 100)),
        exerciseDC = UiExerciseDC(
            name = "Exercise name",
            images = persistentListOf("3_4_Sit-Up/0.jpg"),
            equipment = Equipment.BARBELL
        )
    )
    val dragInteractionSource = remember { MutableInteractionSource() }
    if (dragged) {
        LaunchedEffect(dragInteractionSource) {
            dragInteractionSource.emit(DragInteraction.Start())
        }
    }
    LibreFitTheme(dynamicColor = true, themeMode = ThemeMode.DARK) {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                ExerciseCard(
                    animatedVisibilityScope = this,
                    exerciseWithSets = exerciseWithSets,
                    previousPerformances = previousPerformances,
                    workout = workout,
                    interactionSource = if (dragged) dragInteractionSource else null,
                    useScrollWheelForInput = false,
                    dismissScrollWheelInputAutomatically = false,
                    showExercisesImages = false,
                    defaultBarWeight = null,
                    addSet = {},
                    onDetail = { _, _ -> },
                    onDelete = {},
                    onReorderRequest = {},
                    deleteSet = {},
                    updateExerciseNotes = { _, _ -> },
                    updateExerciseRestTime = { _, _ -> },
                    updateExerciseSetMode = { _, _ -> },
                    updateSetTime = { _, _ -> },
                    updateSetReps = { _, _ -> },
                    updateSetLoad = { _, _ -> },
                    updateSetCompleted = { _, _ -> },
                    showInfo = {},
                    saveDefaultBarWeight = {},
                )
            }
        }
    }
}

@Preview(
    name = "Duration with previous (360dp)",
    widthDp = 360,
    wallpaper = Wallpapers.RED_DOMINATED_EXAMPLE
)
@Composable
private fun ExerciseCardDurationPreview() {
    ExerciseCardStaticPreview(
        setMode = SetMode.DURATION,
        previousPerformances = listOf(
            PreviousPerformanceSet(time = 124),
            PreviousPerformanceSet(time = 100)
        ),
    )
}

@Preview(
    name = "Load with ragged previous (360dp)",
    widthDp = 360,
    wallpaper = Wallpapers.RED_DOMINATED_EXAMPLE
)
@Composable
private fun ExerciseCardRaggedPreviousPreview() {
    // One previous entry for two sets: the second row must still reserve the
    // previous slot so its fields stay under the Load/Reps labels.
    ExerciseCardStaticPreview(
        setMode = SetMode.LOAD,
        previousPerformances = listOf(
            PreviousPerformanceSet(reps = 10, load = Weight.kilograms(12.0))
        ),
    )
}

@Preview(
    name = "Load with empty previous (360dp)",
    widthDp = 360,
    wallpaper = Wallpapers.RED_DOMINATED_EXAMPLE
)
@Composable
private fun ExerciseCardEmptyPreviousPreview() {
    ExerciseCardStaticPreview(
        setMode = SetMode.LOAD,
        previousPerformances = emptyList(),
    )
}

@Preview(
    name = "Load without previous (360dp)",
    widthDp = 360,
    wallpaper = Wallpapers.RED_DOMINATED_EXAMPLE
)
@Composable
private fun ExerciseCardNoPreviousPreview() {
    ExerciseCardStaticPreview(
        setMode = SetMode.LOAD,
        previousPerformances = null,
    )
}

@Preview(
    name = "Load dragged elevation (360dp)",
    widthDp = 360,
    wallpaper = Wallpapers.RED_DOMINATED_EXAMPLE
)
@Composable
private fun ExerciseCardDraggedPreview() {
    // Emits DragInteraction.Start into the card's interactionSource so the
    // preview renders the Material 3 dragged elevation (8.dp).
    ExerciseCardStaticPreview(
        setMode = SetMode.LOAD,
        previousPerformances = null,
        dragged = true,
    )
}