package com.gerzgovz.domain.model

/** A catalog record. Prices and benchmark-like scores are not trustworthy unless provenance says so. */
data class Phone(
    val id: String,
    val brand: String,
    val model: String,
    val minPriceRub: Int?,
    val averagePriceRub: Int?,
    val batteryScore: Int?,
    val cameraScore: Int?,
    val performanceScore: Int?,
    val displayScore: Int?,
    val ramGb: Int?,
    val storageGb: Int?,
    val operatingSystem: OperatingSystem,
    val dataStatus: DataStatus = DataStatus.DEMO,
    val priceUpdatedAt: String? = null,
    val priceSource: String? = null,
    // Extended technical specifications. Null means unknown, never an inferred value.
    val chipset: String? = null,
    val displaySizeInches: Double? = null,
    val displayTechnology: String? = null,
    val resolution: String? = null,
    val refreshRateHz: Int? = null,
    val batteryMah: Int? = null,
    val wiredChargingW: Int? = null,
    val wirelessChargingW: Int? = null,
    val mainCameraMp: Double? = null,
    val telephotoCameraMp: Double? = null,
    val ipRating: String? = null,
    val weightGrams: Int? = null,
    val promisedOsUpdatesYears: Int? = null,
    val hasEsim: Boolean? = null,
    val hasMicroSd: Boolean? = null,
    val releaseYear: Int? = null,
    val specUpdatedAt: String? = null,
    val specSource: String? = null,
) {
    val name: String get() = "$brand $model"
}

enum class OperatingSystem { ANDROID, IOS }
enum class DataStatus { VERIFIED, DEMO, INCOMPLETE }

enum class Priority(val label: String, val weight: Double) {
    IGNORE("Не имеет значения", 0.0),
    NICE("Желательно", 1.0),
    HIGH("Очень важно", 2.0),
    MUST("Критически важно", 3.0),
}

data class ScoredRequirement(
    val priority: Priority,
    /** Minimum acceptable value on a 0..100 scale. */
    val target: Int,
)

data class PhoneRequirements(
    val maxBudgetRub: Int,
    val operatingSystem: OperatingSystem? = null,
    val minRamGb: Int = 0,
    val minStorageGb: Int = 0,
    val battery: ScoredRequirement,
    val camera: ScoredRequirement,
    val performance: ScoredRequirement,
    val display: ScoredRequirement,
    val minBatteryMah: Int = 0,
    val minRefreshRateHz: Int = 0,
    val minWiredChargingW: Int = 0,
    val maxWeightGrams: Int = 0,
    val minOsUpdatesYears: Int = 0,
)
