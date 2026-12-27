package com.gerzgovz.data

import android.content.Context
import com.gerzgovz.domain.model.Priority

/** Small local preferences store; no account or network is required. */
data class FilterSettings(
    val budget: Int = 100_000,
    val battery: Int = 75,
    val camera: Int = 75,
    val performance: Int = 75,
    val display: Int = 75,
    val minRam: Int = 8,
    val minStorage: Int = 256,
    val batteryPriority: Priority = Priority.HIGH,
    val cameraPriority: Priority = Priority.NICE,
    val performancePriority: Priority = Priority.HIGH,
    val displayPriority: Priority = Priority.NICE,
    val os: String = "Любая",
    val minBatteryMah: Int = 0,
    val minRefreshRateHz: Int = 0,
    val minWiredChargingW: Int = 0,
    val maxWeightGrams: Int = 0,
    val minOsUpdatesYears: Int = 0,
)

object FilterSettingsStore {
    private const val PREFS = "user_filter_settings"

    fun load(context: Context): FilterSettings {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        fun priority(key: String, fallback: Priority) = runCatching {
            Priority.valueOf(p.getString(key, fallback.name) ?: fallback.name)
        }.getOrDefault(fallback)
        return FilterSettings(
            budget = p.getInt("budget", 100_000), battery = p.getInt("battery", 75),
            camera = p.getInt("camera", 75), performance = p.getInt("performance", 75),
            display = p.getInt("display", 75), minRam = p.getInt("ram", 8),
            minStorage = p.getInt("storage", 256), batteryPriority = priority("battery_priority", Priority.HIGH),
            cameraPriority = priority("camera_priority", Priority.NICE),
            performancePriority = priority("performance_priority", Priority.HIGH),
            displayPriority = priority("display_priority", Priority.NICE),
            os = p.getString("os", "Любая") ?: "Любая",
            minBatteryMah = p.getInt("min_battery_mah", 0), minRefreshRateHz = p.getInt("min_refresh_rate", 0),
            minWiredChargingW = p.getInt("min_wired_charge", 0), maxWeightGrams = p.getInt("max_weight", 0),
            minOsUpdatesYears = p.getInt("min_os_updates", 0)
        )
    }

    fun save(context: Context, settings: FilterSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("budget", settings.budget).putInt("battery", settings.battery)
            .putInt("camera", settings.camera).putInt("performance", settings.performance)
            .putInt("display", settings.display).putInt("ram", settings.minRam)
            .putInt("storage", settings.minStorage).putString("battery_priority", settings.batteryPriority.name)
            .putString("camera_priority", settings.cameraPriority.name)
            .putString("performance_priority", settings.performancePriority.name)
            .putString("display_priority", settings.displayPriority.name).putString("os", settings.os)
            .putInt("min_battery_mah", settings.minBatteryMah).putInt("min_refresh_rate", settings.minRefreshRateHz)
            .putInt("min_wired_charge", settings.minWiredChargingW).putInt("max_weight", settings.maxWeightGrams)
            .putInt("min_os_updates", settings.minOsUpdatesYears).apply()
    }
}
