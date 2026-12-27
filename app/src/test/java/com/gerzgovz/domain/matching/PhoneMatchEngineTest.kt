package com.gerzgovz.domain.matching

import com.gerzgovz.data.DemoPhoneCatalog
import com.gerzgovz.domain.model.OperatingSystem
import com.gerzgovz.domain.model.PhoneRequirements
import com.gerzgovz.domain.model.Priority
import com.gerzgovz.domain.model.ScoredRequirement
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneMatchEngineTest {
    private fun requirements(
        batteryPriority: Priority = Priority.HIGH,
        batteryTarget: Int = 80,
        budget: Int = 200_000,
    ) = PhoneRequirements(
        maxBudgetRub = budget,
        operatingSystem = null,
        minRamGb = 0,
        minStorageGb = 0,
        battery = ScoredRequirement(batteryPriority, batteryTarget),
        camera = ScoredRequirement(Priority.IGNORE, 80),
        performance = ScoredRequirement(Priority.IGNORE, 80),
        display = ScoredRequirement(Priority.IGNORE, 80),
    )

    @Test fun criticalRequirementExcludesPhoneBelowTarget() {
        val result = PhoneMatchEngine.rank(DemoPhoneCatalog.phones, requirements(Priority.MUST, 90))
        assertFalse(result.any { it.phone.id == "iphone-17-pro" })
        assertTrue(result.all { (it.phone.batteryScore ?: 0) >= 90 })
    }

    @Test fun niceToHaveDoesNotExcludePhone() {
        val result = PhoneMatchEngine.rank(DemoPhoneCatalog.phones, requirements(Priority.NICE, 90))
        assertTrue(result.any { it.phone.id == "iphone-17-pro" })
    }

    @Test fun optionalHardwareLimitsExcludeModelsThatDoNotMeetThem() {
        val req = requirements().copy(minBatteryMah = 6000)
        val result = PhoneMatchEngine.rank(DemoPhoneCatalog.phones, req)
        assertTrue(result.isEmpty())
    }

    @Test fun unsetHardwareLimitsDoNotExcludeModelsWithUnknownSpecs() {
        val unknown = DemoPhoneCatalog.phones.first().copy(batteryMah = null, refreshRateHz = null)
        val req = requirements().copy(minBatteryMah = 0, minRefreshRateHz = 0)
        assertTrue(PhoneMatchEngine.evaluate(unknown, req) != null)
    }

    @Test fun maxWeightAndMinimumUpdateSupportAreApplied() {
        val phone = DemoPhoneCatalog.phones.first().copy(weightGrams = 230, promisedOsUpdatesYears = 4)
        val req = requirements().copy(maxWeightGrams = 220)
        assertTrue(PhoneMatchEngine.evaluate(phone, req) == null)
        val updateReq = requirements().copy(minOsUpdatesYears = 5)
        assertTrue(PhoneMatchEngine.evaluate(phone, updateReq) == null)
    }


    @Test fun dataCompletenessIsVisibleAndUsedOnlyAsRankingTieBreaker() {
        val base = DemoPhoneCatalog.phones.first()
        val sparse = base.copy(
            minPriceRub = 50_000, averagePriceRub = 55_000,
            chipset = null, displayTechnology = null, resolution = null,
            refreshRateHz = null, batteryMah = null, wiredChargingW = null,
            wirelessChargingW = null, mainCameraMp = null, telephotoCameraMp = null,
            ipRating = null, weightGrams = null, promisedOsUpdatesYears = null,
            hasEsim = null, hasMicroSd = null, releaseYear = null,
            priceSource = null, priceUpdatedAt = null, specSource = null, specUpdatedAt = null,
        )
        val richer = sparse.copy(
            id = "richer-record", chipset = "Example chipset", displayTechnology = "OLED",
            resolution = "1.5K", refreshRateHz = 120, batteryMah = 5000,
            wiredChargingW = 45, wirelessChargingW = 15, mainCameraMp = 50.0,
            telephotoCameraMp = 12.0, ipRating = "IP68", weightGrams = 200,
            promisedOsUpdatesYears = 5, hasEsim = true, hasMicroSd = false,
            releaseYear = 2026, priceSource = "Example price source",
            priceUpdatedAt = "2026-12-20", specSource = "Example manufacturer page",
            specUpdatedAt = "2026-12-20",
        )
        val results = PhoneMatchEngine.rank(listOf(sparse, richer), requirements())
        assertTrue(results.first().phone.id == "richer-record")
        assertTrue(results.first().score == results.last().score)
        assertTrue(results.first().dataCompletenessPercent > results.last().dataCompletenessPercent)
        assertTrue(results.all { it.dataCompletenessPercent in 0..100 })
    }

    @Test fun budgetAndOperatingSystemAreHardConstraints() {
        val req = requirements().copy(maxBudgetRub = 80_000, operatingSystem = OperatingSystem.IOS)
        val result = PhoneMatchEngine.rank(DemoPhoneCatalog.phones, req)
        assertTrue(result.isEmpty())
    }
}
