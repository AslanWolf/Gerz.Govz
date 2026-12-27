package com.gerzgovz.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.gerzgovz.domain.model.DataStatus
import com.gerzgovz.domain.model.OperatingSystem
import com.gerzgovz.domain.model.Phone

/** Local offline catalog and favorites. Seed records remain explicitly marked as demo data. */
class PhoneDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
    override fun onConfigure(db: SQLiteDatabase) { db.setForeignKeyConstraintsEnabled(true) }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE phones (
            id TEXT PRIMARY KEY NOT NULL, brand TEXT NOT NULL, model TEXT NOT NULL,
            min_price INTEGER, average_price INTEGER, battery_score INTEGER, camera_score INTEGER,
            performance_score INTEGER, display_score INTEGER, ram_gb INTEGER, storage_gb INTEGER,
            operating_system TEXT NOT NULL, data_status TEXT NOT NULL,
            price_updated_at TEXT, price_source TEXT
        )""".trimIndent())
        db.execSQL("CREATE TABLE favorites (phone_id TEXT PRIMARY KEY NOT NULL REFERENCES phones(id) ON DELETE CASCADE)")
        addExtendedColumns(db)
        addSpecificationProvenanceColumns(db)
        db.execSQL("CREATE INDEX idx_phones_brand ON phones(brand)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Additive migration: preserve the existing catalog and favorites.
        if (oldVersion < 2) addExtendedColumns(db)
        if (oldVersion < 3) addSpecificationProvenanceColumns(db)
    }

    private fun addSpecificationProvenanceColumns(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE phones ADD COLUMN spec_updated_at TEXT")
        db.execSQL("ALTER TABLE phones ADD COLUMN spec_source TEXT")
    }

    private fun addExtendedColumns(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE phones ADD COLUMN chipset TEXT")
        db.execSQL("ALTER TABLE phones ADD COLUMN display_size_inches REAL")
        db.execSQL("ALTER TABLE phones ADD COLUMN display_technology TEXT")
        db.execSQL("ALTER TABLE phones ADD COLUMN resolution TEXT")
        db.execSQL("ALTER TABLE phones ADD COLUMN refresh_rate_hz INTEGER")
        db.execSQL("ALTER TABLE phones ADD COLUMN battery_mah INTEGER")
        db.execSQL("ALTER TABLE phones ADD COLUMN wired_charging_w INTEGER")
        db.execSQL("ALTER TABLE phones ADD COLUMN wireless_charging_w INTEGER")
        db.execSQL("ALTER TABLE phones ADD COLUMN main_camera_mp REAL")
        db.execSQL("ALTER TABLE phones ADD COLUMN telephoto_camera_mp REAL")
        db.execSQL("ALTER TABLE phones ADD COLUMN ip_rating TEXT")
        db.execSQL("ALTER TABLE phones ADD COLUMN weight_grams INTEGER")
        db.execSQL("ALTER TABLE phones ADD COLUMN promised_os_updates_years INTEGER")
        db.execSQL("ALTER TABLE phones ADD COLUMN has_esim INTEGER")
        db.execSQL("ALTER TABLE phones ADD COLUMN has_micro_sd INTEGER")
        db.execSQL("ALTER TABLE phones ADD COLUMN release_year INTEGER")
    }

    fun seedIfEmpty(seed: List<Phone>) {
        val count = readableDatabase.rawQuery("SELECT COUNT(*) FROM phones", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        if (count != 0) return
        writableDatabase.beginTransaction()
        try {
            seed.forEach { upsertPhone(it) }
            writableDatabase.setTransactionSuccessful()
        } finally {
            writableDatabase.endTransaction()
        }
    }

    /** Inserts or replaces one catalog record; intended for a future verified import/update pipeline. */
    fun upsertPhone(phone: Phone) {
        val values = ContentValues().apply {
            put("id", phone.id); put("brand", phone.brand); put("model", phone.model)
            putNullable("min_price", phone.minPriceRub); putNullable("average_price", phone.averagePriceRub)
            putNullable("battery_score", phone.batteryScore); putNullable("camera_score", phone.cameraScore)
            putNullable("performance_score", phone.performanceScore); putNullable("display_score", phone.displayScore)
            putNullable("ram_gb", phone.ramGb); putNullable("storage_gb", phone.storageGb)
            put("operating_system", phone.operatingSystem.name); put("data_status", phone.dataStatus.name)
            put("price_updated_at", phone.priceUpdatedAt); put("price_source", phone.priceSource)
            put("chipset", phone.chipset); putNullable("display_size_inches", phone.displaySizeInches)
            put("display_technology", phone.displayTechnology); put("resolution", phone.resolution)
            putNullable("refresh_rate_hz", phone.refreshRateHz); putNullable("battery_mah", phone.batteryMah)
            putNullable("wired_charging_w", phone.wiredChargingW); putNullable("wireless_charging_w", phone.wirelessChargingW)
            putNullable("main_camera_mp", phone.mainCameraMp); putNullable("telephoto_camera_mp", phone.telephotoCameraMp)
            put("ip_rating", phone.ipRating); putNullable("weight_grams", phone.weightGrams)
            putNullable("promised_os_updates_years", phone.promisedOsUpdatesYears)
            putNullable("has_esim", phone.hasEsim?.let { if (it) 1 else 0 })
            putNullable("has_micro_sd", phone.hasMicroSd?.let { if (it) 1 else 0 })
            putNullable("release_year", phone.releaseYear)
            put("spec_updated_at", phone.specUpdatedAt); put("spec_source", phone.specSource)
        }
        val db = writableDatabase
        val id = phone.id
        val updated = db.update("phones", values, "id = ?", arrayOf(id))
        if (updated == 0) db.insertOrThrow("phones", null, values)
    }

    fun importCsv(csv: String): PhoneCatalogCsvImporter.Result {
        val result = PhoneCatalogCsvImporter.parse(csv)
        if (!result.isSuccessful) return result
        writableDatabase.beginTransaction()
        try {
            result.phones.forEach { upsertPhone(it) }
            writableDatabase.setTransactionSuccessful()
        } finally {
            writableDatabase.endTransaction()
        }
        return result
    }

    fun getPhones(): List<Phone> = readableDatabase.rawQuery("SELECT * FROM phones ORDER BY brand, model", null).use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(
                Phone(
                    id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                    brand = cursor.getString(cursor.getColumnIndexOrThrow("brand")),
                    model = cursor.getString(cursor.getColumnIndexOrThrow("model")),
                    minPriceRub = cursor.intOrNull("min_price"), averagePriceRub = cursor.intOrNull("average_price"),
                    batteryScore = cursor.intOrNull("battery_score"), cameraScore = cursor.intOrNull("camera_score"),
                    performanceScore = cursor.intOrNull("performance_score"), displayScore = cursor.intOrNull("display_score"),
                    ramGb = cursor.intOrNull("ram_gb"), storageGb = cursor.intOrNull("storage_gb"),
                    operatingSystem = OperatingSystem.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("operating_system"))),
                    dataStatus = DataStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("data_status"))),
                    priceUpdatedAt = cursor.stringOrNull("price_updated_at"), priceSource = cursor.stringOrNull("price_source"),
                    chipset = cursor.stringOrNull("chipset"), displaySizeInches = cursor.doubleOrNull("display_size_inches"),
                    displayTechnology = cursor.stringOrNull("display_technology"), resolution = cursor.stringOrNull("resolution"),
                    refreshRateHz = cursor.intOrNull("refresh_rate_hz"), batteryMah = cursor.intOrNull("battery_mah"),
                    wiredChargingW = cursor.intOrNull("wired_charging_w"), wirelessChargingW = cursor.intOrNull("wireless_charging_w"),
                    mainCameraMp = cursor.doubleOrNull("main_camera_mp"), telephotoCameraMp = cursor.doubleOrNull("telephoto_camera_mp"),
                    ipRating = cursor.stringOrNull("ip_rating"), weightGrams = cursor.intOrNull("weight_grams"),
                    promisedOsUpdatesYears = cursor.intOrNull("promised_os_updates_years"),
                    hasEsim = cursor.booleanOrNull("has_esim"), hasMicroSd = cursor.booleanOrNull("has_micro_sd"),
                    releaseYear = cursor.intOrNull("release_year"),
                    specUpdatedAt = cursor.stringOrNull("spec_updated_at"), specSource = cursor.stringOrNull("spec_source")
                )
            )
        }
    }

    fun getFavoriteIds(): Set<String> = readableDatabase.rawQuery("SELECT phone_id FROM favorites", null).use { cursor ->
        buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
    }

    fun setFavorite(phoneId: String, favorite: Boolean) {
        if (favorite) {
            val values = ContentValues().apply { put("phone_id", phoneId) }
            writableDatabase.insertWithOnConflict("favorites", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        } else {
            writableDatabase.delete("favorites", "phone_id = ?", arrayOf(phoneId))
        }
    }

    private fun ContentValues.putNullable(key: String, value: Int?) { if (value == null) putNull(key) else put(key, value) }
    private fun ContentValues.putNullable(key: String, value: Double?) { if (value == null) putNull(key) else put(key, value) }
    private fun android.database.Cursor.intOrNull(column: String): Int? {
        val index = getColumnIndexOrThrow(column); return if (isNull(index)) null else getInt(index)
    }
    private fun android.database.Cursor.stringOrNull(column: String): String? {
        val index = getColumnIndexOrThrow(column); return if (isNull(index)) null else getString(index)
    }
    private fun android.database.Cursor.doubleOrNull(column: String): Double? {
        val index = getColumnIndexOrThrow(column); return if (isNull(index)) null else getDouble(index)
    }
    private fun android.database.Cursor.booleanOrNull(column: String): Boolean? = intOrNull(column)?.let { it != 0 }

    companion object { private const val DB_NAME = "gerzgovz.db"; private const val DB_VERSION = 3 }
}
