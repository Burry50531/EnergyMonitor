
package com.example.energymonitor


object EnergyCalculator {


    fun calculatePower(
        voltage: Double,
        current: Double,
        powerFactor: Double = 1.0
    ): Double {
        return voltage * current * powerFactor
    }

    fun calculateEnergy(
        power: Double,
        hours: Double
    ): Double {
        return (power * hours) / 1000.0
    }

    fun calculateCurrent(
        power: Double,
        voltage: Double,
        powerFactor: Double = 1.0
    ): Double {
        if (voltage <= 0 || powerFactor <= 0) {
            return 0.0
        }

        return power / (voltage * powerFactor)
    }
}
