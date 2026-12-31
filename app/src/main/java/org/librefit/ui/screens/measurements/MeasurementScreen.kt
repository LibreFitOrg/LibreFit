/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.measurements

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.librefit.R
import org.librefit.db.entity.Measurement
import org.librefit.enums.MeasurementCardState
import org.librefit.enums.chart.MeasurementChart
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.enums.userPreferences.UnitSystem
import org.librefit.models.Weight
import org.librefit.nav.LocalUnitSystem
import org.librefit.ui.components.HeadlineText
import org.librefit.ui.components.LibreFitButton
import org.librefit.ui.components.LibreFitLazyColumn
import org.librefit.ui.components.LibreFitScaffold
import org.librefit.ui.components.animations.EmptyLottie
import org.librefit.ui.components.charts.LibreFitCartesianChart
import org.librefit.ui.components.charts.Point
import org.librefit.ui.components.dialogs.ConfirmDialog
import org.librefit.ui.components.modalBottomSheets.InputModalBottomSheet
import org.librefit.ui.models.InputModalBottomSheetState
import org.librefit.ui.models.autoUnitSuffix
import org.librefit.ui.models.doubleValue
import org.librefit.ui.models.formatToText
import org.librefit.ui.theme.LibreFitTheme
import org.librefit.util.Formatter
import org.librefit.util.Formatter.formatDetails
import org.librefit.util.Formatter.getDecimalDigitsAsInteger
import org.librefit.util.textFieldTransformations.NumericInputTransformation
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.round
import kotlin.random.Random


