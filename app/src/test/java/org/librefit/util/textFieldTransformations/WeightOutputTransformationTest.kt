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

class WeightOutputTransformationTest {

    private fun displayOf(buffer: String): String {
        val state = TextFieldState(buffer)
        lateinit var displayed: String
        state.edit {
            with(WeightOutputTransformation()) { transformOutput() }
            displayed = toString()
        }
        return displayed
    }

    @Test
    fun `pads empty and zero buffers to a single leading zero`() {
        assertEquals("0.00", displayOf(""))
        assertEquals("0.00", displayOf("0"))
    }

    @Test
    fun `pads fractional digits`() {
        assertEquals("0.05", displayOf("5"))
        assertEquals("0.11", displayOf("11"))
        assertEquals("0.50", displayOf("50"))
    }

    @Test
    fun `does not add leading zeros beyond one integer digit`() {
        assertEquals("5.00", displayOf("500"))
        assertEquals("80.50", displayOf("8050"))
        assertEquals("999.99", displayOf("99999"))
    }

    @Test
    fun `displays loads above the typed cap in full`() {
        assertEquals("1234.56", displayOf("123456"))
    }
}
