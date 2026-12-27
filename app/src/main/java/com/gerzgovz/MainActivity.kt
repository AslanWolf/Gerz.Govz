package com.gerzgovz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.gerzgovz.data.FilterSettings
import com.gerzgovz.data.FilterSettingsStore
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gerzgovz.data.DemoPhoneCatalog
import com.gerzgovz.data.PhoneDatabase
import com.gerzgovz.domain.matching.PhoneMatchEngine
import com.gerzgovz.domain.model.DataStatus
import com.gerzgovz.domain.model.OperatingSystem
import com.gerzgovz.domain.model.Phone
import com.gerzgovz.domain.model.PhoneRequirements
import com.gerzgovz.domain.model.Priority
import com.gerzgovz.domain.model.ScoredRequirement

private val bg = Color(0xFF101318)
private val panel = Color(0xFF1B212B)
private val lime = Color(0xFFD9FF45)
private val muted = Color(0xFF9BA5B4)

private fun DataStatus.displayLabel(): String = when (this) {
    DataStatus.VERIFIED -> "проверенные"
    DataStatus.DEMO -> "демонстрационные"
    DataStatus.INCOMPLETE -> "неполные"
}

class MainActivity : ComponentActivity() {
    private lateinit var database: PhoneDatabase
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        database = PhoneDatabase(applicationContext)
        database.seedIfEmpty(DemoPhoneCatalog.phones)
        setContent { GerzGovzApp(database) }
    }
    override fun onDestroy() { if (::database.isInitialized) database.close(); super.onDestroy() }
}

