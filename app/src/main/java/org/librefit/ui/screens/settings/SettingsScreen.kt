/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel
import org.librefit.R
import org.librefit.enums.userPreferences.DialogPreference
import org.librefit.enums.userPreferences.Language
import org.librefit.enums.userPreferences.RoutineUpdateMode
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.enums.userPreferences.UnitSystem
import org.librefit.ui.components.HeadlineText
import org.librefit.ui.components.LibreFitLazyColumn
import org.librefit.ui.components.LibreFitScaffold
import org.librefit.ui.components.dialogs.ConfirmDialog
import org.librefit.ui.components.dialogs.PreferenceDialog
import org.librefit.ui.theme.LibreFitTheme
import org.librefit.util.Formatter
import kotlin.random.Random

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSupportScreen: () -> Unit,
    viewModel: SettingsScreenViewModel = koinViewModel()
) {
    val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()
    val dialogMessage by viewModel.dialogMessage.collectAsStateWithLifecycle()
    val routineUpdateMode by viewModel.routineUpdateMode.collectAsStateWithLifecycle()

    val unitSystem by viewModel.unitSystem.collectAsStateWithLifecycle()

    val selectedLanguage by viewModel.language.collectAsStateWithLifecycle()

    val selectedTheme by viewModel.themeMode.collectAsStateWithLifecycle()

    val keepWorkoutScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()

    val materialModeOn by viewModel.materialMode.collectAsStateWithLifecycle()

    val restTimerSoundOn by viewModel.restTimerSoundOn.collectAsStateWithLifecycle()

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    val currentPreference by viewModel.currentPreference.collectAsStateWithLifecycle()

    val isSupporter by viewModel.isSupporter.collectAsStateWithLifecycle()

    val isWorkoutHeaderSticky by viewModel.isWorkoutHeaderSticky.collectAsStateWithLifecycle()

    val useScrollWheelForInput by viewModel.useScrollWheelForInput.collectAsStateWithLifecycle()

    val showExercisesImages by viewModel.showExercisesImages.collectAsStateWithLifecycle()

    val dismissScrollWheelInputAutomatically by viewModel.dismissScrollWheelInputAutomatically.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri -> uri?.let(viewModel::backupExport) },
    )
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let(viewModel::backupImport) },
    )

    val importSuccessMessage = stringResource(R.string.import_data_success)
    val importFailedMessage = stringResource(R.string.import_data_failed)
    val exportSuccessMessage = stringResource(R.string.export_data_success)
    val exportFailedMessage = stringResource(R.string.export_data_failed)
    val exportFileName = stringResource(R.string.export_file_name)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                SettingsEvent.ImportSuccess -> importSuccessMessage
                SettingsEvent.ImportFailed -> importFailedMessage
                SettingsEvent.ExportSuccess -> exportSuccessMessage
                SettingsEvent.ExportFailed -> exportFailedMessage
            }
            viewModel.showDialog(message)
        }
    }

    preferences?.let {
        PreferenceDialog(
            currentPreference = currentPreference,
            preferences = it,
            updatePreference = viewModel::updateDialogPreference,
        ) {
            viewModel.updatePreferences(null)
        }

    }


    var showConfirmDialogDisplayExerciseImages by rememberSaveable { mutableStateOf(false) }


    if (showConfirmDialogDisplayExerciseImages) {
        ConfirmDialog(
            title = stringResource(R.string.show_images),
            text = stringResource(R.string.ai_images_warning),
            confirmText = stringResource(R.string.show),
            onConfirm = {
                viewModel.saveShowExercisesImages(true)

                showConfirmDialogDisplayExerciseImages = false
            },
            onDismiss = {
                showConfirmDialogDisplayExerciseImages = false
            }
        )
    }

    SettingsScreenContent(
        onNavigateBack = onNavigateBack,
        onNavigateToSupportScreen = onNavigateToSupportScreen,
        selectedTheme = selectedTheme,
        materialModeOn = materialModeOn,
        selectedLanguage = selectedLanguage,
        keepWorkoutScreenOn = keepWorkoutScreenOn,
        restTimerSoundOn = restTimerSoundOn,
        isSupporter = isSupporter,
        useScrollWheelForInput = useScrollWheelForInput,
        showExercisesImages = showExercisesImages,
        isWorkoutHeaderSticky = isWorkoutHeaderSticky,
        dismissScrollWheelInputAutomatically = dismissScrollWheelInputAutomatically,
        unitSystem = unitSystem,
        routineUpdateMode = routineUpdateMode,
        updatePreferences = viewModel::updatePreferences,
        onMaterialModeChange = viewModel::saveMaterialMode,
        onKeepWorkoutScreenOnChange = viewModel::saveWorkoutScreenOn,
        onRestTimerSoundOnChange = viewModel::saveRestTimerSoundOn,
        onIsWorkoutHeaderStickyChange = viewModel::saveIsWorkoutHeaderSticky,
        onUseScrollWheelForInputChange = viewModel::saveUseScrollWheelForInput,
        onShowExercisesImagesChange = viewModel::saveShowExercisesImages,
        showConfirmDialogShowExerciseImages = {
            showConfirmDialogDisplayExerciseImages = true
        },
        onDismissScrollWhellInputAutomaticallyChange = viewModel::saveDismissScrollWheelInputAutomatically,
        onExportClicked = {
            exportLauncher.launch(exportFileName)
        },
        onImportClicked = { importLauncher.launch(arrayOf("application/json")) },
        isImporting = isImporting,
    )

    dialogMessage?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissDialog) {
                    Text(stringResource(R.string.ok_dialog))
                }
            },
        )
    }
}


