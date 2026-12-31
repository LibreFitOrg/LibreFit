/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.editExercise

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import org.librefit.R
import org.librefit.db.entity.ExerciseDC
import org.librefit.enums.exercise.Category
import org.librefit.enums.exercise.Equipment
import org.librefit.enums.exercise.ExerciseProperty
import org.librefit.enums.exercise.Force
import org.librefit.enums.exercise.Level
import org.librefit.enums.exercise.Mechanic
import org.librefit.enums.exercise.Muscle
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.nav.Route
import org.librefit.ui.components.LibreFitLazyColumn
import org.librefit.ui.components.LibreFitScaffold
import org.librefit.ui.components.dialogs.ConfirmDialog
import org.librefit.ui.theme.LibreFitTheme
import org.librefit.util.Formatter.exerciseEnumToStringId

@Composable
fun SharedTransitionScope.EditExerciseScreen(
    animatedVisibilityScope: AnimatedVisibilityScope,
    id: Long, // Used only for transition animation
    onNavigateBack: () -> Unit,
    onNavigateToSuccessScreen: () -> Unit,
    route: Route.EditExerciseScreen,
    viewModel: EditExerciseScreenViewModel = koinViewModel { parametersOf(route) }
) {

    val exerciseDC by viewModel.exerciseDC.collectAsStateWithLifecycle()

    val showExercisesImages by viewModel.showExercisesImages.collectAsStateWithLifecycle()

    val isCreateMode = exerciseDC.id.isBlank()

    EditExerciseScreenContent(
        stringId = if (id == 0L) "" else id.toString(),
        exerciseDcId = exerciseDC.id,
        isCreateMode = isCreateMode,
        name = exerciseDC.name,
        force = exerciseDC.force,
        level = exerciseDC.level,
        mechanic = exerciseDC.mechanic,
        equipment = exerciseDC.equipment,
        primaryMuscles = exerciseDC.primaryMuscles,
        secondaryMuscles = exerciseDC.secondaryMuscles,
        instructions = exerciseDC.instructions,
        category = exerciseDC.category,
        images = exerciseDC.images,
        showExercisesImages = showExercisesImages,
        navigateBack = onNavigateBack,
        animatedVisibilityScope = animatedVisibilityScope,
        updateValue = viewModel::updateValue,
        updatePrimaryMuscles = viewModel::updatePrimaryMuscles,
        updateSecondaryMuscles = viewModel::updateSecondaryMuscles,
        saveExercise = viewModel::saveExercise,
        updateName = viewModel::updateName,
        updateInstructions = viewModel::updateInstructions,
        navigateToSuccessScreen = onNavigateToSuccessScreen
    )
}