@Composable
fun MeasurementScreen(
    viewModel: MeasurementScreenViewModel = koinViewModel(),
    navigateBack: () -> Unit
) {
    val unitSystem = LocalUnitSystem.current

    val measurements by viewModel.measurements.collectAsStateWithLifecycle()

    val points by viewModel.points.collectAsStateWithLifecycle()

    val measurementChart by viewModel.measurementChart.collectAsStateWithLifecycle()

    val bodyWeight by viewModel.bodyWeight.collectAsStateWithLifecycle()

    val leanMass by viewModel.leanMass.collectAsStateWithLifecycle()

    val fatMass by viewModel.fatMass.collectAsStateWithLifecycle()

    val notes by viewModel.notes.collectAsStateWithLifecycle()

    val measurementCardState by viewModel.measurementCardState.collectAsStateWithLifecycle()

    val date by viewModel.date.collectAsStateWithLifecycle()

    val useScrollWheelForInput by viewModel.useScrollWheelForInput.collectAsStateWithLifecycle()

    val dismissScrollWheelInputAutomatically by viewModel.dismissScrollWheelInputAutomatically.collectAsStateWithLifecycle()


    var infoModalBottomSheetState by remember { mutableStateOf<InputModalBottomSheetState?>(null) }

    infoModalBottomSheetState?.let {
        InputModalBottomSheet(
            state = it,
            onValueChange = { newState ->
                if (newState is InputModalBottomSheetState.Weight) {
                    infoModalBottomSheetState = newState
                    viewModel.updateBodyweight("${newState.totalWeight}")
                }
            },
            onDismiss = {
                infoModalBottomSheetState = null
            },
            dismissAutomatically = dismissScrollWheelInputAutomatically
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
                        viewModel.updateDate(
                            newValue = LocalDateTime.ofInstant(
                                Instant.ofEpochMilli(
                                    datePickerState.selectedDateMillis ?: System.currentTimeMillis()
                                ),
                                ZoneId.systemDefault()
                            )
                        )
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

    val idMeasurementToDelete = remember { mutableStateOf<Long?>(null) }

    idMeasurementToDelete.value?.let {
        ConfirmDialog(
            title = stringResource(R.string.delete_measurement_question),
            text = stringResource(R.string.delete_measurement_text),
            confirmText = stringResource(R.string.delete),
            onConfirm = {
                viewModel.deleteMeasurementById(it)
                idMeasurementToDelete.value = null
            },
            onDismiss = {
                idMeasurementToDelete.value = null
            }
        )
    }

    MeasurementScreenContent(
        measurements = measurements,
        listChartData = points,
        date = date,
        measurementCardState = measurementCardState,
        bodyWeight = bodyWeight,
        fatMass = fatMass?.toString() ?: "",
        leanMass = leanMass?.toString() ?: "",
        notes = notes,
        useScrollWheelForInput = useScrollWheelForInput,
        measurementChart = measurementChart,
        updateBodyweight = viewModel::updateBodyweight,
        updateFatMass = viewModel::updateFatMass,
        updateLeanMass = viewModel::updateLeanMass,
        updateNotes = viewModel::updateNotes,
        showDatePickerDialog = { showDatePickerDialog.value = true },
        showConfirmDialog = {
            idMeasurementToDelete.value = it
        },
        updateIdMeasurement = viewModel::updateIdMeasurement,
        upsertMeasurement = viewModel::upsertMeasurementToDB,
        updateChartMode = viewModel::updateMeasurementChart,
        updateMeasurementCardState = viewModel::updateMeasurementCardState,
        navigateBack = navigateBack,
        onInputModalBottomSheetRequest = {
            val value = bodyWeight?.doubleValue(unitSystem) ?: 0.0

            infoModalBottomSheetState = InputModalBottomSheetState.Weight.create(
                integerWeight = value.toInt(),
                decimalWeight = value.getDecimalDigitsAsInteger()
            )
        }
    )
}

@Composable
private fun MeasurementScreenContent(
    measurements: List<Measurement>,
    listChartData: List<Point>,
    bodyWeight: Weight?,
    fatMass: String,
    leanMass: String,
    notes: String,
    date: LocalDateTime,
    measurementChart: MeasurementChart,
    measurementCardState: MeasurementCardState,
    useScrollWheelForInput: Boolean,
    updateBodyweight: (String) -> Unit,
    updateLeanMass: (String) -> Unit,
    updateFatMass: (String) -> Unit,
    updateNotes: (String) -> Unit,
    showDatePickerDialog: () -> Unit,
    showConfirmDialog: (Long) -> Unit,
    updateIdMeasurement: (Long) -> Unit,
    upsertMeasurement: () -> Unit,
    updateMeasurementCardState: (MeasurementCardState) -> Unit,
    updateChartMode: (MeasurementChart) -> Unit,
    navigateBack: () -> Unit,
    onInputModalBottomSheetRequest: () -> Unit
) {
    val unitSystem = LocalUnitSystem.current

    val focusManager = LocalFocusManager.current

    val focusRequester = remember { FocusRequester() }
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val bodyweightTextFieldState = rememberTextFieldState(
        initialText = bodyWeight?.doubleValue(unitSystem)?.toString() ?: ""
    )
    // Only overwrite when the external value parses differently from the buffer, so self-writes
    // (from typing, e.g. "72.") never reformat the field mid-edit.
    LaunchedEffect(bodyWeight, unitSystem) {
        val external = bodyWeight?.doubleValue(unitSystem)
        val current = Formatter.parseDoubleFromString(bodyweightTextFieldState.text.toString())
        if (external != current) {
            bodyweightTextFieldState.setTextAndPlaceCursorAtEnd(external?.toString() ?: "")
        }
    }
    val currentBodyweight by rememberUpdatedState(bodyWeight)
    LaunchedEffect(bodyweightTextFieldState) {
        snapshotFlow { bodyweightTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collectLatest { text ->
                val parsed = Formatter.parseDoubleFromString(text)?.let { value ->
                    when (unitSystem) {
                        UnitSystem.METRIC -> Weight.kilograms(value)
                        UnitSystem.IMPERIAL -> Weight.pounds(value)
                    }
                }
                if (parsed != currentBodyweight) {
                    updateBodyweight(text)
                }
            }
    }

    val fatMassTextFieldState = rememberTextFieldState(initialText = fatMass)
    // Only overwrite when the external value parses differently from the buffer.
    LaunchedEffect(fatMass) {
        val external = Formatter.parseIntegerFromString(fatMass)
        val current = Formatter.parseIntegerFromString(fatMassTextFieldState.text.toString())
        if (external != current) {
            fatMassTextFieldState.setTextAndPlaceCursorAtEnd(fatMass)
        }
    }
    val currentFatMass by rememberUpdatedState(fatMass)
    LaunchedEffect(fatMassTextFieldState) {
        snapshotFlow { fatMassTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collectLatest { text ->
                if (text != currentFatMass) {
                    updateFatMass(text)
                }
            }
    }

    val leanMassTextFieldState = rememberTextFieldState(initialText = leanMass)
    // Only overwrite when the external value parses differently from the buffer.
    LaunchedEffect(leanMass) {
        val external = Formatter.parseIntegerFromString(leanMass)
        val current = Formatter.parseIntegerFromString(leanMassTextFieldState.text.toString())
        if (external != current) {
            leanMassTextFieldState.setTextAndPlaceCursorAtEnd(leanMass)
        }
    }
    val currentLeanMass by rememberUpdatedState(leanMass)
    LaunchedEffect(leanMassTextFieldState) {
        snapshotFlow { leanMassTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collectLatest { text ->
                if (text != currentLeanMass) {
                    updateLeanMass(text)
                }
            }
    }

    val notesTextFieldState = rememberTextFieldState(initialText = notes)
    // External writes (async load of the edited measurement) must reach the buffer;
    // compare against the current text so self-writes from typing never move the cursor.
    LaunchedEffect(notes) {
        if (notesTextFieldState.text.toString() != notes) {
            notesTextFieldState.setTextAndPlaceCursorAtEnd(notes)
        }
    }
    val currentNotes by rememberUpdatedState(notes)
    LaunchedEffect(notesTextFieldState) {
        snapshotFlow { notesTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collectLatest { text ->
                if (text != currentNotes) {
                    updateNotes(text)
                }
            }
    }

    val dateText = Formatter.getShortDateFromLocalDate(date)
    val dateTextFieldState = rememberTextFieldState(initialText = dateText)
    LaunchedEffect(dateText) {
        if (dateTextFieldState.text.toString() != dateText) {
            dateTextFieldState.setTextAndPlaceCursorAtEnd(dateText)
        }
    }

    LibreFitScaffold(
        title = AnnotatedString(stringResource(R.string.measurements)),
        navigateBack = navigateBack
    ) { innerPadding ->
        LibreFitLazyColumn(innerPadding = innerPadding, lazyListState = lazyListState) {
            item {
                LibreFitCartesianChart(
                    decimalCount = when (measurementChart) {
                        MeasurementChart.BODY_WEIGHT -> 0
                        else -> 2
                    },
                    suffix = when (measurementChart) {
                        MeasurementChart.BODY_WEIGHT -> autoUnitSuffix()
                        MeasurementChart.FAT_MASS -> "%"
                        MeasurementChart.LEAN_MASS ->  "%"
                    },
                    points = listChartData,
                    chartModes = MeasurementChart.entries,
                    chartMode = measurementChart,
                    updateChartMode = updateChartMode
                )
            }

            // Add/edit measurement card
            item {
                var isExpanded by rememberSaveable { mutableStateOf(false) }

                OutlinedCard(
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(
                                    if (measurementCardState == MeasurementCardState.NEW)
                                        R.string.new_measurement else R.string.edit_measurement
                                ),
                                style = MaterialTheme.typography.headlineSmallEmphasized
                            )

                            IconButton(
                                onClick = {
                                    isExpanded = !isExpanded
                                }
                            ) {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded)
                            }
                        }

                        Row {
                            Box(Modifier.weight(1f)) {
                                OutlinedTextField(
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier.focusRequester(focusRequester),
                                    state = bodyweightTextFieldState,
                                    label = { Text(text = stringResource(R.string.body_weight)) },
                                    suffix = {
                                        Text(
                                            autoUnitSuffix()
                                        )
                                    },
                                    isError = bodyweightTextFieldState.text.isBlank(),
                                    lineLimits = TextFieldLineLimits.SingleLine,
                                    inputTransformation = NumericInputTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        showKeyboardOnFocus = true
                                    ),
                                )
                                if (useScrollWheelForInput) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .padding(top = 7.dp) // Thin offset to match inner shape
                                            .clip(MaterialTheme.shapes.largeIncreased)
                                            .clickable { onInputModalBottomSheetRequest() }
                                    ) { }
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            OutlinedTextField(
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.weight(1f),
                                state = dateTextFieldState,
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
                        AnimatedVisibility(visible = isExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row {
                                    OutlinedTextField(
                                        shape = MaterialTheme.shapes.large,
                                        modifier = Modifier.weight(1f),
                                        state = fatMassTextFieldState,
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    // Collector propagates the cleared text to the ViewModel.
                                                    fatMassTextFieldState.clearText()
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_cancel),
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(R.string.fat_mass),
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        suffix = { Text("%") },
                                        lineLimits = TextFieldLineLimits.SingleLine,
                                        inputTransformation = NumericInputTransformation(
                                            maxDecimalDigits = 0
                                        ),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number
                                        ),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    OutlinedTextField(
                                        shape = MaterialTheme.shapes.large,
                                        modifier = Modifier.weight(1f),
                                        state = leanMassTextFieldState,
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    // Collector propagates the cleared text to the ViewModel.
                                                    leanMassTextFieldState.clearText()
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_cancel),
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        label = { Text(stringResource(R.string.lean_mass)) },
                                        suffix = { Text("%") },
                                        lineLimits = TextFieldLineLimits.SingleLine,
                                        inputTransformation = NumericInputTransformation(
                                            maxDecimalDigits = 0
                                        ),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number
                                        ),
                                    )
                                }

                                OutlinedTextField(
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier.fillMaxWidth(),
                                    state = notesTextFieldState,
                                    label = { Text(stringResource(R.string.notes)) },
                                )
                            }
                        }

                        Row {
                            LibreFitButton(
                                modifier = Modifier.weight(1f),
                                text = stringResource(
                                    if (measurementCardState == MeasurementCardState.NEW)
                                        R.string.add else R.string.save
                                ),
                                icon = painterResource(
                                    if (measurementCardState == MeasurementCardState.NEW)
                                        R.drawable.ic_add else R.drawable.ic_edit
                                ),
                                enabled = bodyweightTextFieldState.text.isNotBlank() && bodyweightTextFieldState.text.toString()
                                    .toDoubleOrNull() != null && bodyweightTextFieldState.text.toString()
                                    .toDoubleOrNull() != 0.0
                            ) {
                                upsertMeasurement()

                                focusManager.clearFocus()
                            }
                            AnimatedVisibility(measurementCardState == MeasurementCardState.EDIT) {
                                IconButton(
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        updateIdMeasurement(0)
                                        updateMeasurementCardState(MeasurementCardState.NEW)
                                        focusManager.clearFocus()
                                    }
                                ) {
                                    Icon(painterResource(R.drawable.ic_cancel), null)
                                }
                            }
                        }
                    }
                }
            }


            item { HeadlineText(stringResource(R.string.past_measurement)) }

            // TODO: weekly average toggle

            if (measurements.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        EmptyLottie()
                        Text(
                            text = stringResource(R.string.nothing_to_show),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            items(measurements, key = { it.id }) { m ->
                ElevatedCard(
                    modifier = Modifier.animateItem(),
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = Formatter.getDateTimeFromLocalDateTime(m.date)
                                        .replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = m.bodyWeight.formatToText(),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val interactionSources =
                                remember { List(2) { MutableInteractionSource() } }
                            ButtonGroup(
                                overflowIndicator = {}
                            ) {
                                customItem(
                                    buttonGroupContent = {
                                        IconButton(
                                            interactionSource = interactionSources[0],
                                            modifier = Modifier.animateWidth(interactionSources[0]),
                                            shapes = IconButtonDefaults.shapes(),
                                            onClick = {
                                                updateIdMeasurement(m.id)
                                                updateMeasurementCardState(MeasurementCardState.EDIT)


                                                coroutineScope.launch {
                                                    lazyListState.animateScrollToItem(index = 1)
                                                    focusRequester.requestFocus()
                                                }
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_edit),
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    menuContent = {}
                                )
                                customItem(
                                    buttonGroupContent = {
                                        IconButton(
                                            interactionSource = interactionSources[1],
                                            modifier = Modifier.animateWidth(interactionSources[1]),
                                            shapes = IconButtonDefaults.shapes(),
                                            onClick = {
                                                showConfirmDialog(m.id)
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_delete),
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    menuContent = {}
                                )
                            }
                        }

                        if (m.muscleMassPercentage != 0 || m.bodyFatPercentage != 0) {
                            HorizontalDivider()
                        }

                        if (m.muscleMassPercentage != 0) {
                            Text(
                                formatDetails(
                                    stringResource(R.string.lean_mass),
                                    m.muscleMassPercentage.toString() + " %"
                                )
                            )
                        }
                        if (m.bodyFatPercentage != 0) {
                            Text(
                                formatDetails(
                                    stringResource(R.string.fat_mass),
                                    m.bodyFatPercentage.toString() + " %"
                                )
                            )
                        }

                        if (m.notes != "") {
                            HorizontalDivider()
                            Text(
                                formatDetails(stringResource(R.string.notes), m.notes)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun MeasurementScreenPreview() {
    val shortDate: DateTimeFormatter? = DateTimeFormatter
        .ofLocalizedDate(FormatStyle.SHORT)
        .withLocale(LocalLocale.current.platformLocale)

    // Used to generate random dates
    val from = LocalDateTime.of(2025, 1, 1, 0, 0)
    val to = LocalDateTime.of(2025, 12, 31, 23, 59)

    val fromEpochSecond = from.toEpochSecond(ZoneOffset.UTC)
    val toEpochSecond = to.toEpochSecond(ZoneOffset.UTC)


    val measurements = (0 until 10)
        .map {
            Measurement(
                id = it.toLong(),
                notes = if (Random.nextBoolean()) "This is the note of the ${it + 1}° measurement" else "",
                bodyWeight = Weight.kilograms(round(Random.nextDouble(60.0, 80.0) * 100) / 100),
                bodyFatPercentage = if (Random.nextBoolean()) Random.nextInt(10, 80) else 0,
                muscleMassPercentage = if (Random.nextBoolean()) Random.nextInt(20, 80) else 0,
                date = LocalDateTime.ofEpochSecond(
                    Random.nextLong(fromEpochSecond, toEpochSecond),
                    0,
                    ZoneOffset.UTC
                )
            )
        }
        .sortedByDescending { it.date }

    val measurementChart = MeasurementChart.entries.random()

    val idMeasurement = remember { mutableLongStateOf(0L) }

    LibreFitTheme(dynamicColor = false, themeMode = ThemeMode.DARK) {
        MeasurementScreenContent(
            measurements = measurements,
            listChartData = measurements.map {
                Point(
                    yValues = listOf(
                        when (measurementChart) {
                            MeasurementChart.BODY_WEIGHT -> it.bodyWeight.inKilograms
                            MeasurementChart.FAT_MASS -> it.bodyFatPercentage
                            MeasurementChart.LEAN_MASS -> it.muscleMassPercentage
                        }.toDouble()
                    ),
                    xValue = it.date.format(shortDate)
                )
            },
            date = LocalDateTime.now(),
            measurementChart = measurementChart,
            showDatePickerDialog = {},
            showConfirmDialog = {},
            measurementCardState = MeasurementCardState.EDIT,
            updateIdMeasurement = { idMeasurement.longValue = it },
            upsertMeasurement = {},
            updateChartMode = {},
            bodyWeight = Weight.kilograms(72.0),
            fatMass = "12",
            leanMass = "22",
            notes = "This is a note",
            updateBodyweight = {},
            updateLeanMass = {},
            updateFatMass = {},
            updateNotes = {},
            updateMeasurementCardState = {},
            navigateBack = {},
            useScrollWheelForInput = true,
            onInputModalBottomSheetRequest = {}
        )
    }
}