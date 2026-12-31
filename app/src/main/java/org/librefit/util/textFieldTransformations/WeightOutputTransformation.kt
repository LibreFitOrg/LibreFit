/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util.textFieldTransformations

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.runtime.Immutable

/**
 * Display formatting for the fixed-point weight buffer, modeled on [TimeOutputTransformation]:
 * left-pads with `0` to one integer digit plus [maxDecimalDigits] fractional digits and inserts
 * `"."` before the last [maxDecimalDigits] digits, so buffers `"0"`, `"11"` and `"8050"` are
 * displayed as `0.00`, `0.11` and `80.50` while the underlying text stays digits-only. Only a
 * single leading zero is ever shown (`0.00`, not `000.00`).
 *
 * Buffers longer than the minimum width (loads above 999.99 with the default parameters) are
 * displayed in full: the decimal point is inserted [maxDecimalDigits] digits from the end and
 * no padding is added beyond the minimum, so a faithfully loaded large value is never truncated
 * on screen.
 *
 * @param maxIntegerDigits Kept for symmetry with [WeightInputTransformation]; display padding
 * uses a single integer digit regardless, so values below 1 always render as `0.xx`.
 * @param maxDecimalDigits Number of digits after the decimal point.
 */
@Immutable
class WeightOutputTransformation(
    @Suppress("unused") private val maxIntegerDigits: Int = 3,
    private val maxDecimalDigits: Int = 2,
) : OutputTransformation {
    // One integer digit (the leading "0" for values < 1) + the fractional digits.
    private val minDigits = maxDecimalDigits + 1

    override fun TextFieldBuffer.transformOutput() {
        if (length < minDigits) {
            insert(0, "0".repeat(minDigits - length))
        }

        insert(length - maxDecimalDigits, ".")

        placeCursorAtEnd()
    }
}
