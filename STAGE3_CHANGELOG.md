# Gerz.Govz — Stage 3

## Added
- Expanded phone specification model: chipset, display size/type/resolution/refresh rate, battery capacity, wired and wireless charging, main/telephoto camera resolution, IP rating, weight, promised OS update years, eSIM, microSD and release year.
- Added local filter controls for minimum battery capacity, minimum display refresh rate, minimum wired charging power, maximum weight and minimum promised OS update years.
- Additional constraints are optional and are applied as hard filters only when a non-zero value is selected.
- Expanded detail and comparison screens to show the new specifications.
- Added separate specification provenance (`spec_source`, `spec_updated_at`) so verified technical facts can be traced independently from prices.
- Added strict range checks for imported technical values and calendar-date validation for verified price/specification dates.
- Added additive SQLite migration to database version 3; existing phone records and favorites are preserved.
- Added tests for new import fields, provenance requirements, date validation and hardware filters.

## Verification performed
- Core Kotlin domain and CSV importer compiled with the local Kotlin/JVM compiler.
- All 14 unit-test methods were executed in a local JVM harness and passed.
- SQLite migration logic was smoke-tested from schema versions 1 and 2; catalog and favorites remained present.
- ZIP archive integrity is checked after packaging.

## Not yet verified
- Full Android Gradle build and APK generation.
- Runtime behavior on a physical Android device.
- Live price feeds or external catalog synchronization.
- Actual verified model data: the eight bundled seed entries remain demonstration records.