@Composable
private fun GerzGovzApp(database: PhoneDatabase) {
    val context = LocalContext.current
    val catalog = remember { mutableStateListOf<Phone>().apply { addAll(database.getPhones()) } }
    var importMessage by remember { mutableStateOf<String?>(null) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val outcome = runCatching {
                val csv = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Не удалось открыть выбранный файл")
                database.importCsv(csv)
            }
            outcome.onSuccess { result ->
                if (result.isSuccessful) {
                    catalog.clear(); catalog.addAll(database.getPhones())
                    importMessage = "Импортировано моделей: ${result.phones.size}. Каталог сохранён на устройстве."
                } else importMessage = result.errors.joinToString("\n")
            }.onFailure { importMessage = it.message ?: "Ошибка чтения файла" }
        }
    }
    val favorites = remember { mutableStateOf(database.getFavoriteIds()) }
    var compareIds by remember { mutableStateOf(emptySet<String>()) }
    val saved = remember { FilterSettingsStore.load(context) }
    var page by remember { mutableStateOf("home") }
    var budget by remember { mutableFloatStateOf(saved.budget.toFloat()) }
    var minBattery by remember { mutableFloatStateOf(saved.battery.toFloat()) }
    var minCamera by remember { mutableFloatStateOf(saved.camera.toFloat()) }
    var minPower by remember { mutableFloatStateOf(saved.performance.toFloat()) }
    var minDisplay by remember { mutableFloatStateOf(saved.display.toFloat()) }
    var minRam by remember { mutableIntStateOf(saved.minRam) }
    var minStorage by remember { mutableIntStateOf(saved.minStorage) }
    var batteryPriority by remember { mutableStateOf(saved.batteryPriority) }
    var cameraPriority by remember { mutableStateOf(saved.cameraPriority) }
    var powerPriority by remember { mutableStateOf(saved.performancePriority) }
    var displayPriority by remember { mutableStateOf(saved.displayPriority) }
    var os by remember { mutableStateOf(saved.os) }
    var minBatteryMah by remember { mutableIntStateOf(saved.minBatteryMah) }
    var minRefreshRate by remember { mutableIntStateOf(saved.minRefreshRateHz) }
    var minWiredCharge by remember { mutableIntStateOf(saved.minWiredChargingW) }
    var maxWeight by remember { mutableIntStateOf(saved.maxWeightGrams) }
    var minOsUpdates by remember { mutableIntStateOf(saved.minOsUpdatesYears) }
    var selectedPhone by remember { mutableStateOf<Phone?>(null) }
    var fromPage by remember { mutableStateOf("results") }

    val requirements = remember(budget, minBattery, minCamera, minPower, minDisplay, minRam, minStorage,
        batteryPriority, cameraPriority, powerPriority, displayPriority, os,
        minBatteryMah, minRefreshRate, minWiredCharge, maxWeight, minOsUpdates) {
        PhoneRequirements(
            maxBudgetRub = budget.toInt(),
            operatingSystem = when (os) { "Android" -> OperatingSystem.ANDROID; "iOS" -> OperatingSystem.IOS; else -> null },
            minRamGb = minRam,
            minStorageGb = minStorage,
            battery = ScoredRequirement(batteryPriority, minBattery.toInt()),
            camera = ScoredRequirement(cameraPriority, minCamera.toInt()),
            performance = ScoredRequirement(powerPriority, minPower.toInt()),
            display = ScoredRequirement(displayPriority, minDisplay.toInt()),
            minBatteryMah = minBatteryMah, minRefreshRateHz = minRefreshRate,
            minWiredChargingW = minWiredCharge, maxWeightGrams = maxWeight,
            minOsUpdatesYears = minOsUpdates,
        )
    }
    val catalogSnapshot = catalog.toList()
    val ranked = remember(requirements, catalogSnapshot) { PhoneMatchEngine.rank(catalogSnapshot, requirements) }
    LaunchedEffect(budget, minBattery, minCamera, minPower, minDisplay, minRam, minStorage,
        batteryPriority, cameraPriority, powerPriority, displayPriority, os,
        minBatteryMah, minRefreshRate, minWiredCharge, maxWeight, minOsUpdates) {
        FilterSettingsStore.save(context, FilterSettings(
            budget.toInt(), minBattery.toInt(), minCamera.toInt(), minPower.toInt(), minDisplay.toInt(),
            minRam, minStorage, batteryPriority, cameraPriority, powerPriority, displayPriority, os,
            minBatteryMah, minRefreshRate, minWiredCharge, maxWeight, minOsUpdates
        ))
    }

    MaterialTheme(colorScheme = darkColorScheme(background = bg, surface = panel, primary = lime, onPrimary = bg, onSurface = Color.White)) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            when (page) {
                "home" -> HomeScreen(onSelect = { page = "filters" }, onCatalog = { page = "catalog" }, onFavorites = { page = "favorites" }, onData = { page = "data" })
                "data" -> CatalogDataScreen(
                    message = importMessage,
                    onImport = { filePicker.launch(arrayOf("text/*", "application/*")) },
                    onBack = { page = "home" }
                )
                "filters" -> FilterScreen(
                    budget, { budget = it }, minBattery, { minBattery = it }, minCamera, { minCamera = it },
                    minPower, { minPower = it }, minDisplay, { minDisplay = it }, minRam, { minRam = it },
                    minStorage, { minStorage = it }, batteryPriority, { batteryPriority = it },
                    cameraPriority, { cameraPriority = it }, powerPriority, { powerPriority = it },
                    displayPriority, { displayPriority = it }, os, { os = it },
                    minBatteryMah, { minBatteryMah = it }, minRefreshRate, { minRefreshRate = it },
                    minWiredCharge, { minWiredCharge = it }, maxWeight, { maxWeight = it },
                    minOsUpdates, { minOsUpdates = it }, onBack = { page = "home" },
                    onApply = { page = "results" }
                )
                "compare" -> ComparisonScreen(
                    phones = catalog.filter { it.id in compareIds },
                    onBack = { page = fromPage }
                )
                "results", "catalog", "favorites" -> ResultsScreen(
                    title = when (page) { "catalog" -> "Каталог смартфонов"; "favorites" -> "Избранное"; else -> "Подходящие варианты" },
                    matches = when (page) {
                        "catalog" -> catalog.map { PhoneMatchEngine.Match(it, 0, true, emptyList(), emptyList()) }
                        "favorites" -> catalog.filter { it.id in favorites.value }.map { PhoneMatchEngine.Match(it, 0, true, emptyList(), emptyList()) }
                        else -> ranked
                    },
                    isCatalog = page != "results",
                    favoriteIds = favorites.value,
                    compareIds = compareIds,
                    onToggleCompare = { phone ->
                        compareIds = if (phone.id in compareIds) compareIds - phone.id
                            else if (compareIds.size < 3) compareIds + phone.id else compareIds
                    },
                    onOpenCompare = { fromPage = page; page = "compare" },
                    onToggleFavorite = { phone ->
                        val next = phone.id !in favorites.value
                        database.setFavorite(phone.id, next)
                        favorites.value = if (next) favorites.value + phone.id else favorites.value - phone.id
                    },
                    onBack = { page = if (page == "catalog" || page == "favorites") "home" else "filters" },
                    onSelect = { selectedPhone = it; fromPage = page; page = "detail" }
                )
                "detail" -> selectedPhone?.let { phone ->
                    PhoneDetailScreen(
                        phone, fromPage, isFavorite = phone.id in favorites.value,
                        onToggleFavorite = {
                            val next = phone.id !in favorites.value
                            database.setFavorite(phone.id, next)
                            favorites.value = if (next) favorites.value + phone.id else favorites.value - phone.id
                        },
                        onBack = { page = fromPage }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(onSelect: () -> Unit, onCatalog: () -> Unit, onFavorites: () -> Unit, onData: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(19.dp)) {
        Spacer(Modifier.height(18.dp))
        Text("Gerz.Govz", color = lime, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        Text("SMARTPHONE SELECTOR", color = muted, fontSize = 11.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(24.dp))
        Text("Найди смартфон, который подходит именно тебе.", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp)
        Text("Выбирай по своим задачам, приоритетам и бюджету.", color = muted, fontSize = 15.sp)
        Button(onClick = onSelect, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = lime, contentColor = bg)) {
            Text("Подобрать смартфон →", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = onCatalog, modifier = Modifier.fillMaxWidth()) { Text("Открыть каталог", color = Color.White) }
        OutlinedButton(onClick = onFavorites, modifier = Modifier.fillMaxWidth()) { Text("Избранное", color = Color.White) }
        OutlinedButton(onClick = onData, modifier = Modifier.fillMaxWidth()) { Text("Обновить базу смартфонов", color = Color.White) }
        Spacer(Modifier.weight(1f))
        Text("Без регистрации · Локальный каталог", color = muted, fontSize = 12.sp)
    }
}

@Composable
private fun CatalogDataScreen(message: String?, onImport: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("← Назад", color = lime, modifier = Modifier.clickable(onClick = onBack))
        Text("Обновление каталога", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Импортируй CSV-файл с характеристиками и ценами. Новые записи добавятся в локальную базу, существующие модели обновятся по идентификатору.", color = muted)
        Text("Для цен со статусом VERIFIED обязательны источник и дата обновления. Не помечай данные как проверенные, если источник не подтверждён.", color = muted, fontSize = 13.sp)
        Button(onClick = onImport, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = lime, contentColor = bg)) {
            Text("Выбрать CSV-файл", fontWeight = FontWeight.Bold)
        }
        if (message != null) Text(message, color = if (message.startsWith("Импортировано")) lime else Color(0xFFFFC46B), fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Text("Шаблон CSV находится в архиве проекта: app/src/main/assets/catalog_template.csv", color = muted, fontSize = 12.sp)
        Text("Поля: id, brand, model, цены в RUB, оценки 0–100, RAM, storage, operating_system, data_status, price_updated_at, price_source.", color = muted, fontSize = 12.sp)
    }
}

@Composable
private fun FilterScreen(
    budget: Float, onBudget: (Float) -> Unit,
    battery: Float, onBattery: (Float) -> Unit,
    camera: Float, onCamera: (Float) -> Unit,
    power: Float, onPower: (Float) -> Unit,
    display: Float, onDisplay: (Float) -> Unit,
    minRam: Int, onRam: (Int) -> Unit,
    minStorage: Int, onStorage: (Int) -> Unit,
    batteryPriority: Priority, onBatteryPriority: (Priority) -> Unit,
    cameraPriority: Priority, onCameraPriority: (Priority) -> Unit,
    powerPriority: Priority, onPowerPriority: (Priority) -> Unit,
    displayPriority: Priority, onDisplayPriority: (Priority) -> Unit,
    os: String, onOs: (String) -> Unit,
    minBatteryMah: Int, onMinBatteryMah: (Int) -> Unit,
    minRefreshRate: Int, onMinRefreshRate: (Int) -> Unit,
    minWiredCharge: Int, onMinWiredCharge: (Int) -> Unit,
    maxWeight: Int, onMaxWeight: (Int) -> Unit,
    minOsUpdates: Int, onMinOsUpdates: (Int) -> Unit,
    onBack: () -> Unit, onApply: () -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            Text("← Назад", color = lime, modifier = Modifier.clickable(onClick = onBack))
            Text("Твои требования", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Критически важные требования исключают неподходящие модели.", color = muted, fontSize = 13.sp)
        }
        item {
            Text("Максимальный бюджет: ${budget.toInt()} ₽", color = lime, fontWeight = FontWeight.Bold)
            Slider(value = budget, onValueChange = onBudget, valueRange = 15_000f..200_000f, colors = SliderDefaults.colors(thumbColor = lime, activeTrackColor = lime))
        }
        item {
            Text("Операционная система", color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Любая", "Android", "iOS").forEach { value ->
                    FilterChip(selected = os == value, onClick = { onOs(value) }, label = { Text(value) })
                }
            }
        }
        item { ChoiceRow("Оперативная память", listOf(4, 6, 8, 12, 16), minRam, "ГБ", onRam) }
        item { ChoiceRow("Встроенная память", listOf(64, 128, 256, 512, 1024), minStorage, "ГБ", onStorage) }
        item { RequirementField("Автономность", battery, onBattery, batteryPriority, onBatteryPriority) }
        item { RequirementField("Камера", camera, onCamera, cameraPriority, onCameraPriority) }
        item { RequirementField("Производительность", power, onPower, powerPriority, onPowerPriority) }
        item { RequirementField("Экран", display, onDisplay, displayPriority, onDisplayPriority) }
        item {
            Text("Дополнительные характеристики", color = lime, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Эти ограничения необязательны. «Не важно» не исключает модели.", color = muted, fontSize = 12.sp)
        }
        item { ChoiceRow("Ёмкость аккумулятора", listOf(0, 4000, 4500, 5000, 5500, 6000), minBatteryMah, "мА·ч", onMinBatteryMah) }
        item { ChoiceRow("Частота экрана", listOf(0, 60, 90, 120, 144), minRefreshRate, "Гц", onMinRefreshRate) }
        item { ChoiceRow("Проводная зарядка", listOf(0, 20, 30, 45, 65, 80, 100), minWiredCharge, "Вт", onMinWiredCharge) }
        item { ChoiceRow("Максимальный вес", listOf(0, 180, 200, 220, 240), maxWeight, "г", onMaxWeight) }
        item { ChoiceRow("Гарантированные обновления ОС", listOf(0, 3, 4, 5, 6, 7), minOsUpdates, "лет", onMinOsUpdates) }
        item {
            Button(onClick = onApply, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = lime, contentColor = bg)) {
                Text("Показать подходящие смартфоны", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ChoiceRow(title: String, options: List<Int>, selected: Int, suffix: String, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("$title: ${if (selected == 0) "Не важно" else "$selected $suffix"}", color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { value ->
                FilterChip(selected = selected == value, onClick = { onSelect(value) }, label = { Text(if (value == 0) "—" else value.toString(), fontSize = 11.sp) })
            }
        }
    }
}

@Composable
private fun RequirementField(
    title: String, target: Float, onTarget: (Float) -> Unit,
    priority: Priority, onPriority: (Priority) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("$title · цель ${target.toInt()}/100", color = Color.White, fontWeight = FontWeight.SemiBold)
        Slider(value = target, onValueChange = onTarget, valueRange = 40f..100f, colors = SliderDefaults.colors(thumbColor = lime, activeTrackColor = lime))
        Priority.values().forEach { value ->
            Row(
                Modifier.fillMaxWidth().background(if (priority == value) Color(0xFF303B24) else panel, RoundedCornerShape(9.dp))
                    .clickable { onPriority(value) }.padding(horizontal = 8.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = priority == value, onClick = { onPriority(value) }, colors = RadioButtonDefaults.colors(selectedColor = lime))
                Text(value.label, color = if (priority == value) lime else Color.White, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun ResultsScreen(
    title: String,
    matches: List<PhoneMatchEngine.Match>,
    isCatalog: Boolean,
    favoriteIds: Set<String>,
    compareIds: Set<String>,
    onToggleCompare: (Phone) -> Unit,
    onOpenCompare: () -> Unit,
    onToggleFavorite: (Phone) -> Unit,
    onBack: () -> Unit,
    onSelect: (Phone) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("← Назад", color = lime, modifier = Modifier.clickable(onClick = onBack))
            Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Локальная база · статус данных указан у каждой модели", color = muted, fontSize = 12.sp)
            if (compareIds.size >= 2) {
                Button(onClick = onOpenCompare, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = lime, contentColor = bg)) {
                    Text("Сравнить выбранные (${compareIds.size})")
                }
            } else if (compareIds.isNotEmpty()) {
                Text("Выбрана ${compareIds.size} модель для сравнения · можно добавить ещё одну", color = muted, fontSize = 12.sp)
            }
        }
        if (matches.isEmpty()) item {
            Text(if (title == "Избранное") "В избранном пока нет моделей" else "Подходящих моделей пока нет", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Попробуй увеличить бюджет или ослабить одно из критически важных требований.", color = muted)
        }
        items(matches, key = { it.phone.id }) { match ->
            Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(15.dp)).clickable { onSelect(match.phone) }.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(match.phone.name, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("от ${match.phone.minPriceRub?.let { "$it ₽" } ?: "нет данных"}", color = lime)
                    }
                    if (!isCatalog) Text("${match.score}%", color = lime, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Text("Средняя цена: ${match.phone.averagePriceRub?.let { "$it ₽" } ?: "нет данных"} · ${match.phone.storageGb ?: "—"} ГБ", color = muted, fontSize = 12.sp)
                Text("ОЗУ ${match.phone.ramGb ?: "—"} ГБ · ${match.phone.operatingSystem}", color = muted, fontSize = 11.sp)
                if (!isCatalog) Text("Заполненность характеристик: ${match.dataCompletenessPercent}%", color = muted, fontSize = 11.sp)
                if (match.explanations.isNotEmpty()) Text(match.explanations.joinToString(" · "), color = muted, fontSize = 11.sp)
                if (match.phone.dataStatus != DataStatus.VERIFIED) Text("ДАННЫЕ: ${match.phone.dataStatus.displayLabel().uppercase()}", color = Color(0xFFFFC46B), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(if (match.phone.id in favoriteIds) "★ Убрать из избранного" else "☆ В избранное", color = lime,
                    modifier = Modifier.clickable { onToggleFavorite(match.phone) }.padding(top = 3.dp))
                Text(
                    when {
                        match.phone.id in compareIds -> "✓ Убрать из сравнения"
                        compareIds.size >= 3 -> "Лимит сравнения: 3 модели"
                        else -> "+ Добавить к сравнению"
                    },
                    color = if (match.phone.id in compareIds) lime else muted,
                    modifier = Modifier.clickable(enabled = match.phone.id in compareIds || compareIds.size < 3) { onToggleCompare(match.phone) }
                        .padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ComparisonScreen(phones: List<Phone>, onBack: () -> Unit) {
    val rows: List<Pair<String, (Phone) -> String>> = listOf(
        "Минимальная цена" to { it.minPriceRub?.let { value -> "$value ₽" } ?: "нет данных" },
        "Средняя цена" to { it.averagePriceRub?.let { value -> "$value ₽" } ?: "нет данных" },
        "Автономность" to { it.batteryScore?.let { value -> "$value/100" } ?: "нет данных" },
        "Камера" to { it.cameraScore?.let { value -> "$value/100" } ?: "нет данных" },
        "Производительность" to { it.performanceScore?.let { value -> "$value/100" } ?: "нет данных" },
        "Экран" to { it.displayScore?.let { value -> "$value/100" } ?: "нет данных" },
        "Оперативная память" to { it.ramGb?.let { value -> "$value ГБ" } ?: "нет данных" },
        "Накопитель" to { it.storageGb?.let { value -> "$value ГБ" } ?: "нет данных" },
        "Процессор" to { it.chipset ?: "нет данных" },
        "Диагональ" to { it.displaySizeInches?.let { value -> "$value дюйма" } ?: "нет данных" },
        "Тип экрана" to { it.displayTechnology ?: "нет данных" },
        "Разрешение" to { it.resolution ?: "нет данных" },
        "Частота экрана" to { it.refreshRateHz?.let { value -> "$value Гц" } ?: "нет данных" },
        "Ёмкость батареи" to { it.batteryMah?.let { value -> "$value мА·ч" } ?: "нет данных" },
        "Проводная зарядка" to { it.wiredChargingW?.let { value -> "$value Вт" } ?: "нет данных" },
        "Беспроводная зарядка" to { it.wirelessChargingW?.let { value -> "$value Вт" } ?: "нет данных" },
        "Основная камера" to { it.mainCameraMp?.let { value -> "$value Мп" } ?: "нет данных" },
        "Телекамера" to { it.telephotoCameraMp?.let { value -> "$value Мп" } ?: "нет данных" },
        "Защита корпуса" to { it.ipRating ?: "нет данных" },
        "Вес" to { it.weightGrams?.let { value -> "$value г" } ?: "нет данных" },
        "Обновления ОС" to { it.promisedOsUpdatesYears?.let { value -> "$value лет" } ?: "нет данных" },
        "eSIM" to { it.hasEsim?.let { value -> if (value) "Есть" else "Нет" } ?: "нет данных" },
        "microSD" to { it.hasMicroSd?.let { value -> if (value) "Есть" else "Нет" } ?: "нет данных" },
        "Год выпуска" to { it.releaseYear?.toString() ?: "нет данных" },
        "Операционная система" to { it.operatingSystem.name },
        "Статус данных" to { it.dataStatus.displayLabel() },
        "Источник цены" to { it.priceSource ?: "не указан" },
        "Дата цены" to { it.priceUpdatedAt ?: "нет данных" },
        "Источник характеристик" to { it.specSource ?: "не указан" },
        "Дата проверки характеристик" to { it.specUpdatedAt ?: "нет данных" },
    )
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("← Назад", color = lime, modifier = Modifier.clickable(onClick = onBack))
            Text("Сравнение смартфонов", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Можно сравнить до трёх моделей. Отсутствующие характеристики отмечены отдельно.", color = muted, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                phones.forEach { phone ->
                    Column(Modifier.width(190.dp).background(panel, RoundedCornerShape(12.dp)).padding(12.dp)) {
                        Text(phone.name, color = lime, fontWeight = FontWeight.Bold)
                        Text("от ${phone.minPriceRub?.let { "$it ₽" } ?: "нет данных"}", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
        items(rows) { (label, value) ->
            Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(10.dp)).padding(11.dp)) {
                Text(label, color = muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    phones.forEach { phone -> Text(value(phone), color = Color.White, modifier = Modifier.width(190.dp), fontSize = 13.sp) }
                }
            }
        }
    }
}

@Composable
private fun PhoneDetailScreen(phone: Phone, fromPage: String, isFavorite: Boolean, onToggleFavorite: () -> Unit, onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Text("← К списку", color = lime, modifier = Modifier.clickable(onClick = onBack))
            Text(phone.name, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Минимальная цена: ${phone.minPriceRub?.let { "$it ₽" } ?: "нет данных"}", color = Color.White)
            Text("Средняя цена: ${phone.averagePriceRub?.let { "$it ₽" } ?: "нет данных"}", color = Color.White)
            Text(if (isFavorite) "★ Убрать из избранного" else "☆ Добавить в избранное", color = lime, modifier = Modifier.clickable(onClick = onToggleFavorite))
            HorizontalDivider()
            Text("Характеристики", color = lime, fontWeight = FontWeight.Bold)
        }
        item { SpecRow("Автономность", phone.batteryScore) }
        item { SpecRow("Камера", phone.cameraScore) }
        item { SpecRow("Производительность", phone.performanceScore) }
        item { SpecRow("Экран", phone.displayScore) }
        item { Text("Оперативная память: ${phone.ramGb ?: "нет данных"} ГБ", color = Color.White) }
        item { Text("Встроенная память: ${phone.storageGb ?: "нет данных"} ГБ", color = Color.White) }
        item { HorizontalDivider() }
        item { Text("Аппаратная платформа", color = lime, fontWeight = FontWeight.Bold) }
        item { Text("Процессор: ${phone.chipset ?: "нет данных"}", color = Color.White) }
        item { Text("Экран: ${phone.displaySizeInches?.let { "$it дюйма" } ?: "нет данных"} · ${phone.displayTechnology ?: "тип неизвестен"}", color = Color.White) }
        item { Text("Разрешение: ${phone.resolution ?: "нет данных"} · ${phone.refreshRateHz?.let { "$it Гц" } ?: "частота неизвестна"}", color = Color.White) }
        item { Text("Аккумулятор: ${phone.batteryMah?.let { "$it мА·ч" } ?: "нет данных"}", color = Color.White) }
        item { Text("Зарядка: ${phone.wiredChargingW?.let { "$it Вт" } ?: "нет данных"} проводная · ${phone.wirelessChargingW?.let { "$it Вт" } ?: "нет данных"} беспроводная", color = Color.White) }
        item { Text("Камеры: основная ${phone.mainCameraMp?.let { "$it Мп" } ?: "—"} · телефото ${phone.telephotoCameraMp?.let { "$it Мп" } ?: "—"}", color = Color.White) }
        item { Text("Защита: ${phone.ipRating ?: "нет данных"} · Вес: ${phone.weightGrams?.let { "$it г" } ?: "нет данных"}", color = Color.White) }
        item { Text("Обновления ОС: ${phone.promisedOsUpdatesYears?.let { "$it лет" } ?: "нет данных"}", color = Color.White) }
        item { Text("eSIM: ${phone.hasEsim?.let { if (it) "есть" else "нет" } ?: "нет данных"} · microSD: ${phone.hasMicroSd?.let { if (it) "есть" else "нет" } ?: "нет данных"}", color = Color.White) }
        item { Text("Год выпуска: ${phone.releaseYear ?: "нет данных"}", color = Color.White) }
        item { Text("ОС: ${phone.operatingSystem}", color = Color.White) }
        item { Text("Статус данных: ${phone.dataStatus.displayLabel()}", color = muted, fontSize = 12.sp) }
        item { Text("Источник цены: ${phone.priceSource ?: "не указан"}", color = muted, fontSize = 12.sp) }
        item { Text("Дата обновления цены: ${phone.priceUpdatedAt ?: "нет данных"}", color = muted, fontSize = 12.sp) }
        item { Text("Источник характеристик: ${phone.specSource ?: "не указан"}", color = muted, fontSize = 12.sp) }
        item { Text("Дата проверки характеристик: ${phone.specUpdatedAt ?: "нет данных"}", color = muted, fontSize = 12.sp) }
        item { Text(if (phone.dataStatus == DataStatus.VERIFIED) "Перед покупкой всё равно проверь актуальность предложения у продавца." else "Эти характеристики и цены демонстрационные либо неполные; не используй их как подтверждённую рыночную информацию.", color = muted, fontSize = 12.sp) }
    }
}

@Composable
private fun SpecRow(name: String, value: Int?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(name, color = muted)
        Text(value?.let { "$it/100" } ?: "нет данных", color = Color.White)
    }
}
