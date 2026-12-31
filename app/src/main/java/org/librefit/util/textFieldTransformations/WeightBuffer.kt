/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util.textFieldTransformations

import org.librefit.enums.userPreferences.UnitSystem
import org.librefit.models.Weight
import org.librefit.ui.models.doubleValue
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Conversions between a [Weight] and the raw fixed-point digits buffer used by the weight
 * text field (see [WeightInputTransformation] and [WeightOutputTransformation]).
 *
 * The buffer holds `value * 10^decimalDigits` as an unpadded digit string, e.g. `"11"` for
 * 0.11 and `"123456"` for 1234.56 with the default of 2 decimal digits. Append-typing edits
 * the least significant digit, so the field never reformats mid-edit.
 *
 * Values are rounded to the nearest representable digit (not truncated), matching display
 * formatting, and are never clamped: a loaded value above the typed-input cap (999.99 with
 * the default transformation parameters) round-trips faithfully instead of being silently
 * rewritten on composition. The cap is enforced only on user input by
 * [WeightInputTransformation].
 */
object WeightBuffer {

    /**
     * Converts this displayed-unit [value] to its fixed-point digits buffer, rounding to the
     * nearest last digit. Negative values are treated as zero.
     *
     * @param value The weight in the displayed unit.
     * @param decimalDigits Number of digits after the decimal point in the buffer.
     * @return The digits buffer, e.g. `"11"` for 0.11 and `"0050"` is never produced — the
     * buffer is not left-padded; padding is the output transformation's job.
     */
    fun doubleToDigitsBuffer(
        value: Double,
        decimalDigits: Int = Weight.NUMBER_OF_DECIMAL_DIGITS
    ): String {
        require(decimalDigits >= 0) { "decimalDigits must be >= 0. Actual: $decimalDigits" }
        val scaled = (value.coerceAtLeast(0.0) * 10.0.pow(decimalDigits.toDouble())).roundToLong()
        return scaled.toString()
    }

    /**
     * Parses a fixed-point digits buffer to a value in the displayed unit. Blank or
     * non-digit input parses as 0.0.
     */
    fun bufferToDouble(
        buffer: String,
        decimalDigits: Int = Weight.NUMBER_OF_DECIMAL_DIGITS
    ): Double {
        require(decimalDigits >= 0) { "decimalDigits must be >= 0. Actual: $decimalDigits" }
        val digits = buffer.toLongOrNull() ?: return 0.0
        return digits / 10.0.pow(decimalDigits.toDouble())
    }
}

/**
 * Converts this [Weight] to its fixed-point digits buffer in the given [unitSystem],
 * rounding to the nearest last digit. The load is first rounded to 2 decimal digits in the
 * displayed unit by [doubleValue], then converted without clamping, so loads above 999.99
 * keep every integer digit.
 */
fun Weight.toWeightDigitsBuffer(
    unitSystem: UnitSystem,
    decimalDigits: Int = Weight.NUMBER_OF_DECIMAL_DIGITS,
): String = WeightBuffer.doubleToDigitsBuffer(doubleValue(unitSystem), decimalDigits)

/**
 * Parses a fixed-point digits buffer (in the given [unitSystem]) back to a [Weight].
 * Blank input parses as 0.0. Values above the typed-input cap are returned as-is; only
 * [WeightInputTransformation] caps what the user can type.
 */
fun String.weightBufferToWeight(
    unitSystem: UnitSystem,
    decimalDigits: Int = Weight.NUMBER_OF_DECIMAL_DIGITS,
): Weight = Weight.auto(WeightBuffer.bufferToDouble(this, decimalDigits), unitSystem)
