package com.gerzgovz.data

import com.gerzgovz.domain.model.DataStatus
import com.gerzgovz.domain.model.OperatingSystem
import com.gerzgovz.domain.model.Phone
import java.time.LocalDate

/** Strict CSV import boundary. Unknown/malformed values are rejected, not silently guessed. */
object PhoneCatalogCsvImporter {
    data class Result(val phones: List<Phone>, val errors: List<String>) {
        val isSuccessful: Boolean get() = errors.isEmpty() && phones.isNotEmpty()
    }

    private val requiredHeaders = setOf("id", "brand", "model", "operating_system", "data_status")
    private val optionalHeaders = setOf(
        "min_price_rub", "average_price_rub", "battery_score", "camera_score", "performance_score",
        "display_score", "ram_gb", "storage_gb", "price_updated_at", "price_source",
        "chipset", "display_size_inches", "display_technology", "resolution", "refresh_rate_hz",
        "battery_mah", "wired_charging_w", "wireless_charging_w", "main_camera_mp", "telephoto_camera_mp",
        "ip_rating", "weight_grams", "promised_os_updates_years", "has_esim", "has_micro_sd", "release_year",
        "spec_updated_at", "spec_source"
    )

    fun parse(csv: String): Result {
        val rows = parseRows(csv)
        if (rows.isEmpty()) return Result(emptyList(), listOf("Файл пуст."))
        val headers = rows.first().map { it.trim().lowercase() }
        val duplicateHeaders = headers.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        if (duplicateHeaders.isNotEmpty()) return Result(emptyList(), listOf("Повторяются столбцы: ${duplicateHeaders.joinToString()}"))
        val missing = requiredHeaders - headers.toSet()
        if (missing.isNotEmpty()) return Result(emptyList(), listOf("Не хватает обязательных столбцов: ${missing.joinToString()}"))
        val unknown = headers.toSet() - requiredHeaders - optionalHeaders
        if (unknown.isNotEmpty()) return Result(emptyList(), listOf("Неизвестные столбцы: ${unknown.joinToString()}"))

        val indexes = headers.withIndex().associate { it.value to it.index }
        val phones = mutableListOf<Phone>()
        val errors = mutableListOf<String>()
        rows.drop(1).forEachIndexed { index, row ->
            val line = index + 2
            if (row.all { it.isBlank() }) return@forEachIndexed
            if (row.size != headers.size) {
                errors += "Строка $line: количество полей (${row.size}) не совпадает с количеством столбцов (${headers.size})"
                return@forEachIndexed
            }
            fun value(key: String): String? = indexes[key]?.let { row.getOrNull(it)?.trim()?.takeIf(String::isNotEmpty) }
            fun int(key: String): Int? {
                val raw = value(key) ?: return null
                return raw.toIntOrNull() ?: throw IllegalArgumentException("$key: ожидалось целое число")
            }
            fun decimal(key: String): Double? {
                val raw = value(key) ?: return null
                return raw.replace(',', '.').toDoubleOrNull() ?: throw IllegalArgumentException("$key: ожидалось число")
            }
            fun bool(key: String): Boolean? = value(key)?.uppercase()?.let {
                when (it) { "TRUE", "1", "YES", "ДА" -> true; "FALSE", "0", "NO", "НЕТ" -> false
                    else -> throw IllegalArgumentException("$key: используйте TRUE/FALSE") }
            }
            try {
                val id = value("id") ?: throw IllegalArgumentException("пустой id")
                val brand = value("brand") ?: throw IllegalArgumentException("пустой brand")
                val model = value("model") ?: throw IllegalArgumentException("пустой model")
                val os = runCatching { OperatingSystem.valueOf(value("operating_system")!!.uppercase()) }
                    .getOrElse { throw IllegalArgumentException("operating_system должен быть ANDROID или IOS") }
                val status = runCatching { DataStatus.valueOf(value("data_status")!!.uppercase()) }
                    .getOrElse { throw IllegalArgumentException("data_status должен быть VERIFIED, DEMO или INCOMPLETE") }
                val minPrice = int("min_price_rub")
                val avgPrice = int("average_price_rub")
                val battery = int("battery_score")
                val camera = int("camera_score")
                val performance = int("performance_score")
                val display = int("display_score")
                val ram = int("ram_gb")
                val storage = int("storage_gb")
                val displaySize = decimal("display_size_inches")
                val mainCamera = decimal("main_camera_mp")
                val telephotoCamera = decimal("telephoto_camera_mp")
                val refreshRate = int("refresh_rate_hz")
                val batteryMah = int("battery_mah")
                val wiredCharge = int("wired_charging_w")
                val wirelessCharge = int("wireless_charging_w")
                val weight = int("weight_grams")
                val updateYears = int("promised_os_updates_years")
                val releaseYear = int("release_year")
                val esim = bool("has_esim")
                val microSd = bool("has_micro_sd")
                if (minPrice != null && minPrice <= 0 || avgPrice != null && avgPrice <= 0) throw IllegalArgumentException("цена должна быть больше нуля")
                if (minPrice != null && avgPrice != null && avgPrice < minPrice) throw IllegalArgumentException("средняя цена ниже минимальной")
                listOf("battery_score" to battery, "camera_score" to camera, "performance_score" to performance, "display_score" to display)
                    .forEach { (key, score) -> if (score != null && score !in 0..100) throw IllegalArgumentException("$key должен быть от 0 до 100") }
                if (ram != null && ram <= 0 || storage != null && storage <= 0) throw IllegalArgumentException("объём памяти должен быть больше нуля")
                if (displaySize != null && displaySize !in 3.0..10.0) throw IllegalArgumentException("display_size_inches должен быть от 3 до 10")
                if (refreshRate != null && refreshRate !in 30..360) throw IllegalArgumentException("refresh_rate_hz должен быть от 30 до 360")
                if (batteryMah != null && batteryMah !in 500..20000) throw IllegalArgumentException("battery_mah должен быть от 500 до 20000")
                if (wiredCharge != null && wiredCharge !in 1..500 || wirelessCharge != null && wirelessCharge !in 1..200) throw IllegalArgumentException("некорректная мощность зарядки")
                if (mainCamera != null && mainCamera !in 1.0..500.0 || telephotoCamera != null && telephotoCamera !in 1.0..500.0) throw IllegalArgumentException("разрешение камеры должно быть от 1 до 500 Мп")
                if (weight != null && weight !in 50..1000 || updateYears != null && updateYears !in 0..15) throw IllegalArgumentException("некорректный вес или срок обновлений")
                if (releaseYear != null && releaseYear !in 2000..2100) throw IllegalArgumentException("некорректный год выпуска")
                val source = value("price_source")
                val updated = value("price_updated_at")
                val specSource = value("spec_source")
                val specUpdated = value("spec_updated_at")
                if (status == DataStatus.VERIFIED && (minPrice != null || avgPrice != null) && (source == null || updated == null)) {
                    throw IllegalArgumentException("для проверенной цены обязательны price_source и price_updated_at")
                }
                if (status == DataStatus.VERIFIED && (minPrice != null || avgPrice != null) && !isIsoDate(updated)) {
                    throw IllegalArgumentException("price_updated_at должен быть реальной датой в формате ГГГГ-ММ-ДД")
                }
                val hasTechnicalSpecs = listOf(value("chipset"), displaySize, value("display_technology"), value("resolution"),
                    refreshRate, batteryMah, wiredCharge, wirelessCharge, mainCamera, telephotoCamera, value("ip_rating"),
                    weight, updateYears, esim, microSd, releaseYear).any { it != null }
                if (status == DataStatus.VERIFIED && hasTechnicalSpecs && (specSource == null || specUpdated == null)) {
                    throw IllegalArgumentException("для проверенных характеристик обязательны spec_source и spec_updated_at")
                }
                if (status == DataStatus.VERIFIED && hasTechnicalSpecs && !isIsoDate(specUpdated)) {
                    throw IllegalArgumentException("spec_updated_at должен быть реальной датой в формате ГГГГ-ММ-ДД")
                }
                phones += Phone(id, brand, model, minPrice, avgPrice, battery, camera, performance, display,
                    ram, storage, os, status, updated, source,
                    chipset = value("chipset"), displaySizeInches = displaySize, displayTechnology = value("display_technology"),
                    resolution = value("resolution"), refreshRateHz = refreshRate, batteryMah = batteryMah,
                    wiredChargingW = wiredCharge, wirelessChargingW = wirelessCharge,
                    mainCameraMp = mainCamera, telephotoCameraMp = telephotoCamera, ipRating = value("ip_rating"),
                    weightGrams = weight, promisedOsUpdatesYears = updateYears, hasEsim = esim,
                    hasMicroSd = microSd, releaseYear = releaseYear,
                    specUpdatedAt = specUpdated, specSource = specSource)
            } catch (e: Exception) {
                errors += "Строка $line: ${e.message ?: "некорректные данные"}"
            }
        }
        val duplicateIds = phones.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys
        if (duplicateIds.isNotEmpty()) errors += "Повторяются идентификаторы: ${duplicateIds.joinToString()}"
        return Result(if (errors.isEmpty()) phones else emptyList(), errors)
    }

    private fun isIsoDate(value: String?): Boolean = value != null && runCatching { LocalDate.parse(value) }.isSuccess

    /** Handles quoted fields, escaped quotes and commas inside quotes. */
    private fun parseRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c == '"' && quoted && i + 1 < input.length && input[i + 1] == '"' -> { cell.append('"'); i++ }
                c == '"' -> quoted = !quoted
                c == ',' && !quoted -> { row += cell.toString(); cell.clear() }
                (c == '\n' || c == '\r') && !quoted -> {
                    if (c == '\r' && i + 1 < input.length && input[i + 1] == '\n') i++
                    row += cell.toString(); cell.clear()
                    if (row.any { it.isNotBlank() }) rows += row
                    row = mutableListOf()
                }
                else -> cell.append(c)
            }
            i++
        }
        if (quoted) return emptyList()
        if (cell.isNotEmpty() || row.isNotEmpty()) { row += cell.toString(); rows += row }
        return rows
    }
}
