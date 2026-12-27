package com.gerzgovz.data

import com.gerzgovz.domain.model.DataStatus
import org.junit.Assert.*
import org.junit.Test

class PhoneCatalogCsvImporterTest {
    @Test fun parsesVerifiedPhoneWithPriceProvenance() {
        val csv = """id,brand,model,min_price_rub,average_price_rub,battery_score,camera_score,performance_score,display_score,ram_gb,storage_gb,operating_system,data_status,price_updated_at,price_source
one,Acme,"Phone, Pro",50000,55000,80,90,85,88,12,256,ANDROID,VERIFIED,2026-12-18,Example source"""
        val result = PhoneCatalogCsvImporter.parse(csv)
        assertTrue(result.errors.toString(), result.isSuccessful)
        assertEquals("Phone, Pro", result.phones.single().model)
        assertEquals(DataStatus.VERIFIED, result.phones.single().dataStatus)
        assertEquals("Example source", result.phones.single().priceSource)
    }

    @Test fun rejectsImpossibleProvenanceDates() {
        val csv = "id,brand,model,min_price_rub,operating_system,data_status,price_updated_at,price_source\nx,Acme,Phone,1000,ANDROID,VERIFIED,2026-02-30,Example"
        val result = PhoneCatalogCsvImporter.parse(csv)
        assertFalse(result.isSuccessful)
        assertTrue(result.errors.any { it.contains("реальной датой") })
    }

    @Test fun rejectsVerifiedPriceWithoutSourceAndDate() {
        val csv = "id,brand,model,min_price_rub,operating_system,data_status\nx,Acme,Phone,1000,ANDROID,VERIFIED"
        val result = PhoneCatalogCsvImporter.parse(csv)
        assertFalse(result.isSuccessful)
        assertTrue(result.errors.any { it.contains("price_source") })
    }

    @Test fun importsExtendedSpecificationsAndBooleanFields() {
        val csv = """id,brand,model,operating_system,data_status,chipset,display_size_inches,display_technology,resolution,refresh_rate_hz,battery_mah,wired_charging_w,main_camera_mp,ip_rating,weight_grams,promised_os_updates_years,has_esim,has_micro_sd,release_year
x,Acme,Pro,ANDROID,DEMO,Example 9,6.7,AMOLED,1440x3200,120,5000,80,50,IP68,210,5,TRUE,FALSE,2026"""
        val result = PhoneCatalogCsvImporter.parse(csv)
        assertTrue(result.errors.toString(), result.isSuccessful)
        val phone = result.phones.single()
        assertEquals("Example 9", phone.chipset)
        assertEquals(120, phone.refreshRateHz)
        assertEquals(5000, phone.batteryMah)
        assertEquals(true, phone.hasEsim)
        assertEquals(false, phone.hasMicroSd)
        assertEquals(2026, phone.releaseYear)
    }

    @Test fun verifiedTechnicalSpecsRequireTheirOwnProvenance() {
        val missing = "id,brand,model,operating_system,data_status,chipset\nx,Acme,Phone,ANDROID,VERIFIED,Chipset X"
        val rejected = PhoneCatalogCsvImporter.parse(missing)
        assertFalse(rejected.isSuccessful)
        assertTrue(rejected.errors.any { it.contains("spec_source") })

        val supplied = "id,brand,model,operating_system,data_status,chipset,spec_updated_at,spec_source\nx,Acme,Phone,ANDROID,VERIFIED,Chipset X,2026-12-18,Manufacturer spec sheet"
        val accepted = PhoneCatalogCsvImporter.parse(supplied)
        assertTrue(accepted.errors.toString(), accepted.isSuccessful)
        assertEquals("Manufacturer spec sheet", accepted.phones.single().specSource)
    }

    @Test fun rejectsImplausibleExtendedSpecifications() {
        val csv = "id,brand,model,operating_system,data_status,refresh_rate_hz\nx,Acme,Phone,ANDROID,DEMO,999"
        val result = PhoneCatalogCsvImporter.parse(csv)
        assertFalse(result.isSuccessful)
        assertTrue(result.errors.any { it.contains("refresh_rate_hz") })
    }

    @Test fun rejectsRowsWithWrongColumnCount() {
        val csv = "id,brand,model,operating_system,data_status\nx,Acme,Phone,ANDROID,DEMO,unexpected"
        val result = PhoneCatalogCsvImporter.parse(csv)
        assertFalse(result.isSuccessful)
        assertTrue(result.errors.any { it.contains("количество полей") })
    }

    @Test fun rejectsOutOfRangeScoresAndDuplicateIds() {
        val csv = "id,brand,model,battery_score,operating_system,data_status\nx,Acme,One,120,ANDROID,DEMO\ny,Acme,Two,70,ANDROID,DEMO\ny,Acme,Three,70,ANDROID,DEMO"
        val result = PhoneCatalogCsvImporter.parse(csv)
        assertFalse(result.isSuccessful)
        assertTrue(result.errors.any { it.contains("battery_score") })
        assertTrue(result.errors.any { it.contains("Повторяются") })
    }
}