@Composable
private fun SettingsScreenContent(
    onNavigateBack: () -> Unit,
    onNavigateToSupportScreen: () -> Unit,
    selectedTheme: ThemeMode,
    materialModeOn: Boolean,
    selectedLanguage: Language,
    keepWorkoutScreenOn: Boolean,
    restTimerSoundOn: Boolean,
    isSupporter: Boolean,
    isWorkoutHeaderSticky: Boolean,
    useScrollWheelForInput: Boolean,
    showExercisesImages: Boolean?,
    dismissScrollWheelInputAutomatically: Boolean,
    unitSystem: UnitSystem,
    routineUpdateMode: RoutineUpdateMode,
    updatePreferences: (List<DialogPreference>) -> Unit,
    onMaterialModeChange: (Boolean) -> Unit,
    onKeepWorkoutScreenOnChange: (Boolean) -> Unit,
    onRestTimerSoundOnChange: (Boolean) -> Unit,
    onIsWorkoutHeaderStickyChange: (Boolean) -> Unit,
    onUseScrollWheelForInputChange: (Boolean) -> Unit,
    onShowExercisesImagesChange: (Boolean) -> Unit,
    showConfirmDialogShowExerciseImages: () -> Unit,
    onDismissScrollWhellInputAutomaticallyChange: (Boolean) -> Unit,
    onExportClicked: () -> Unit,
    onImportClicked: () -> Unit,
    isImporting: Boolean,
) {
    LibreFitScaffold(
        title = AnnotatedString(stringResource(id = R.string.settings)),
        navigateBack = onNavigateBack
    ) { innerPadding ->
        AnimatedContent(
            targetState = isImporting,
            label = "import_progress",
        ) { importing ->
            if (importing) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else LibreFitLazyColumn(innerPadding = innerPadding) {
            item { HeadlineText(text = stringResource(id = R.string.appearance)) }

            item {
                SettingItem(
                    onClick = { updatePreferences(ThemeMode.entries) },
                    icon = painterResource(R.drawable.ic_dark_mode),
                    settingName = stringResource(id = R.string.theme),
                    settingDesc = stringResource(
                        id = Formatter.preferenceToStringId(selectedTheme)
                    )
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    SettingItem(
                        onClick = {
                            if (isSupporter) {
                                onMaterialModeChange(!materialModeOn)
                            } else {
                                onNavigateToSupportScreen()
                            }
                        },
                        icon = painterResource(R.drawable.ic_material),
                        settingName = stringResource(id = R.string.material_you),
                        settingDesc = stringResource(
                            id = if (materialModeOn) R.string.dynamic_color_enabled else R.string.dynamic_color_disabled
                        ),
                        isChecked = materialModeOn
                    )
                }
            }


            item { HeadlineText(text = stringResource(id = R.string.settings_location)) }

            item {
                SettingItem(
                    onClick = { updatePreferences(Language.entries) },
                    icon = painterResource(R.drawable.ic_translate),
                    settingName = stringResource(id = R.string.language),
                    settingDesc = stringResource(
                        id = Formatter.preferenceToStringId(selectedLanguage)
                    )
                )
            }

            item {
                SettingItem(
                    onClick = { updatePreferences(UnitSystem.entries) },
                    icon = painterResource(R.drawable.ic_weight),
                    settingName = stringResource(id = R.string.unit_system),
                    settingDesc = stringResource(
                        id = Formatter.preferenceToStringId(unitSystem)
                    )
                )
            }

            item { HeadlineText(text = stringResource(id = R.string.settings_general)) }

            item {
                SettingItem(
                    onClick = { onKeepWorkoutScreenOnChange(!keepWorkoutScreenOn) },
                    icon = painterResource(R.drawable.ic_keep),
                    settingName = stringResource(id = R.string.keep_screen_on),
                    settingDesc = stringResource(
                        id = if (keepWorkoutScreenOn) R.string.screen_on_desc else R.string.screen_off_desc
                    ),
                    isChecked = keepWorkoutScreenOn
                )
            }

            item {
                SettingItem(
                    onClick = { onRestTimerSoundOnChange(!restTimerSoundOn) },
                    icon = painterResource(R.drawable.ic_notification_sound),
                    settingName = stringResource(id = R.string.rest_timer_sound),
                    settingDesc = stringResource(
                        id = if (restTimerSoundOn) R.string.rest_timer_sound_on_desc else R.string.rest_timer_sound_off_desc
                    ),
                    isChecked = restTimerSoundOn
                )
            }

            item {
                SettingItem(
                    isChecked = isWorkoutHeaderSticky,
                    onClick = { onIsWorkoutHeaderStickyChange(!isWorkoutHeaderSticky) },
                    icon = painterResource(R.drawable.ic_sticker),
                    settingDesc = stringResource(if (isWorkoutHeaderSticky) R.string.stick_status_bar_desc else R.string.not_stick_status_bar_desc),
                    settingName = stringResource(R.string.stick_status_bar)
                )
            }

            item {
                SettingItem(
                    isChecked = showExercisesImages == true,
                    onClick = {
                        if (showExercisesImages != null) {
                            onShowExercisesImagesChange(!showExercisesImages)
                        } else {
                            showConfirmDialogShowExerciseImages()
                        }
                    },
                    icon = painterResource(R.drawable.ic_image),
                    settingName = stringResource(R.string.show_images),
                    settingDesc = stringResource(if (showExercisesImages == true) R.string.show_images_desc else R.string.hide_images_desc)
                )
            }

            item {
                SettingItem(
                    onClick = { updatePreferences(RoutineUpdateMode.entries) },
                    icon = painterResource(R.drawable.ic_refresh),
                    settingName = stringResource(id = R.string.update_routine_after_workout),
                    settingDesc = stringResource(
                        id = Formatter.preferenceToStringId(routineUpdateMode)
                    )
                )
            }

            item {
                SettingItem(
                    isChecked = useScrollWheelForInput,
                    onClick = { onUseScrollWheelForInputChange(!useScrollWheelForInput) },
                    icon = painterResource(R.drawable.ic_scroll_vertical),
                    settingDesc = stringResource(if (useScrollWheelForInput) R.string.use_scroll_wheel_for_input_desc else R.string.not_use_scroll_wheel_for_input_desc),
                    settingName = stringResource(R.string.use_scroll_wheel_for_input)
                )
            }


            item {
                AnimatedVisibility(
                    visible = useScrollWheelForInput,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    SettingItem(
                        isChecked = dismissScrollWheelInputAutomatically,
                        onClick = { onDismissScrollWhellInputAutomaticallyChange(!dismissScrollWheelInputAutomatically) },
                        icon = painterResource(R.drawable.ic_bottom_panel_close),
                        settingDesc = stringResource(if (dismissScrollWheelInputAutomatically) R.string.dismiss_scroll_wheel_automatically_desc else R.string.dismiss_scroll_wheel_manually_desc),
                        settingName = stringResource(R.string.dismiss_scroll_wheel_automatically)
                    )
                }
            }

            item { HeadlineText(text = stringResource(R.string.data_management)) }

            item {
                SettingItem(
                    onClick = onExportClicked,
                    icon = painterResource(R.drawable.ic_backup),
                    settingName = stringResource(R.string.export_data),
                    settingDesc = stringResource(R.string.export_data_desc),
                )
            }

            item {
                SettingItem(
                    onClick = onImportClicked,
                    icon = painterResource(R.drawable.ic_restore),
                    settingName = stringResource(R.string.import_data),
                    settingDesc = stringResource(R.string.import_data_desc),
                )
            }
        }
    }
}
}