@Composable
private fun SharedTransitionScope.EditExerciseScreenContent(
    exerciseDcId: String,
    stringId: String,
    isCreateMode: Boolean,
    name: String,
    force: Force?,
    level: Level,
    mechanic: Mechanic?,
    equipment: Equipment?,
    primaryMuscles: List<Muscle>,
    secondaryMuscles: List<Muscle>,
    instructions: List<String>,
    images: List<String>,
    category: Category,
    showExercisesImages: Boolean?,
    animatedVisibilityScope: AnimatedVisibilityScope,
    navigateBack: () -> Unit,
    updateValue: (ExerciseProperty) -> Unit,
    updatePrimaryMuscles: (Muscle) -> Unit,
    updateSecondaryMuscles: (Muscle) -> Unit,
    updateInstructions: (String) -> Unit,
    updateName: (String) -> Unit,
    saveExercise: () -> Unit,
    navigateToSuccessScreen: () -> Unit
) {
    val showConfirmExitDialog = rememberSaveable { mutableStateOf(false) }

    if (showConfirmExitDialog.value) {
        ConfirmDialog(
            title = stringResource(R.string.discard_changes_question),
            text = stringResource(R.string.discard_changes_text),
            confirmText = stringResource(R.string.discard_dialog),
            onConfirm = {
                navigateBack()
                showConfirmExitDialog.value = false
            },
            onDismiss = {
                showConfirmExitDialog.value = false
            }
        )
    }

    BackHandler(enabled = !showConfirmExitDialog.value) {
        showConfirmExitDialog.value = true
    }

    val nameTextFieldState = rememberTextFieldState(initialText = name)
    // External writes (async load) must reach the buffer; compare against the current
    // text so self-writes from typing never move the cursor mid-edit.
    LaunchedEffect(name) {
        if (nameTextFieldState.text.toString() != name) {
            nameTextFieldState.setTextAndPlaceCursorAtEnd(name)
        }
    }
    val currentName by rememberUpdatedState(name)
    LaunchedEffect(nameTextFieldState) {
        snapshotFlow { nameTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collectLatest { text ->
                if (text != currentName) {
                    updateName(text)
                }
            }
    }

    val instructionsText = instructions.joinToString(separator = "\n") { it }
    val instructionsTextFieldState = rememberTextFieldState(
        initialText = instructionsText
    )
    LaunchedEffect(instructionsText) {
        if (instructionsTextFieldState.text.toString() != instructionsText) {
            instructionsTextFieldState.setTextAndPlaceCursorAtEnd(instructionsText)
        }
    }
    val currentInstructionsText by rememberUpdatedState(instructionsText)
    LaunchedEffect(instructionsTextFieldState) {
        snapshotFlow { instructionsTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collectLatest { text ->
                if (text != currentInstructionsText) {
                    updateInstructions(text)
                }
            }
    }

    LibreFitScaffold(
        title = AnnotatedString(text = stringResource(if (isCreateMode) R.string.create_exercise else R.string.edit_exercise)),
        navigateBack = {
            showConfirmExitDialog.value = true
        },
        actions = persistentListOf({
            saveExercise()
            navigateToSuccessScreen()
        }),
        actionsEnabled = persistentListOf(name.isNotEmpty()),
        actionsDescription = persistentListOf(stringResource(R.string.save)),
    ) { innerPadding ->
        LibreFitLazyColumn(
            innerPadding = innerPadding,
            verticalSpacing = 20.dp
        ) {
            item {
                // TODO: implement display all images (like in a horizontal pager)
                val model = remember(images) { images.firstOrNull() }
                if (showExercisesImages == true) {
                    AsyncImage(
                        model = model?.let { "file:///android_asset/${it}" },
                        fallback = painterResource(R.drawable.no_image),
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        colorFilter = if (model == null) ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant) else null,
                        modifier = Modifier
                            .sharedElement(
                                sharedContentState = rememberSharedContentState(stringId + exerciseDcId),
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.extraLarge)
                            .border(
                                0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = MaterialTheme.shapes.extraLarge
                            ),
                    )
                }
            }
            item {
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        state = nameTextFieldState,
                        placeholder = { Text(text = stringResource(R.string.name)) },
                        shape = MaterialTheme.shapes.largeIncreased,
                        modifier = Modifier.weight(1f),
                        isError = name.isEmpty()
                    )
                    EditExercisePropertyItem(
                        label = stringResource(R.string.force),
                        values = listOf(force),
                        options = Force.entries,
                        updateValue = updateValue
                    )
                }
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditExercisePropertyItem(
                        label = stringResource(R.string.level),
                        values = listOf(level),
                        options = Level.entries,
                        updateValue = updateValue
                    )
                    EditExercisePropertyItem(
                        label = stringResource(R.string.mechanic),
                        values = listOf(mechanic),
                        options = Mechanic.entries,
                        updateValue = updateValue
                    )
                }
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditExercisePropertyItem(
                        label = stringResource(R.string.primary_muscles),
                        values = primaryMuscles,
                        options = Muscle.entries,
                        updateValue = { value ->
                            (value as? Muscle)?.let {
                                updatePrimaryMuscles(it)
                            }
                        }
                    )
                    EditExercisePropertyItem(
                        label = stringResource(R.string.secondary_muscles),
                        values = secondaryMuscles,
                        options = Muscle.entries,
                        updateValue = { value ->
                            (value as? Muscle)?.let {
                                updateSecondaryMuscles(it)
                            }
                        }
                    )
                }
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditExercisePropertyItem(
                        label = stringResource(R.string.equipment),
                        values = listOf(equipment),
                        options = Equipment.entries,
                        updateValue = updateValue
                    )
                    EditExercisePropertyItem(
                        label = stringResource(R.string.category),
                        values = listOf(category),
                        options = Category.entries,
                        updateValue = updateValue
                    )
                }
            }
            item {
                OutlinedTextField(
                    state = instructionsTextFieldState,
                    placeholder = { Text(text = stringResource(R.string.instructions)) },
                    shape = MaterialTheme.shapes.largeIncreased,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RowScope.EditExercisePropertyItem(
    label: String,
    values: List<ExerciseProperty?>,
    options: List<ExerciseProperty>,
    updateValue: (ExerciseProperty) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val resources = LocalResources.current

    val valuesText = if (values.isEmpty() || values.all { it == null }) {
        ""
    } else {
        values.joinToString { value ->
            resources.getString(exerciseEnumToStringId(value))
        }
    }
    val valuesTextFieldState = rememberTextFieldState(initialText = valuesText)
    LaunchedEffect(valuesText) {
        if (valuesTextFieldState.text.toString() != valuesText) {
            valuesTextFieldState.setTextAndPlaceCursorAtEnd(valuesText)
        }
    }

    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label)
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
        ) {
            OutlinedTextField(
                shape = MaterialTheme.shapes.largeIncreased,
                readOnly = true,
                state = valuesTextFieldState,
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
                    val itemCount = options.size
                    options.forEachIndexed { index, enum ->
                        val isSelected = enum in values

                        CheckableDropdownMenuItem(
                            checked = isSelected,
                            onCheckedChange = {
                                updateValue(enum)
                                expanded = false
                            },
                            text = {
                                Text(text = stringResource(exerciseEnumToStringId(enum)))
                            },
                            // Expressive rounded shapes per item position in group
                            shapes = MenuDefaults.itemShape(index, itemCount),
                            trailingContent = if (isSelected) {
                                {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_check),
                                        contentDescription = stringResource(R.string.checkbox),
                                        modifier = Modifier.size(MenuDefaults.TrailingIconSize)
                                    )
                                }
                            } else null
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun EditExerciseScreenContentPreview() {

    val e = ExerciseDC(
        primaryMuscles = listOf(Muscle.FOREARMS, Muscle.ABDOMINALS)
    )
    LibreFitTheme(dynamicColor = false, themeMode = ThemeMode.DARK) {
        SharedTransitionLayout {
            AnimatedVisibility(true) {
                EditExerciseScreenContent(
                    stringId = "",
                    exerciseDcId = "",
                    isCreateMode = true,
                    navigateBack = {},
                    name = e.name,
                    force = e.force,
                    level = e.level,
                    mechanic = e.mechanic,
                    equipment = e.equipment,
                    primaryMuscles = e.primaryMuscles,
                    secondaryMuscles = e.secondaryMuscles,
                    instructions = e.instructions,
                    category = e.category,
                    images = e.images,
                    showExercisesImages = null,
                    animatedVisibilityScope = this,
                    saveExercise = {},
                    updatePrimaryMuscles = {},
                    updateSecondaryMuscles = {},
                    updateValue = {},
                    updateInstructions = {},
                    updateName = {},
                    navigateToSuccessScreen = {}
                )
            }
        }
    }
}