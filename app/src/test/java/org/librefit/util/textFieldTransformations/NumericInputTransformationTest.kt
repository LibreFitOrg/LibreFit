/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util.textFieldTransformations

import androidx.compose.foundation.text.input.TextFieldState
import kotlin.test.Test
import kotlin.test.assertEquals

class NumericInputTransformationTest {

    private fun applyTransformation(
        initial: String,
        edited: String,
        transformation: NumericInputTransformation,
    ): String {
        // The framework presents transformInput() with a buffer whose originalValue is the
        // text committed before the user edit, so revertAllChanges() restores [initial].
        // Simulate that: commit the edit as a fresh state with [initial] as the original,
        // then replace its contents before transforming.
        val state = TextFieldState(initial)
        state.edit {
            replace(0, length, edited)
            with(transformation) { transformInput() }
        }
        return state.text.toString()
    }

    private val integerOnly = NumericInputTransformation(maxDecimalDigits = 0)

    @Test
    fun `integer mode rejects decimal dot`() {
        assertEquals("12", applyTransformation("12", "12.", integerOnly))
    }

    @Test
    fun `integer mode rejects decimal comma`() {
        assertEquals("12", applyTransformation("12", "12,", integerOnly))
    }

    @Test
    fun `integer mode rejects paste containing separator`() {
        assertEquals("1", applyTransformation("1", "12,5", integerOnly))
    }

    @Test
    fun `integer mode rejects letters`() {
        assertEquals("12", applyTransformation("12", "12a", integerOnly))
    }

    @Test
    fun `integer mode accepts digits`() {
        assertEquals("125", applyTransformation("12", "125", integerOnly))
    }

    @Test
    fun `integer mode trims beyond max integer digits`() {
        assertEquals("123", applyTransformation("123", "1234", integerOnly))
    }

    @Test
    fun `integer mode allows deleting to blank`() {
        assertEquals("", applyTransformation("12", "", integerOnly))
    }

    @Test
    fun `decimal mode keeps comma as decimal separator`() {
        val decimal = NumericInputTransformation()
        assertEquals("72.", applyTransformation("72", "72,", decimal))
    }

    @Test
    fun `decimal mode strips letters and enforces caps`() {
        val decimal = NumericInputTransformation()
        assertEquals("72", applyTransformation("7", "7a2", decimal))
        assertEquals("123.45", applyTransformation("123.4", "123.456", decimal))
    }
}