@Composable
private fun SettingItem(
    onClick: () -> Unit,
    icon: Painter,
    settingName: String,
    settingDesc: String,
    isChecked: Boolean? = null
) {
    val haptic = LocalHapticFeedback.current

    Button(
        modifier = Modifier.animateContentSize(),
        onClick = {
            haptic.performHapticFeedback(
                hapticFeedbackType = isChecked?.let {
                    if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                } ?: HapticFeedbackType.ContextClick
            )
            onClick()
        },
        shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = ButtonDefaults.ContentPadding
    ) {
        Row(
            modifier = Modifier
                .padding(end = 10.dp)
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier.padding(start = 5.dp, end = 20.dp)
            )
            Column {
                Text(
                    text = settingName,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = settingDesc,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        isChecked?.let {
            Switch(
                checked = it,
                onCheckedChange = null
            )
        }
    }
}


@Preview
@Composable
fun SettingsScreenPreview() {
    var materialModeOn by remember { mutableStateOf(Random.nextBoolean()) }
    var keepWorkoutScreenOn by remember { mutableStateOf(Random.nextBoolean()) }
    var restTimerSoundOn by remember { mutableStateOf(Random.nextBoolean()) }
    var isWorkoutHeaderSticky by remember { mutableStateOf(Random.nextBoolean()) }
    var dismissScrollWheelInputAutomatically by remember { mutableStateOf(Random.nextBoolean()) }
    var useScrollWheelForInput by remember { mutableStateOf(Random.nextBoolean()) }
    var displayExercisesImages by remember { mutableStateOf(Random.nextBoolean()) }

    val theme = ThemeMode.entries.random()

    LibreFitTheme(dynamicColor = materialModeOn, themeMode = theme) {
        SettingsScreenContent(
            onNavigateBack = {},
            onNavigateToSupportScreen = {},
            selectedTheme = theme,
            materialModeOn = materialModeOn,
            selectedLanguage = Language.SYSTEM,
            keepWorkoutScreenOn = keepWorkoutScreenOn,
            restTimerSoundOn = restTimerSoundOn,
            updatePreferences = {},
            isSupporter = Random.nextBoolean(),
            isWorkoutHeaderSticky = isWorkoutHeaderSticky,
            useScrollWheelForInput = useScrollWheelForInput,
            showExercisesImages = displayExercisesImages,
            dismissScrollWheelInputAutomatically = dismissScrollWheelInputAutomatically,
            unitSystem = UnitSystem.entries.random(),
            routineUpdateMode = RoutineUpdateMode.entries.random(),
            onMaterialModeChange = { materialModeOn = it },
            onKeepWorkoutScreenOnChange = { keepWorkoutScreenOn = it },
            onRestTimerSoundOnChange = { restTimerSoundOn = it },
            onIsWorkoutHeaderStickyChange = { isWorkoutHeaderSticky = it },
            onUseScrollWheelForInputChange = { useScrollWheelForInput = it },
            onShowExercisesImagesChange = { displayExercisesImages = it },
            showConfirmDialogShowExerciseImages = {},
            onDismissScrollWhellInputAutomaticallyChange = {
                dismissScrollWheelInputAutomatically = it
            },
            onExportClicked = {},
            onImportClicked = {},
            isImporting = false,
        )
    }
}
