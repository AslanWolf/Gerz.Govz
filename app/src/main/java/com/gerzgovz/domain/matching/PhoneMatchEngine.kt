package com.gerzgovz.domain.matching

import com.gerzgovz.domain.model.Phone
import com.gerzgovz.domain.model.PhoneRequirements
import com.gerzgovz.domain.model.Priority
import com.gerzgovz.domain.model.ScoredRequirement

/** Deterministic, explainable ranking. Critical requirements are hard constraints. */
object PhoneMatchEngine {
    data class Match(
        val phone: Phone,
        val score: Int,
        val passedCriticalRequirements: Boolean,
        val unmetRequirements: List<String>,
        val explanations: List<String>,
        val dataCompletenessPercent: Int = completeness(phone),
    )

    fun rank(phones: List<Phone>, requirements: PhoneRequirements): List<Match> =
        phones.mapNotNull { phone -> evaluate(phone, requirements) }
            .sortedWith(
                compareByDescending<Match> { it.score }
                    .thenByDescending { it.dataCompletenessPercent }
                    .thenBy { it.phone.averagePriceRub ?: Int.MAX_VALUE }
            )

    /** Share of catalog fields that are populated. This is not a guarantee of accuracy. */
    private fun completeness(phone: Phone): Int {
        val fields = listOf(
            phone.minPriceRub, phone.averagePriceRub, phone.ramGb, phone.storageGb,
            phone.chipset, phone.displaySizeInches, phone.displayTechnology, phone.resolution,
            phone.refreshRateHz, phone.batteryMah, phone.wiredChargingW, phone.wirelessChargingW,
            phone.mainCameraMp, phone.telephotoCameraMp, phone.ipRating, phone.weightGrams,
            phone.promisedOsUpdatesYears, phone.hasEsim, phone.hasMicroSd, phone.releaseYear,
            phone.priceSource, phone.priceUpdatedAt, phone.specSource, phone.specUpdatedAt,
        )
        return (fields.count { it != null }.toDouble() / fields.size * 100).toInt()
    }

    fun evaluate(phone: Phone, requirements: PhoneRequirements): Match? {
        val price = phone.minPriceRub ?: return null
        if (price > requirements.maxBudgetRub) return null
        if (requirements.operatingSystem != null && phone.operatingSystem != requirements.operatingSystem) return null
        if ((phone.ramGb ?: -1) < requirements.minRamGb) return null
        if ((phone.storageGb ?: -1) < requirements.minStorageGb) return null
        if (requirements.minBatteryMah > 0 && (phone.batteryMah ?: -1) < requirements.minBatteryMah) return null
        if (requirements.minRefreshRateHz > 0 && (phone.refreshRateHz ?: -1) < requirements.minRefreshRateHz) return null
        if (requirements.minWiredChargingW > 0 && (phone.wiredChargingW ?: -1) < requirements.minWiredChargingW) return null
        if (requirements.maxWeightGrams > 0 && (phone.weightGrams ?: Int.MAX_VALUE) > requirements.maxWeightGrams) return null
        if (requirements.minOsUpdatesYears > 0 && (phone.promisedOsUpdatesYears ?: -1) < requirements.minOsUpdatesYears) return null

        val criteria = listOf(
            Criterion("Автономность", requirements.battery, phone.batteryScore),
            Criterion("Камера", requirements.camera, phone.cameraScore),
            Criterion("Производительность", requirements.performance, phone.performanceScore),
            Criterion("Экран", requirements.display, phone.displayScore),
        )
        val unmet = criteria.filter { it.requirement.priority == Priority.MUST && !meets(it.value, it.requirement) }
            .map { "${it.name}: требуется не менее ${it.requirement.target}/100" }
        if (unmet.isNotEmpty()) return null

        var weightedPoints = 0.0
        var totalWeight = 0.0
        val explanations = mutableListOf<String>()
        criteria.filter { it.requirement.priority != Priority.IGNORE }.forEach { criterion ->
            val weight = criterion.requirement.priority.weight
            totalWeight += weight
            val value = criterion.value
            val fit = if (value == null) 0.0 else (value.toDouble() / criterion.requirement.target.coerceAtLeast(1)).coerceAtMost(1.0)
            weightedPoints += fit * weight
            if (value == null) {
                explanations += "${criterion.name}: нет подтверждённых данных"
            } else if (value < criterion.requirement.target) {
                explanations += "${criterion.name}: ${value}/100 при цели ${criterion.requirement.target}/100"
            }
        }
        val score = if (totalWeight == 0.0) 100 else (weightedPoints / totalWeight * 100).toInt().coerceIn(0, 100)
        return Match(phone, score, true, emptyList(), explanations)
    }

    private fun meets(value: Int?, requirement: ScoredRequirement): Boolean =
        value != null && value >= requirement.target

    private data class Criterion(val name: String, val requirement: ScoredRequirement, val value: Int?)
}
