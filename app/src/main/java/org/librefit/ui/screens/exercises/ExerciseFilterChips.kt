/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.librefit.R
import org.librefit.enums.exercise.Category
import org.librefit.enums.exercise.Equipment
import org.librefit.enums.exercise.ExerciseProperty
import org.librefit.enums.exercise.FilterValue
import org.librefit.enums.exercise.Force
import org.librefit.enums.exercise.Level
import org.librefit.enums.exercise.Mechanic
import org.librefit.enums.exercise.Muscle
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.ui.theme.LibreFitTheme
import org.librefit.util.Formatter.exerciseEnumToStringId

/**
 * Stateless row of single-select [FilterChip]s (M3 Chips pattern) shown under the search field.
 *
 * Each chip opens **one** [DropdownMenu] anchored to the chip itself (no nested menus).
 * Choosing a value live-applies via [onFilterChange]; "Any" resets that dimension to `null`.
 * The custom-only boolean is the 7th chip in the same [FlowRow].
 *
 * Layout follows M3 chips guidance: 8dp gaps, ≥48dp targets, wrapping to at most 2 rows
 * (compact phones) — no horizontal scrolling.
 *
 * @param filterValue The currently applied [FilterValue].
 * @param onFilterChange Receives the updated [FilterValue] on every chip/menu interaction (live-apply).
 * @param modifier Outer modifier applied by the caller.
 */
@Composable
fun ExerciseFilterChips(
    filterValue: FilterValue,
    onFilterChange: (FilterValue) -> Unit,
    modifier: Modifier = Modifier
) {
    val filtersLabel = stringResource(R.string.filters)

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .semantics { paneTitle = filtersLabel },
        horizontalArrangement = Arrangement.spacedBy(
            FilterChipDefaults.CompactHorizontalSpacing,
            Alignment.CenterHorizontally
        ),
    ) {
        ExerciseProperty.propertiesPairsByEnum.forEach { (options, enumType) ->
            val currentValue = when (enumType) {
                Level::class -> filterValue.level
                Force::class -> filterValue.force
                Mechanic::class -> filterValue.mechanic
                Muscle::class -> filterValue.muscles
                Equipment::class -> filterValue.equipment
                Category::class -> filterValue.category
                else -> null
            }

            val labelId = when (enumType) {
                Level::class -> R.string.level
                Force::class -> R.string.force
                Mechanic::class -> R.string.mechanic
                Muscle::class -> R.string.muscles
                Equipment::class -> R.string.equipment
                Category::class -> R.string.category
                else -> R.string.any
            }

            ExerciseFilterChip(
                label = stringResource(labelId),
                selectedValue = currentValue,
                options = options,
                onSelect = { selected ->
                    onFilterChange(
                        when (enumType) {
                            Force::class -> filterValue.copy(force = selected as Force?)
                            Level::class -> filterValue.copy(level = selected as Level?)
                            Mechanic::class -> filterValue.copy(mechanic = selected as Mechanic?)
                            Muscle::class -> filterValue.copy(muscles = selected as Muscle?)
                            Equipment::class -> filterValue.copy(equipment = selected as Equipment?)
                            Category::class -> filterValue.copy(category = selected as Category?)
                            else -> filterValue
                        }
                    )
                }
            )
        }

        // Custom-only boolean as the 7th toggle chip in the same row (M3: filter chips
        // are the recommended control for boolean filters; switches are for persistent settings).
        FilterChip(
            selected = filterValue.showOnlyCustomExercises,
            onClick = {
                onFilterChange(
                    filterValue.copy(
                        showOnlyCustomExercises = !filterValue.showOnlyCustomExercises
                    )
                )
            },
            label = { Text(text = stringResource(R.string.custom_only)) },
            leadingIcon = if (filterValue.showOnlyCustomExercises) {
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

/**
 * Single filter chip with its anchored single-select dropdown.
 *
 * @param label Dimension label (e.g. "Level").
 * @param selectedValue Currently selected option, or `null` for "Any".
 * @param options All selectable options including the leading `null` ("Any") entry.
 * @param onSelect Called with the chosen option (`null` = "Any") on live-apply.
 */
@Composable
private fun ExerciseFilterChip(
    label: String,
    selectedValue: ExerciseProperty?,
    options: List<ExerciseProperty?>,
    onSelect: (ExerciseProperty?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        FilterChip(
            selected = selectedValue != null,
            onClick = { expanded = !expanded },
            label = {
                Text(
                    text = if (selectedValue != null) {
                        stringResource(exerciseEnumToStringId(selectedValue))
                    } else {
                        label
                    }
                )
            },
            leadingIcon = if (selectedValue != null) {
                {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = stringResource(R.string.checkbox),
                        modifier = Modifier.size(MenuDefaults.TrailingIconSize)
                    )
                }
            } else null
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.large
        ) {
            val itemCount = options.size
            options.forEachIndexed { index, option ->
                val isSelected = option == selectedValue
                CheckableDropdownMenuItem(
                    checked = isSelected,
                    onCheckedChange = {
                        onSelect(option)
                        expanded = false
                    },
                    text = { Text(text = stringResource(exerciseEnumToStringId(option))) },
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

@Preview(widthDp = 400, heightDp = 400)
@Preview(widthDp = 900, heightDp = 500)
@Composable
private fun ExerciseFilterChipsPreview() {
    LibreFitTheme(dynamicColor = false, themeMode = ThemeMode.DARK) {
        var filterValue by remember { mutableStateOf(FilterValue()) }
        ExerciseFilterChips(
            filterValue = filterValue,
            onFilterChange = { filterValue = it },
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(widthDp = 400, heightDp = 400)
@Composable
private fun ExerciseFilterChipsActivePreview() {
    LibreFitTheme(dynamicColor = false, themeMode = ThemeMode.DARK) {
        ExerciseFilterChips(
            filterValue = FilterValue(level = Level.BEGINNER, showOnlyCustomExercises = true),
            onFilterChange = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
