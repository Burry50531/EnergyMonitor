package com.example.energymonitor

import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun calculatePower_returnsCorrectValue() {
        val result = EnergyCalculator.calculatePower(
            voltage = 220.0,
            current = 5.0
        )

        assertEquals(1100.0, result, 0.001)
    }

    @Test
    fun calculatePower_withPowerFactor_returnsCorrectValue() {
        val result = EnergyCalculator.calculatePower(
            voltage = 220.0,
            current = 5.0,
            powerFactor = 0.8
        )

        assertEquals(880.0, result, 0.001)
    }

    @Test
    fun calculateEnergy_returnsCorrectValue() {
        val result = EnergyCalculator.calculateEnergy(
            power = 1000.0,
            hours = 2.0
        )

        assertEquals(2.0, result, 0.001)
    }

    @Test
    fun calculateEnergy_withFractionalValues_returnsCorrectValue() {
        val result = EnergyCalculator.calculateEnergy(
            power = 1500.0,
            hours = 1.5
        )

        assertEquals(2.25, result, 0.001)
    }

    @Test
    fun calculateCurrent_returnsCorrectValue() {
        val result = EnergyCalculator.calculateCurrent(
            power = 1100.0,
            voltage = 220.0
        )

        assertEquals(5.0, result, 0.001)
    }

    @Test
    fun calculateCurrent_withPowerFactor_returnsCorrectValue() {
        val result = EnergyCalculator.calculateCurrent(
            power = 880.0,
            voltage = 220.0,
            powerFactor = 0.8
        )

        assertEquals(5.0, result, 0.001)
    }

    @Test
    fun calculateCurrent_withZeroVoltage_returnsZero() {
        val result = EnergyCalculator.calculateCurrent(
            power = 1000.0,
            voltage = 0.0
        )

        assertEquals(0.0, result, 0.001)
    }

    @Test
    fun calculateCurrent_withNegativeVoltage_returnsZero() {
        val result = EnergyCalculator.calculateCurrent(
            power = 1000.0,
            voltage = -220.0
        )

        assertEquals(0.0, result, 0.001)
    }

    @Test
    fun calculateCurrent_withZeroPowerFactor_returnsZero() {
        val result = EnergyCalculator.calculateCurrent(
            power = 1000.0,
            voltage = 220.0,
            powerFactor = 0.0
        )

        assertEquals(0.0, result, 0.001)
    }
}