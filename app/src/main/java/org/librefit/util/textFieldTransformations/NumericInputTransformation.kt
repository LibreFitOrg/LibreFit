/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util.textFieldTransformations

import androidx.annotation.IntRange
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.delete
import androidx.compose.runtime.Immutable
import org.librefit.util.Formatter

/**
 * Filters numeric user input using [Formatter.normalizeNumericString], replacing the
 * `onValueChange` filtering of the deprecated value-based `TextField` API.
 *
 * In integer-only mode ([maxDecimalDigits] == 0) the buffer must stay digits-only: any
 * edit introducing a decimal separator (`.` or `,`) or other non-digit is rejected
 * wholesale via [TextFieldBuffer.revertAllChanges], and input is capped at
 * [maxIntegerDigits] digits (left-truncated, matching [Formatter.normalizeNumericString]).
 * Deleting to blank is allowed. Decimal mode delegates to
 * [Formatter.normalizeNumericString] unchanged.
 *
 * @param maxIntegerDigits Takes the first [maxIntegerDigits] from the integer part starting from the left.
 * @param maxDecimalDigits Takes the first [maxDecimalDigits] from the fractional part starting from the left.
 * Use 0 for integer-only fields (reps, fat/lean mass).
 */
@Immutable
class NumericInputTransformation(
    @IntRange(0, 3) private val maxIntegerDigits: Int = 3,
    @IntRange(0, 2) private val maxDecimalDigits: Int = 2,
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        if (maxDecimalDigits == 0) {
            // Pure-Kotlin digits check (avoids android.text.TextUtils, keeping this
            // transformation unit-testable on the JVM); empty buffer passes vacuously.
            if (!asCharSequence().all { it.isDigit() }) {
                revertAllChanges()
            } else if (length > maxIntegerDigits) {
                delete(maxIntegerDigits, length)
            }
            return
        }
        replace(
            0,
            length,
            Formatter.normalizeNumericString(
                string = asCharSequence().toString(),
                maxIntegerDigits = maxIntegerDigits,
                maxDecimalDigits = maxDecimalDigits,
            ),
        )
    }
}
