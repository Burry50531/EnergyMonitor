package com.example.energymonitor.data

data class EnergyFacility(
    val id: Int,
    val name: String,
    val type: String,
    val address: String,
    val powerKw: Double,
    val dailyConsumptionKwh: Double,
    val isActive: Boolean,
    val latitude: Double,
    val longitude: Double
)

enum class FacilitySort {
    NAME,
    POWER,
    CONSUMPTION
}

// Демонстраційні дані для практичної роботи.
// Це не реальні показники енергетичного обладнання.
val demoEnergyFacilities = listOf(
    EnergyFacility(
        1,
        "Підстанція Центральна",
        "Підстанція",
        "Київ, центр",
        1200.0,
        18400.0,
        true,
        50.4501,
        30.5234
    ),
    EnergyFacility(
        2,
        "Сонячна станція Південна",
        "Сонячна станція",
        "Київ, Голосіївський район",
        850.0,
        9200.0,
        true,
        50.3890,
        30.5070
    ),
    EnergyFacility(
        3,
        "Вітровий вузол Північний",
        "Вітрова станція",
        "Київ, Оболонь",
        640.0,
        7100.0,
        false,
        50.5120,
        30.4980
    ),
    EnergyFacility(
        4,
        "Промислова підстанція",
        "Підстанція",
        "Київ, Дарницький район",
        1500.0,
        22100.0,
        true,
        50.4300,
        30.6120
    )
)