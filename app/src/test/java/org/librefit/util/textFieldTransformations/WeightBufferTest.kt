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
import kotlin.test.Test
import kotlin.test.assertEquals

class WeightBufferTest {

    @Test
    fun `zero maps to zero buffer and back`() {
        assertEquals("0", WeightBuffer.doubleToDigitsBuffer(0.0))
        assertEquals(0.0, WeightBuffer.bufferToDouble("0"))
        assertEquals(0.0, WeightBuffer.bufferToDouble(""))
    }

    @Test
    fun `two decimal digits map to buffer and back`() {
        assertEquals("11", WeightBuffer.doubleToDigitsBuffer(0.11))
        assertEquals(0.11, WeightBuffer.bufferToDouble("11"))
        assertEquals("8050", WeightBuffer.doubleToDigitsBuffer(80.5))
        assertEquals(80.5, WeightBuffer.bufferToDouble("8050"))
    }

    @Test
    fun `cap value 99999 round-trips`() {
        assertEquals("99999", WeightBuffer.doubleToDigitsBuffer(999.99))
        assertEquals(999.99, WeightBuffer.bufferToDouble("99999"))
    }

    @Test
    fun `values above the typed cap are not clamped`() {
        assertEquals("100000", WeightBuffer.doubleToDigitsBuffer(1000.0))
        assertEquals(1000.0, WeightBuffer.bufferToDouble("100000"))

        assertEquals("123456", WeightBuffer.doubleToDigitsBuffer(1234.56))
        assertEquals(1234.56, WeightBuffer.bufferToDouble("123456"))
    }

    @Test
    fun `values with more than two decimals round to nearest instead of truncating`() {
        // 2.2046... lb (1 kg) rounds to 2.20; truncation would give the same here, so use
        // a value whose third decimal is >= 5 to distinguish rounding from flooring.
        assertEquals("220", WeightBuffer.doubleToDigitsBuffer(2.2046226218487757))
        assertEquals(2.2, WeightBuffer.bufferToDouble("220"))

        assertEquals("12346", WeightBuffer.doubleToDigitsBuffer(123.456))
        assertEquals(123.46, WeightBuffer.bufferToDouble("12346"))

        assertEquals("1", WeightBuffer.doubleToDigitsBuffer(0.005))
        assertEquals("0", WeightBuffer.doubleToDigitsBuffer(0.004))
    }

    @Test
    fun `negative values are treated as zero`() {
        assertEquals("0", WeightBuffer.doubleToDigitsBuffer(-12.34))
    }

    @Test
    fun `non-digit buffer parses as zero`() {
        assertEquals(0.0, WeightBuffer.bufferToDouble("abc"))
        assertEquals(0.0, WeightBuffer.bufferToDouble("12a"))
    }

    @Test
    fun `weight conversion round-trips in metric`() {
        val load = Weight.kilograms(1234.56)
        val buffer = load.toWeightDigitsBuffer(UnitSystem.METRIC)

        assertEquals("123456", buffer)
        assertEquals(load, buffer.weightBufferToWeight(UnitSystem.METRIC))
    }

    @Test
    fun `weight conversion round-trips large imperial load without clamping`() {
        // 1234.56 lb is above the 999.99 typed cap; it must survive buffer round-trip.
        val load = Weight.pounds(1234.56)
        val buffer = load.toWeightDigitsBuffer(UnitSystem.IMPERIAL)

        assertEquals("123456", buffer)
        assertEquals(load, buffer.weightBufferToWeight(UnitSystem.IMPERIAL))
    }

    @Test
    fun `imperial conversion of one kilogram rounds to two decimals`() {
        val load = Weight.kilograms(1.0)
        val buffer = load.toWeightDigitsBuffer(UnitSystem.IMPERIAL)

        assertEquals("220", buffer)
        assertEquals(2.2, WeightBuffer.bufferToDouble(buffer))
    }

    @Test
    fun `blank buffer writes zero weight`() {
        assertEquals(Weight.zero(), "".weightBufferToWeight(UnitSystem.METRIC))
        assertEquals(Weight.zero(), "".weightBufferToWeight(UnitSystem.IMPERIAL))
    }

    @Test
    fun `double to buffer to double is identity for representable values`() {
        val values = listOf(0.0, 0.01, 0.11, 1.0, 2.2, 80.5, 999.99, 1000.0, 1234.56, 9999.99)
        for (value in values) {
            assertEquals(
                value,
                WeightBuffer.bufferToDouble(WeightBuffer.doubleToDigitsBuffer(value)),
                "round-trip failed for $value",
            )
        }
    }

    @Test
    fun `composition write-back guard does not rewrite an unchanged load`() {
        // Mirrors the ExerciseCard collector guard: parsing the initial buffer must equal
        // the loaded value, so composition never calls updateSetLoad. Loads are chosen
        // representable at 2dp in both units (metric values, and an exact-pound value).
        val cases = listOf(
            Weight.kilograms(0.11) to UnitSystem.METRIC,
            Weight.kilograms(999.99) to UnitSystem.METRIC,
            Weight.kilograms(1234.56) to UnitSystem.METRIC,
            Weight.pounds(1234.56) to UnitSystem.IMPERIAL,
            Weight.pounds(0.11) to UnitSystem.IMPERIAL,
        )
        for ((load, unitSystem) in cases) {
            val buffer = load.toWeightDigitsBuffer(unitSystem)
            assertEquals(
                load,
                buffer.weightBufferToWeight(unitSystem),
                "composition would rewrite $load in $unitSystem via buffer $buffer",
            )
        }
    }
}
