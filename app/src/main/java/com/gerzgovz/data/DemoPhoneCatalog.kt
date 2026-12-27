package com.gerzgovz.data

import com.gerzgovz.domain.model.DataStatus
import com.gerzgovz.domain.model.OperatingSystem
import com.gerzgovz.domain.model.Phone

/** Seed data for UI and algorithm development only; never present these values as current market facts. */
object DemoPhoneCatalog {
    val phones = listOf(
        Phone("oneplus-15", "OnePlus", "15", 69990, 79990, 96, 88, 99, 95, 16, 512, OperatingSystem.ANDROID, DataStatus.DEMO),
        Phone("samsung-s25-ultra", "Samsung", "Galaxy S25 Ultra", 89990, 104990, 82, 99, 95, 98, 12, 512, OperatingSystem.ANDROID, DataStatus.DEMO),
        Phone("pixel-10-pro", "Google", "Pixel 10 Pro", 79990, 92990, 78, 98, 88, 94, 16, 256, OperatingSystem.ANDROID, DataStatus.DEMO),
        Phone("xiaomi-15-ultra", "Xiaomi", "15 Ultra", 84990, 99990, 86, 100, 96, 97, 16, 512, OperatingSystem.ANDROID, DataStatus.DEMO),
        Phone("iphone-17-pro", "Apple", "iPhone 17 Pro", 109990, 124990, 70, 98, 97, 97, 12, 256, OperatingSystem.IOS, DataStatus.DEMO),
        Phone("nothing-phone-3", "Nothing", "Phone (3)", 54990, 64990, 84, 86, 84, 90, 12, 256, OperatingSystem.ANDROID, DataStatus.DEMO),
        Phone("galaxy-a56", "Samsung", "Galaxy A56", 27990, 32990, 82, 78, 72, 83, 8, 256, OperatingSystem.ANDROID, DataStatus.DEMO),
        Phone("redmi-note-14-pro-plus", "Xiaomi", "Redmi Note 14 Pro+", 24990, 29990, 91, 85, 76, 87, 12, 256, OperatingSystem.ANDROID, DataStatus.DEMO),
    )
}
