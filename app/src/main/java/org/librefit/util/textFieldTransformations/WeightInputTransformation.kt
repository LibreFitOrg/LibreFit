/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util.textFieldTransformations

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.delete
import androidx.compose.runtime.Immutable
import androidx.core.text.isDigitsOnly

/**
 * Digits-only input for the fixed-point weight buffer, modeled on [TimeInputTransformation]:
 * the raw buffer holds `maxIntegerDigits + maxDecimalDigits` right-aligned digits
 * (e.g. `0011` for 0.11), so append-typing edits the least significant digit predictably.
 * Over-cap typed input trims from the start (latest digits win); the cap applies only to
 * typing/pasting, never to a loaded value held in the buffer (see [WeightBuffer]).
 *
 * @param maxIntegerDigits Number of digits before the decimal point the user can type.
 * @param maxDecimalDigits Number of digits after the decimal point.
 */
@Immutable
class WeightInputTransformation(
    private val maxIntegerDigits: Int = 3,
    private val maxDecimalDigits: Int = 2,
) : InputTransformation {
    private val numberOfDigits = maxIntegerDigits + maxDecimalDigits

    override fun TextFieldBuffer.transformInput() {
        if (asCharSequence().isDigitsOnly()) {
            if (length > numberOfDigits) {
                delete(0, length - numberOfDigits)
            }
        } else {
            revertAllChanges()
        }
    }
}
