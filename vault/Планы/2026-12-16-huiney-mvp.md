# Huiney MVP — план реализации

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Android-приложение, которое жёстко блокирует выбранные приложения (и сайты в Chrome) по расписанию и по разовой сессии, даёт 5-минутную экстренную разблокировку по кнопке или уведомлению Telegram и пишет заметки.

**Architecture:** Чистый `PolicyEngine` считает план блокировки; применяют его `DeviceOwnerEnforcer` (suspend + Chrome restrictions) и `AccessibilityEnforcer` (оверлей блокировки). `NotificationUnlockListener` превращает пуш Telegram в предложение 5 минут. `WatchdogService` + `AlarmManager` + boot receiver пересчитывают план на каждой границе.

**Tech Stack:** Kotlin 2.0.21, AGP 8.7.3, Gradle 8.9, Compose BOM 2024.09.03, Material 3, Room 2.6.1, DataStore, Coroutines/Flow, JUnit4, Compose UI test, Espresso.

**Spec:** `vault/Дизайн/Дизайн v1.md`

## Global Constraints

- `applicationId = "com.italeex.huiney"`, `minSdk = 28`, `compileSdk = 35`, `targetSdk = 35`, label «Huiney».
- Русский UI, все строки в `res/values/strings.xml`, без хардкода.
- Вся логика времени принимает `now: Long` и `ZoneId` параметрами; `System.currentTimeMillis()` только в слое сервисов/VM.
- Дни недели: бит 0 = понедельник … бит 6 = воскресенье.
- Пакет Telegram по умолчанию — `org.telegram.messenger`; такие пакеты не suspend-ятся, их закрывает оверлей.
- Никаких сетевых вызовов, аналитики, аккаунтов.
- Коммит после каждой задачи, сообщение вида `feat: …` / `test: …` / `chore: …`.
- Тесты запускать так: `.\gradlew.bat :app:testDebugUnitTest` и `.\gradlew.bat :app:connectedDebugAndroidTest` (эмулятор `huiney_api35`).
- `JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot`, `ANDROID_HOME=C:\Users\i.derkach\AppData\Local\Android\Sdk`.

## Review Focus

- Расписание, переходящее полночь: отмечена только пятница, окно 23:00–02:00 → суббота 01:00 должна быть заблокирована.
- Грант на Telegram не должен снимать блокировку TikTok.
- Истечение гранта/сессии возвращает блокировку без участия UI (в течение ≤ 1 мин).
- Telegram не попадает в `setPackagesSuspended` ни в одном режиме.
- Пустой набор целей и выключенное правило не блокируют ничего.

---

### Task 1: Каркас Gradle, пустое приложение собирается

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`
- Create: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/italeex/huiney/MainActivity.kt`
- Create: `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`
- Create: `local.properties` (не коммитить)

**Interfaces:**
- Produces: сборку `:app:assembleDebug`, каталог версий `libs.versions.toml` с алиасами `agp`, `kotlin`, `composeBom`, `room`, `datastore`, `navigation`, `lifecycle`, `coroutines`.

- [ ] **Step 1: Написать `gradle/libs.versions.toml`**

```toml
[versions]
agp = "8.7.3"
kotlin = "2.0.21"
composeBom = "2024.09.03"
room = "2.6.1"
datastore = "1.1.1"
navigation = "2.8.4"
lifecycle = "2.8.7"
coroutines = "1.9.0"
androidxTestJunit = "1.2.1"
espresso = "3.6.1"

[libraries]
room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
room-ktx = { module = "androidx.room:room-ktx", version.ref = "room" }
room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
datastore-preferences = { module = "androidx.datastore:datastore-preferences", version.ref = "datastore" }
navigation-compose = { module = "androidx.navigation:navigation-compose", version.ref = "navigation" }
lifecycle-viewmodel-compose = { module = "androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "lifecycle" }
lifecycle-runtime-compose = { module = "androidx.lifecycle:lifecycle-runtime-compose", version.ref = "lifecycle" }
coroutines-test = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-test", version.ref = "coroutines" }
androidx-test-junit = { module = "androidx.test.ext:junit", version.ref = "androidxTestJunit" }
espresso-core = { module = "androidx.test.espresso:espresso-core", version.ref = "espresso" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version = "2.0.21-1.0.28" }
```

- [ ] **Step 2: Написать `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`**

`settings.gradle.kts`: `pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }`, `dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }`, `rootProject.name = "Huiney"`, `include(":app")`.
`build.gradle.kts`: плагины `android-application`, `kotlin-android`, `kotlin-compose`, `ksp` с `apply false`.
`gradle.properties`: `org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8`, `android.useAndroidX=true`, `kotlin.code.style=official`.

- [ ] **Step 3: Написать `app/build.gradle.kts`**

Плагины android/kotlin/compose/ksp. `namespace = "com.italeex.huiney"`, `compileSdk = 35`, `defaultConfig { applicationId = "com.italeex.huiney"; minSdk = 28; targetSdk = 35; versionCode = 1; versionName = "0.1.0" }`. `buildFeatures { compose = true }`, `compileOptions`/`kotlinOptions` на Java 17. Зависимости: Compose BOM (`platform(libs.compose.bom)` — добавить в каталог как `compose-bom = { module = "androidx.compose:compose-bom", version.ref = "composeBom" }`), `androidx.compose.material3`, `androidx.compose.ui`, `androidx.compose.ui.tooling.preview`, `androidx.activity:activity-compose:1.9.3`, `lifecycle-viewmodel-compose`, `lifecycle-runtime-compose`, `navigation-compose`, Room (`api`+`ktx`, `ksp` compiler), `datastore-preferences`. Тесты: `junit:junit:4.13.2`, `coroutines-test`, `androidx-test-junit`, `espresso-core`, `androidx.compose.ui:ui-test-junit4`, `debugImplementation androidx.compose.ui:ui-test-manifest`.

- [ ] **Step 4: Написать манифест, `MainActivity`, строки, тему**

Манифест: `<application android:label="@string/app_name" android:theme="@style/Theme.Huiney">`, `MainActivity` с `android:exported="true"` и intent-filter MAIN/LAUNCHER. `MainActivity` — `ComponentActivity` с `setContent { MaterialTheme { Text(stringResource(R.string.app_name)) } }`. `strings.xml`: `app_name = Huiney`. `themes.xml`: `Theme.Huiney` родитель `android:Theme.Material.Light.NoActionBar`.

- [ ] **Step 5: Поставить Gradle 8.9 и сгенерировать wrapper**

```powershell
curl -L -o $env:TEMP\gradle-8.9.zip https://services.gradle.org/distributions/gradle-8.9-bin.zip
Expand-Archive $env:TEMP\gradle-8.9.zip $env:TEMP\gradle
cd "C:\Users\i.derkach\Documents\Projects\adhd blocker"
& "$env:TEMP\gradle\gradle-8.9\bin\gradle.bat" wrapper --gradle-version 8.9
```

Написать `local.properties` с `sdk.dir=C\:\\Users\\i.derkach\\AppData\\Local\\Android\\Sdk`.

- [ ] **Step 6: Собрать**

Run: `.\gradlew.bat :app:assembleDebug`
Expected: `BUILD SUCCESSFUL`, файл `app\build\outputs\apk\debug\app-debug.apk` существует.

- [ ] **Step 7: Коммит**

```bash
git add -A
git commit -m "chore: gradle scaffold and empty compose app"
```

---

### Task 2: Доменные модели и расписание

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/domain/Models.kt`
- Create: `app/src/main/java/com/italeex/huiney/domain/ScheduleMatcher.kt`
- Test: `app/src/test/java/com/italeex/huiney/domain/ScheduleMatcherTest.kt`

**Interfaces:**
- Produces:
```kotlin
enum class TargetKind { APP, SITE }
data class Target(val id: Long, val kind: TargetKind, val value: String, val title: String)
data class Rule(val id: Long, val name: String, val enabled: Boolean, val daysMask: Int?,
                val startMinute: Int?, val endMinute: Int?, val targetIds: Set<Long>)
data class ManualSession(val id: Long, val label: String, val targetIds: Set<Long>, val endAt: Long)
enum class UnlockSource { BUTTON, NOTIFICATION }
data class UnlockGrant(val id: Long, val scopePackage: String?, val expiresAt: Long,
                       val source: UnlockSource, val reason: String?, val createdAt: Long)
data class PolicySettings(val unlockDurationMin: Int = 5, val unlockCooldownSec: Int = 30,
                          val maxUnlocksPerDay: Int = 6,
                          val notifyPackages: Set<String> = setOf("org.telegram.messenger"),
                          val notifyUnlockEnabled: Boolean = true)
object ScheduleMatcher {
  fun isActive(now: Long, daysMask: Int?, startMinute: Int?, endMinute: Int?, zone: ZoneId): Boolean
}
```

- [ ] **Step 1: Написать падающие тесты `ScheduleMatcherTest`**

```kotlin
private val zone = ZoneId.of("Europe/Moscow")
private fun at(y: Int, m: Int, d: Int, h: Int, min: Int) =
    LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant().toEpochMilli()

@Test fun `friday 23-02 blocks saturday one am`() {
    val fridayBit = 1 shl 4
    assertTrue(ScheduleMatcher.isActive(at(2026,12,19,1,0), fridayBit, 23*60, 2*60, zone))
}
@Test fun `friday 23-02 does not block monday one am`() {
    val fridayBit = 1 shl 4
    assertFalse(ScheduleMatcher.isActive(at(2026,12,21,1,0), fridayBit, 23*60, 2*60, zone))
}
@Test fun `saturday 23-02 window blocks saturday 23-30`() {
    val saturdayBit = 1 shl 5
    assertTrue(ScheduleMatcher.isActive(at(2026,12,19,23,30), saturdayBit, 23*60, 2*60, zone))
}
@Test fun `window end is exclusive`() {
    val fridayBit = 1 shl 4
    assertFalse(ScheduleMatcher.isActive(at(2026,12,19,2,0), fridayBit, 23*60, 2*60, zone))
}
@Test fun `same start and end is empty`() {
    val fridayBit = 1 shl 4
    assertFalse(ScheduleMatcher.isActive(at(2026,12,18,10,0), fridayBit, 600, 600, zone))
}
@Test fun `null schedule is inactive`() {
    assertFalse(ScheduleMatcher.isActive(at(2026,12,18,10,0), null, null, null, zone))
}
@Test fun `monday 09-18 active at 09-00 and inactive at 17-59`() {
    val mondayBit = 1 shl 0
    assertTrue(ScheduleMatcher.isActive(at(2026,12,21,9,0), mondayBit, 540, 1080, zone))
    assertFalse(ScheduleMatcher.isActive(at(2026,12,21,17,59), mondayBit, 540, 1080, zone))
}
```

- [ ] **Step 2: Запустить, убедиться, что не компилируется**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.italeex.huiney.domain.ScheduleMatcherTest"`
Expected: FAIL — `Unresolved reference: ScheduleMatcher`.

- [ ] **Step 3: Реализовать `Models.kt` и `ScheduleMatcher`**

Логика: `LocalTime.of(minute/60, minute%60)`; день недели из `LocalDate.dayOfWeek.value - 1` (0 = понедельник). Для `start <= end`: активен, если бит текущего дня и `start <= nowTime < end`. Для `start > end`: активен, если (бит текущего дня и `nowTime >= start`) ИЛИ (бит вчерашнего дня и `nowTime < end`). `null` в любом из полей → `false`.

- [ ] **Step 4: Прогнать тесты**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.italeex.huiney.domain.ScheduleMatcherTest"`
Expected: 7 tests PASS.

- [ ] **Step 5: Коммит**

```bash
git add -A
git commit -m "feat: domain models and schedule matcher"
```

---

### Task 3: PolicyEngine и правила разблокировки

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/domain/PolicyEngine.kt`
- Create: `app/src/main/java/com/italeex/huiney/domain/UnlockPolicy.kt`
- Create: `app/src/main/java/com/italeex/huiney/domain/NextBoundary.kt`
- Test: `app/src/test/java/com/italeex/huiney/domain/PolicyEngineTest.kt`
- Test: `app/src/test/java/com/italeex/huiney/domain/UnlockPolicyTest.kt`
- Test: `app/src/test/java/com/italeex/huiney/domain/NextBoundaryTest.kt`

**Interfaces:**
```kotlin
data class EnforcementPlan(
  val blockedPackages: Set<String>, val blockedHosts: Set<String>,
  val overlayOnlyPackages: Set<String>, val activeRuleIds: Set<Long>,
  val activeSessionIds: Set<Long>, val unlockRemainingMs: Long?)

object PolicyEngine {
  fun evaluate(now: Long, rules: List<Rule>, sessions: List<ManualSession>, targets: List<Target>,
               grants: List<UnlockGrant>, settings: PolicySettings, zone: ZoneId): EnforcementPlan
}

sealed interface UnlockDecision {
  data object Allowed : UnlockDecision
  data class Cooldown(val remainingMs: Long) : UnlockDecision
  data class DailyLimitReached(val nextAllowedAt: Long) : UnlockDecision
}
object UnlockPolicy {
  fun check(now: Long, grants: List<UnlockGrant>, settings: PolicySettings, zone: ZoneId): UnlockDecision
}
object NextBoundary {
  fun next(now: Long, rules: List<Rule>, sessions: List<ManualSession>,
           grants: List<UnlockGrant>, zone: ZoneId): Long?
}
```

- [ ] **Step 1: Написать падающие тесты `PolicyEngineTest`**

```kotlin
@Test fun `empty rules block nothing`()
@Test fun `active rule blocks its app target`()
@Test fun `disabled rule blocks nothing`()
@Test fun `manual session blocks until endAt`()
@Test fun `expired session blocks nothing`()
@Test fun `grant for telegram does not unblock tiktok`()   // scopePackage = "org.telegram.messenger"
@Test fun `global grant unblocks everything`()             // scopePackage = null
@Test fun `telegram goes to overlayOnly not blockedPackages`() // settings.notifyPackages contains telegram
@Test fun `site target goes to blockedHosts and global grant clears it`()
@Test fun `activeRuleIds and activeSessionIds report running windows`()
@Test fun `unlockRemainingMs is time left of latest grant`()
```

Каждый тест — фиксированные `now`, `zone = ZoneId.of("Europe/Moscow")`, объекты собрать хелперами в файле.

- [ ] **Step 2: Запустить — FAIL (нет `PolicyEngine`)**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.italeex.huiney.domain.PolicyEngineTest"`

- [ ] **Step 3: Реализовать `PolicyEngine.evaluate`**

Активные правила = `enabled && ScheduleMatcher.isActive(...)`; активные сессии = `endAt > now`; множество `targetIds` объединяется. Для каждого `Target` с `id` из множества: `APP` → в `blocked`/`overlayOnly`, `SITE` → в `hosts`. Действующий грант = `expiresAt > now` и (`scopePackage == null` или `scopePackage == target.value`). `overlayOnlyPackages` = заблокированные APP, чьё `value` есть в `settings.notifyPackages`. `blockedPackages` = остальные заблокированные APP.

- [ ] **Step 4: Написать падающие тесты `UnlockPolicyTest`**

```kotlin
@Test fun `first ever unlock is allowed`()
@Test fun `second unlock within cooldown is denied with remaining ms`()
@Test fun `unlock allowed after cooldown`()
@Test fun `limit reached denies until next local midnight`()
@Test fun `cooldown wins over daily limit`()  // возвращается Cooldown
```

- [ ] **Step 5: Реализовать `UnlockPolicy.check`**

Гранты за сегодня = `createdAt` в тех же локальных сутках (`zone`). Кулдаун: последний по `createdAt`; если `now - last.createdAt < cooldownSec*1000` → `Cooldown(...)`. Иначе, если `grants.size >= maxUnlocksPerDay` за сутки → `DailyLimitReached(следующая полночь)`. Иначе `Allowed`.

- [ ] **Step 6: Написать падающие тесты `NextBoundaryTest`**

```kotlin
@Test fun `session end is the next boundary`()
@Test fun `grant expiry is the next boundary`()
@Test fun `no rules no sessions no grants returns null`()
@Test fun `scheduled start within next 7 days is found`()
```

- [ ] **Step 7: Реализовать `NextBoundary.next`**

Кандидаты: `endAt` сессий > now, `expiresAt` грантов > now, ближайшие `start`/`end` окон правил в следующие 7 дней (перебор по дням, `LocalDate.plusDays`). Вернуть минимум > now.

- [ ] **Step 8: Прогнать все юнит-тесты**

Run: `.\gradlew.bat :app:testDebugUnitTest`
Expected: все PASS.

- [ ] **Step 9: Коммит**

```bash
git add -A
git commit -m "feat: policy engine, unlock policy, next boundary"
```

---

### Task 4: Room — сущности, DAO, база

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/data/db/Entities.kt`
- Create: `app/src/main/java/com/italeex/huiney/data/db/Daos.kt`
- Create: `app/src/main/java/com/italeex/huiney/data/db/HuineyDatabase.kt`
- Test: `app/src/androidTest/java/com/italeex/huiney/data/DatabaseTest.kt`

**Interfaces:**
- Produces: `HuineyDatabase` с DAO `TargetDao`, `RuleDao`, `SessionDao`, `GrantDao`, `NoteDao`, `EventDao`; все методы — `suspend`/`Flow`, возвращают доменные модели (маппинг в `Entities.kt`).

- [ ] **Step 1: Написать instrumented-тест `DatabaseTest` (in-memory Room)**

```kotlin
@Test fun insertTarget_and_readBack()
@Test fun ruleWithTargets_roundTrips()   // RuleDao.upsert(rule, targetIds) → observeRules() содержит targetIds
@Test fun deleteRule_removesCrossRefs()
@Test fun grants_orderedByCreatedAt()
```

`@RunWith(AndroidJUnit4::class)`, `Room.inMemoryDatabaseBuilder(context, HuineyDatabase::class.java).allowMainThreadQueries().build()`, `runBlocking`.

- [ ] **Step 2: Запустить на эмуляторе — FAIL (нет классов)**

```powershell
$env:Path = "C:\Users\i.derkach\AppData\Local\Android\Sdk\platform-tools;" + $env:Path
adb devices
.\gradlew.bat :app:connectedDebugAndroidTest
```
Expected: FAIL — unresolved references. (Если эмулятор не запущен: `& "$env:ANDROID_HOME\emulator\emulator.exe" -avd huiney_api35` и дождаться `adb wait-for-device`.)

- [ ] **Step 3: Написать сущности**

`TargetEntity(id PK autoGenerate, kind TEXT, value TEXT, title TEXT)` с unique index `(kind, value)`. `RuleEntity(id PK, name, enabled: Boolean, daysMask: Int?, startMinute: Int?, endMinute: Int?)`. `RuleTargetCrossRef(ruleId, targetId)` с composite PK и FK на правила (CASCADE). `SessionEntity` + `SessionTargetCrossRef` (то же, CASCADE). `GrantEntity`. `NoteEntity`. `EventEntity`.

- [ ] **Step 4: Написать DAO**

`TargetDao`: `observeAll(): Flow<List<Target>>`, `upsert(target): Long`, `delete(id)`.
`RuleDao`: `observeAll(): Flow<List<Rule>>` (JOIN cross ref, сборка `targetIds` в маппере через intermediate DTO), `getAll(): List<Rule>`, `upsert(rule, targetIds): Long`, `setEnabled(id, Boolean)`, `delete(id)`. Транзакция через `@Transaction`.
`SessionDao`: `observeActive(now): Flow<List<ManualSession>>`, `getActive(now): List<ManualSession>`, `insert(session, targetIds): Long`, `deleteExpired(now)`.
`GrantDao`: `active(now): List<UnlockGrant>`, `allSince(since): List<UnlockGrant>`, `insert(grant)`, `deleteExpired(now)`.
`NoteDao`: `observeAll()`, `insert`, `delete`.
`EventDao`: `observeAll(limit=200)`, `insert`.

- [ ] **Step 5: Написать `HuineyDatabase`**

`@Database(entities = [...], version = 1, exportSchema = false)`, `abstract fun`s для DAO. `@TypeConverters` для `TargetKind`/`UnlockSource` (строкой).

- [ ] **Step 6: Прогнать instrumented-тесты**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest`
Expected: 4 tests PASS.

- [ ] **Step 7: Коммит**

```bash
git add -A
git commit -m "feat: room schema and daos"
```

---

### Task 5: Репозитории и настройки

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/data/Repositories.kt`
- Create: `app/src/main/java/com/italeex/huiney/data/SettingsStore.kt`
- Create: `app/src/main/java/com/italeex/huiney/di/AppContainer.kt`
- Test: `app/src/test/java/com/italeex/huiney/data/SettingsMappingTest.kt`

**Interfaces:**
- Produces:
```kotlin
class SettingsStore(private val dataStore: DataStore<Preferences>) {
  val settings: Flow<PolicySettings>
  suspend fun setUnlockDuration(min: Int); suspend fun setCooldown(sec: Int)
  suspend fun setMaxUnlocksPerDay(n: Int); suspend fun setNotifyPackages(set: Set<String>)
  suspend fun setNotifyUnlockEnabled(enabled: Boolean)
}
class AppContainer(context: Context) {
  val db: HuineyDatabase; val settings: SettingsStore
  val targets: TargetRepository; val rules: RuleRepository; val sessions: SessionRepository
  val grants: UnlockRepository; val notes: NoteRepository; val events: EventRepository
  val policy: PolicyEngineFacade   // evaluate(now) + apply-план
}
```
- `UnlockRepository.grant(now, scopePackage, source, reason, settings): UnlockDecision` — проверяет `UnlockPolicy`, пишет грант и событие, возвращает решение.

- [ ] **Step 1: Написать тест маппинга настроек**

`SettingsMappingTest`: из `Preferences` с ключами `unlock_duration_min=7`, `max_unlocks_per_day=3`, `notify_packages="a;b"` получается `PolicySettings(7, …, 3, setOf("a","b"))`; пустые ключи → значения по умолчанию (5/30/6/Telegram/true).

- [ ] **Step 2: Запустить — FAIL**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.italeex.huiney.data.SettingsMappingTest"`

- [ ] **Step 3: Реализовать `SettingsStore`**

Ключи: `unlock_duration_min`, `unlock_cooldown_sec`, `max_unlocks_per_day`, `notify_packages` (joinToString(";")), `notify_unlock_enabled`. Функция `preferencesToSettings(p: Preferences): PolicySettings` — отдельная, чтобы её тестировать.

- [ ] **Step 4: Реализовать репозитории и `AppContainer`**

Тонкие обёртки над DAO + `System.currentTimeMillis()` и `ZoneId.systemDefault()` только здесь. `RuleRepository.save(rule, targetIds)`, `sessions.start(label, targetIds, durationMin, now)`, `UnlockRepository.grant(...)` пишет `EventLog(UNLOCK_GRANTED / UNLOCK_DENIED)`.

- [ ] **Step 5: Прогнать тесты**

Run: `.\gradlew.bat :app:testDebugUnitTest`
Expected: PASS.

- [ ] **Step 6: Коммит**

```bash
git add -A
git commit -m "feat: repositories and settings store"
```

---

### Task 6: Device Owner — админ, enforcer, suspend

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/admin/HuineyDeviceAdminReceiver.kt`
- Create: `app/src/main/java/com/italeex/huiney/enforcement/Enforcer.kt`
- Create: `app/src/main/java/com/italeex/huiney/enforcement/DeviceOwnerEnforcer.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/res/xml/device_admin.xml`
- Test: `app/src/androidTest/java/com/italeex/huiney/enforcement/DeviceOwnerSuspendTest.kt`

**Interfaces:**
```kotlin
interface Enforcer { fun isAvailable(): Boolean; fun apply(plan: EnforcementPlan) }
class DeviceOwnerEnforcer(context: Context) : Enforcer // suspend дельты, Chrome URLBlocklist, uninstall block
```

- [ ] **Step 1: Написать instrumented-тест suspend**

```kotlin
@Test fun suspendsAndUnsuspendsPackage_whenDeviceOwner() {
    val dpm = context.getSystemService(DevicePolicyManager::class.java)
    assumeTrue(dpm.isDeviceOwnerApp(context.packageName))
    val admin = ComponentName(context, HuineyDeviceAdminReceiver::class.java)
    val target = "com.android.settings" // проверить через PackageManager, что устанавливать не нужно
    // suspend произвольного стороннего пакета: использовать test-only пакет org.italeex.dummy
}
```
Тест использует отдельный тестовый APK-пакет-заглушку, объявленный в `app/src/androidTest/AndroidManifest.xml` как `org.italeex.dummy`? Нельзя объявить чужой пакет тем же APK. Вместо этого: suspend `com.android.chrome`, если установлен, иначе `assumeTrue(false)`; проверить `dpm.isPackageSuspended(...)`, снять suspend.

- [ ] **Step 2: Запустить — FAIL (нет классов)**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*DeviceOwnerSuspendTest"`

- [ ] **Step 3: Написать `HuineyDeviceAdminReceiver` и `device_admin.xml`**

Receiver наследует `DeviceAdminReceiver`, пустое тело. `device_admin.xml` с `<uses-policies><force-lock/><limit-password/></uses-policies>`. Манифест: `<receiver android:name=".admin.HuineyDeviceAdminReceiver" android:permission="android.permission.BIND_DEVICE_ADMIN" android:exported="true">` + intent-filter `DEVICE_ADMIN_ENABLED` + meta-data `android.app.device_admin` → `@xml/device_admin`.

- [ ] **Step 4: Написать `Enforcer` и `DeviceOwnerEnforcer`**

`isAvailable()` = `dpm.isDeviceOwnerApp(context.packageName)`.
`apply(plan)`: хранить `lastSuspended: MutableSet<String>`; suspend = `plan.blockedPackages` (никогда не включать `settings.notifyPackages` — это гарантируется `PolicyEngine`), `dpm.setPackagesSuspended(admin, suspendList, true)`, затем снять suspend с `lastSuspended - blocked`. Chrome: `dpm.setApplicationRestrictions(admin, "com.android.chrome", bundleOf("URLBlocklist" to ArrayList(plan.blockedHosts)))`. `dpm.setUninstallBlocked(admin, context.packageName, true)`. Все вызовы обернуть в `runCatching` и логировать `BlockedOpen`-подобное событие не нужно — только `Log.w`.

- [ ] **Step 5: Прогнать instrumented-тест на эмуляторе с DO**

```powershell
adb shell dpm set-device-owner com.italeex.huiney/.admin.HuineyDeviceAdminReceiver
.\gradlew.bat :app:connectedDebugAndroidTest --tests "*DeviceOwnerSuspendTest"
```
Expected: PASS (или SKIPPED, если DO не выставлен — тест обязан печатать причину именно как skip, не как pass).

- [ ] **Step 6: Коммит**

```bash
git add -A
git commit -m "feat: device owner admin and enforcer"
```

---

### Task 7: Accessibility — оверлей блокировки

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/access/HuineyAccessibilityService.kt`
- Create: `app/src/main/java/com/italeex/huiney/ui/block/BlockActivity.kt`
- Create: `app/src/main/res/xml/accessibility_service_config.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Test: `app/src/androidTest/java/com/italeex/huiney/access/BlockActivityTest.kt`

**Interfaces:**
- Produces: `HuineyAccessibilityService` читает последний `EnforcementPlan` из `AppContainer` (через `PolicyCache`), на `TYPE_WINDOW_STATE_CHANGED` сравнивает `event.packageName` с `blockedPackages + overlayOnlyPackages` и запускает `BlockActivity` с extra `packageName`, если окно принадлежит заблокированному пакету.
- `PolicyCache` — объект-синглтон: `@Volatile var plan: EnforcementPlan?`, `@Volatile var blockedUntil: Long?`.

- [ ] **Step 1: Написать Compose-тест экрана блокировки**

`createAndroidComposeRule<BlockActivity>()` (или `createComposeRule` + вызов `BlockScreen`), проверить: заголовок «Хуйней не занимайся», кнопки «Назад к работе» и «5 минут», поле записки; ввод текста и нажатие «Сохранить и вернуться» вызывает лямбду с текстом (`AtomicReference` в тесте).

- [ ] **Step 2: Запустить — FAIL**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*BlockActivityTest"`

- [ ] **Step 3: Реализовать `BlockActivity` и `BlockScreen`**

`BlockActivity`: `android:launchMode="singleInstance"`, `excludeFromRecents`, тема без заголовка, `showWhenLocked`; в `onCreate` — `setContent { BlockScreen(...) }`. «Назад к работе» → `startActivity(Intent(ACTION_MAIN).addCategory(CATEGORY_HOME).addFlags(FLAG_ACTIVITY_NEW_TASK))` + `finish()`. «5 минут» → `AppContainer.grants.grant(...)` (кнопка), после успеха — `finish()`; отказ — диалог с причиной (`Cooldown` показывает секунды, `DailyLimitReached` — «лимит на сегодня»). Записка → `notes.insert(text)` + `EventLog(NOTE_ADDED)`.
`BlockScreen` — composable с параметрами-лямбдами `onBackToWork`, `onGrantUnlock`, `onSaveNote(text)`, `onCancelCountdown`. Отсчёт 30 сек: `LaunchedEffect` с `delay(1000)` и состоянием `remaining`, кнопка «Отменить».

- [ ] **Step 4: Реализовать `HuineyAccessibilityService` + конфиг**

`accessibility_service_config.xml`: `accessibilityEventTypes="typeWindowStateChanged"`, `canRetrieveWindowContent="false"`, `notificationTimeout="100"`, `accessibilityFeedbackType="feedbackGeneric"`, `canPerformGestures="false"`.
Сервис: в `onAccessibilityEvent` — если `event.eventType == TYPE_WINDOW_STATE_CHANGED`, `pkg = event.packageName?.toString()`, `pkg` в заблокированных и `pkg != packageName` и `BlockActivity` не на переднем плане → `startActivity(Intent(this, BlockActivity::class.java).addFlags(FLAG_ACTIVITY_NEW_TASK).putExtra(EXTRA_PACKAGE, pkg))`. Не блокировать собственную активити и системный UI (`com.android.systemui`).

- [ ] **Step 5: Прогнать тесты**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*BlockActivityTest"` → PASS.

- [ ] **Step 6: Коммит**

```bash
git add -A
git commit -m "feat: accessibility service and block screen"
```

---

### Task 8: Уведомления Telegram → 5 минут

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/notify/NotificationUnlockListener.kt`
- Create: `app/src/main/java/com/italeex/huiney/notify/NotifyUnlockNotifier.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Test: `app/src/test/java/com/italeex/huiney/notify/ShouldOfferUnlockTest.kt`

**Interfaces:**
- Produces: `fun shouldOfferUnlock(now: Long, packageName: String, plan: EnforcementPlan, settings: PolicySettings, grants: List<UnlockGrant>): Boolean` (чистая, тестируется) и `NotifyUnlockNotifier.offer(context, packageName)`.
- Кнопка уведомления → `NotifyUnlockActionReceiver` с action `GRANT_NOTIFICATION_UNLOCK`.

- [ ] **Step 1: Написать юнит-тесты `shouldOfferUnlock`**

```kotlin
@Test fun telegram when blocked_and_no_grant_offers()
@Test fun telegram when grant active_does_not_offer()
@Test fun tiktok_never_offers()
@Test fun notify_disabled_does_not_offer()
```

- [ ] **Step 2: Запустить — FAIL**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "*ShouldOfferUnlockTest"`

- [ ] **Step 3: Реализовать предикат и listener**

`shouldOfferUnlock` = `settings.notifyUnlockEnabled && packageName in settings.notifyPackages && packageName in plan.overlayOnlyPackages && grants.none { it.expiresAt > now && (it.scopePackage == null || it.scopePackage == packageName) }`.

`NotificationUnlockListener` (`BIND_NOTIFICATION_LISTENER_SERVICE`): в `onNotificationPosted` — только `sbn.packageName` из `notifyPackages`, не свои уведомления; вызвать `shouldOfferUnlock` с текущим планом из `PolicyCache` и активными грантами; если true — `NotifyUnlockNotifier.offer(...)` с `PendingIntent` на receiver, `EventLog(NOTIFY_UNLOCK_OFFERED)`. Текст уведомлений не сохранять, `Log` не печатать.

- [ ] **Step 4: Реализовать action receiver**

`grant(...)` на пакет-источник; при `Allowed` — открыть пакет (`packageManager.getLaunchIntentForPackage`), `EventLog(UNLOCK_GRANTED)`; при отказе — уведомление «Лимит разблокировок» / «Подожди N сек».

- [ ] **Step 5: Прогнать тесты**

Run: `.\gradlew.bat :app:testDebugUnitTest` → PASS.

- [ ] **Step 6: Коммит**

```bash
git add -A
git commit -m "feat: telegram notification unlock offers"
```

---

### Task 9: Watchdog, будильники, загрузка

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/enforcement/PlanCalculator.kt`
- Create: `app/src/main/java/com/italeex/huiney/enforcement/WatchdogService.kt`
- Create: `app/src/main/java/com/italeex/huiney/enforcement/AlarmScheduler.kt`
- Create: `app/src/main/java/com/italeex/huiney/enforcement/BootReceiver.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Test: `app/src/androidTest/java/com/italeex/huiney/enforcement/PlanCalculatorTest.kt`

**Interfaces:**
- Produces: `class PlanCalculator(repos, settings, enforcers)` с `suspend fun recomputeAndApply(now: Long): EnforcementPlan`; `AlarmScheduler.scheduleNext(context, at: Long?)`; `WatchdogService.start(context)`.

- [ ] **Step 1: Написать тест `PlanCalculator` с in-memory Room и fake Enforcer**

```kotlin
@Test fun appliesSuspensionForBlockedApp_andOverlayForTelegram()
@Test fun expiryOfGrant_triggersReapply()  // после конца гранта план снова блокирует
```
Fake Enforcer пишет полученные планы в список.

- [ ] **Step 2: Запустить — FAIL**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*PlanCalculatorTest"`

- [ ] **Step 3: Реализовать `PlanCalculator`**

Собрать правила/сессии/цели/гранты/настройки, вызвать `PolicyEngine.evaluate`, сохранить в `PolicyCache`, вызвать `Enforcer.apply` у доступных enforcer'ов, запланировать `NextBoundary.next` через `AlarmScheduler`.

- [ ] **Step 4: Реализовать сервис, будильник, receiver**

`WatchdogService` — foreground (`FOREGROUND_SERVICE_SPECIAL_USE`), уведомление «Huiney следит», `START_STICKY`, при старте `recomputeAndApply`, держит `collect` на объединённом Flow изменений (rules/sessions/grants/settings) и пересчитывает с дебаунсом 200 мс. Разрешение `POST_NOTIFICATIONS` проверить.
`AlarmScheduler` — `AlarmManager.setExactAndAllowWhileIdle(RTC_WAKEUP, at, pendingIntent)` на `WatchdogAlarmReceiver`, который стартует сервис.
`BootReceiver` — на `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `LOCKED_BOOT_COMPLETED` → `WatchdogService.start`.
Манифест: сервис + receivers + permissions `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM`, `QUERY_ALL_PACKAGES`.

- [ ] **Step 5: Прогнать тесты и собрать**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*PlanCalculatorTest"` → PASS.
Run: `.\gradlew.bat :app:assembleDebug` → SUCCESS.

- [ ] **Step 6: Коммит**

```bash
git add -A
git commit -m "feat: watchdog service and alarm scheduling"
```

---

### Task 10: Каркас UI — тема, навигация, главная

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/ui/theme/Theme.kt`
- Create: `app/src/main/java/com/italeex/huiney/ui/HuineyNavHost.kt`
- Create: `app/src/main/java/com/italeex/huiney/ui/home/HomeScreen.kt`, `HomeViewModel.kt`
- Modify: `MainActivity.kt`, `strings.xml`
- Test: `app/src/androidTest/java/com/italeex/huiney/ui/HomeScreenTest.kt`

**Interfaces:**
- Produces: `HomeViewModel(container)` с `data class HomeUiState(val mode: Mode, val blockedNow: Boolean, val blockedUntil: Long?, val targets: List<Target>, val unlockRemainingMs: Long?)`; `enum class Mode { HARD, SOFT }`.
- Навигация: `NavHost` с маршрутами `home`, `rules`, `rules/edit/{id}`, `targets`, `notes`, `log`, `settings`, `onboarding`.

- [ ] **Step 1: Написать Compose-тест главной**

Пустое состояние: текст «Нет блокировки» и кнопки «25 мин» «45 мин» «60 мин» «5 минут». Состояние с блокировкой: «Заблокировано до …» и список целей. Лямбды проверяются через `AtomicReference`.

- [ ] **Step 2: Запустить — FAIL**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*HomeScreenTest"`

- [ ] **Step 3: Реализовать тему и навигацию**

Material 3, `darkColorScheme`/`lightColorScheme`, один акцент. `HuineyNavHost` на `navigation-compose`, стартовый маршрут — `home`, если онбординг не пройден (флаг в DataStore) — `onboarding`.

- [ ] **Step 4: Реализовать `HomeScreen` и `HomeViewModel`**

`HomeScreen(state, onStartSession(minutes), onGrantUnlock, onOpenRules, onOpenTargets, onOpenNotes, onOpenLog, onOpenSettings)`. Статус берётся из `PlanCalculator`/`PolicyCache` через Flow репозиториев. Кнопки сессии вызывают `sessions.start(...)` со всеми целями включённых правил (или выбранными чипами).

- [ ] **Step 5: Прогнать тест**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*HomeScreenTest"` → PASS.

- [ ] **Step 6: Коммит**

```bash
git add -A
git commit -m "feat: theme, navigation and home screen"
```

---

### Task 11: Цели — приложения и сайты

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/ui/targets/TargetsScreen.kt`, `TargetsViewModel.kt`
- Create: `app/src/main/java/com/italeex/huiney/data/InstalledAppsProvider.kt`
- Modify: `strings.xml`
- Test: `app/src/androidTest/java/com/italeex/huiney/ui/TargetsScreenTest.kt`

**Interfaces:**
- Produces: `data class InstalledApp(val packageName: String, val label: String, val icon: Drawable?)`; `InstalledAppsProvider.load(): List<InstalledApp>` через `PackageManager.queryIntentActivities` (launchable), исключая `com.italeex.huiney`.

- [ ] **Step 1: Compose-тест**

Таб «Приложения» показывает переданный список (fake), поиск по подстроке фильтрует, тап по приложению вызывает `onAdd(packageName)`. Таб «Сайты»: ввод `tiktok.com` и кнопка «Добавить» вызывает `onAddSite("tiktok.com")`; пустой ввод игнорируется.

- [ ] **Step 2: Запустить — FAIL**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*TargetsScreenTest"`

- [ ] **Step 3: Реализовать провайдер и экран**

Список установленных — в `Dispatchers.IO`, сортировка по label. Добавление сохраняет `Target(kind = APP, value = packageName, title = label)`, дубликаты игнорируются (unique index + `upsert` с `IGNORE`). Сайт нормализуется: убрать `http(s)://`, `www.`, путь; хранить домен. Пометка в UI: «Сайты работают только в Chrome и только в жёстком режиме».

- [ ] **Step 4: Прогнать тест**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*TargetsScreenTest"` → PASS.

- [ ] **Step 5: Коммит**

```bash
git add -A
git commit -m "feat: targets screen with apps and sites"
```

---

### Task 12: Правила и расписания

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/ui/rules/RulesScreen.kt`, `RuleEditScreen.kt`, `RulesViewModel.kt`
- Modify: `strings.xml`
- Test: `app/src/androidTest/java/com/italeex/huiney/ui/RulesScreenTest.kt`
- Test: `app/src/test/java/com/italeex/huiney/ui/RuleValidationTest.kt`

**Interfaces:**
- Produces: `fun validateRule(name: String, startMinute: Int?, endMinute: Int?, daysMask: Int?): RuleValidation` → `Ok` | `Error(reason)`; `RulesViewModel.save(...)`, `toggle(id)`, `delete(id)`.

- [ ] **Step 1: Юнит-тесты валидации**

```kotlin
@Test fun emptyName_isError()
@Test fun noDaysSelected_isError()
@Test fun startEqualsEnd_isError()
@Test fun validWeekdayWindow_isOk()
```

- [ ] **Step 2: Запустить — FAIL**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "*RuleValidationTest"`

- [ ] **Step 3: Реализовать валидацию и экран списка**

Список: имя, дни (сокр. «Пн Вт …»), окно `09:00–18:00`, Switch вкл/выкл, удаление свайпом. Пустое состояние «Правил нет».

- [ ] **Step 4: Реализовать редактор**

Поля: имя, выбор целей (переиспользовать компонент выбора из Task 11), дни недели (7 чипов), время начала/конца (`TimePickerDialog`), «Сохранить». Секунды не вводятся.

- [ ] **Step 5: Compose-тест списка и редактора**

Список с одним правилом показывает имя и окно; тап по Switch вызывает `onToggle(id)`; в редакторе сохранение с именем и днями вызывает `onSave` с ожидаемыми значениями.

- [ ] **Step 6: Прогнать тесты**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "*RuleValidationTest"` → PASS.
Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*RulesScreenTest"` → PASS.

- [ ] **Step 7: Коммит**

```bash
git add -A
git commit -m "feat: rules list and editor"
```

---

### Task 13: Записки и журнал

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/ui/notes/NotesScreen.kt`, `NotesViewModel.kt`
- Create: `app/src/main/java/com/italeex/huiney/ui/log/LogScreen.kt`, `LogViewModel.kt`
- Modify: `strings.xml`
- Test: `app/src/androidTest/java/com/italeex/huiney/ui/NotesScreenTest.kt`

**Interfaces:**
- Produces: `NotesViewModel.add(text)`, `delete(id)`, `notes: StateFlow<List<Note>>`; `LogViewModel.events: StateFlow<List<EventEntry>>`, `setFilter(type: EventType?)`.

- [ ] **Step 1: Compose-тест записок**

Пустое состояние, добавление текста, удаление по кнопке; формат даты `dd.MM HH:mm`.

- [ ] **Step 2: Запустить — FAIL**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*NotesScreenTest"`

- [ ] **Step 3: Реализовать экраны**

Записки: `LazyColumn` карточек, поле ввода внизу, иконка удаления с подтверждением. Журнал: `LazyColumn`, чипы фильтра (Все/Разблокировки/Записки), человекочитаемые строки событий.

- [ ] **Step 4: Прогнать тест**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*NotesScreenTest"` → PASS.

- [ ] **Step 5: Коммит**

```bash
git add -A
git commit -m "feat: notes and event log screens"
```

---

### Task 14: Настройки и онбординг

**Files:**
- Create: `app/src/main/java/com/italeex/huiney/ui/settings/SettingsScreen.kt`, `SettingsViewModel.kt`
- Create: `app/src/main/java/com/italeex/huiney/ui/onboarding/OnboardingScreen.kt`, `OnboardingViewModel.kt`
- Modify: `strings.xml`
- Test: `app/src/androidTest/java/com/italeex/huiney/ui/OnboardingScreenTest.kt`

**Interfaces:**
- Produces: `OnboardingViewModel.state: StateFlow<OnboardingState>` с `mode`, `accessibilityEnabled`, `notificationAccessEnabled`, `isDeviceOwner`, `adbCommand = "adb shell dpm set-device-owner com.italeex.huiney/.admin.HuineyDeviceAdminReceiver"`, `complete()`.

- [ ] **Step 1: Compose-тест онбординга**

Показывает три пункта прав, кнопку «Скопировать команду», статус «Жёсткий режим» при `isDeviceOwner=true` и «Мягкий режим» иначе; кнопка «Далее» вызывает `onComplete()`.

- [ ] **Step 2: Запустить — FAIL**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*OnboardingScreenTest"`

- [ ] **Step 3: Реализовать онбординг**

Проверки: `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` содержит наш сервис, `NotificationManagerCompat.getEnabledListenerPackages`, `DevicePolicyManager.isDeviceOwnerApp`. Кнопки открывают системные экраны настроек. Команда копируется в буфер. Объяснение HyperOS: «выйти из аккаунтов, отключить клоны, включить USB-отладку (безопасность)».

- [ ] **Step 4: Реализовать настройки**

Числовые поля/слайдеры для длительности (1–60 мин), кулдауна (0–600 сек), лимита (0–50 в день); switch уведомлений; список пакетов для уведомлений (по умолчанию Telegram, можно добавить из установленных); текущий режим; кнопка «Снять Device Owner» с диалогом и `dpm.clearDeviceOwnerApp` («необратимо, разблокирует всё»).

- [ ] **Step 5: Прогнать тесты**

Run: `.\gradlew.bat :app:connectedDebugAndroidTest --tests "*OnboardingScreenTest"` → PASS.

- [ ] **Step 6: Коммит**

```bash
git add -A
git commit -m "feat: settings and onboarding"
```

---

### Task 15: Сквозная проверка на эмуляторе

**Files:**
- Modify: `vault/Тестирование.md` (отметки пунктов), `vault/Журнал/2026-12-16.md`
- Create: `scripts/install-emulator.ps1`

**Interfaces:**
- Produces: скрипт `scripts/install-emulator.ps1` — собирает, ставит APK, провижинит DO, запускает приложение; повторяемый.

- [ ] **Step 1: Написать скрипт `install-emulator.ps1`**

```powershell
$ErrorActionPreference = 'Stop'
$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot'
$env:ANDROID_HOME = 'C:\Users\i.derkach\AppData\Local\Android\Sdk'
$env:Path = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;" + $env:Path
adb wait-for-device
& "$PSScriptRoot\..\gradlew.bat" :app:assembleDebug
adb install -r -t "$PSScriptRoot\..\app\build\outputs\apk\debug\app-debug.apk"
adb shell dpm set-device-owner com.italeex.huiney/.admin.HuineyDeviceAdminReceiver
adb shell am start -n com.italeex.huiney/.MainActivity
```

- [ ] **Step 2: Прогнать скрипт на `huiney_api35`**

Run: `powershell -ExecutionPolicy Bypass -File scripts\install-emulator.ps1`
Expected: `Success: Active admin and device owner set …`, приложение открылось.

- [ ] **Step 3: Пройти чек-лист из `vault/Тестирование.md` (жёсткий режим)**

Проверить suspend TikTok-заглушки (если нет — `com.google.android.youtube` на образе google_apis), отсутствие suspend для `com.android.chrome`, Chrome `URLBlocklist` через `adb shell dumpsys device_policy | findstr -i "URLBlocklist"`, оверлей на Telegram, уведомление-предложение, перезагрузку, force stop, истечение сессии. Отметить в vault.

- [ ] **Step 4: Закоммитить результаты и наблюдения**

```bash
git add -A
git commit -m "test: emulator end-to-end checklist results"
git push
```

---

### Task 16: Подготовка к Xiaomi 14T и инструкция

**Files:**
- Create: `vault/Установка на телефон.md`
- Create: `scripts/install-device.ps1`
- Modify: `vault/Home.md`

- [ ] **Step 1: Написать `scripts/install-device.ps1`**

То же, что эмуляторный скрипт, но с предварительной проверкой аккаунтов: `adb shell dumpsys account | Select-String "Account {"`, предупреждение «выйди из всех аккаунтов и удали клоны»; при `Success` — включить автозапуск и «Без ограничений» инструкцией на экране.

- [ ] **Step 2: Написать `vault/Установка на телефон.md`**

Шаги: включить «Для разработчиков», «USB-отладка», «USB-отладка (настройки безопасности)»; подключить; `adb devices`; выйти из Mi/Google; `pm list users` / `pm remove-user N`; запустить `install-device.ps1`; что делать при «already some accounts»; как откатиться (`dpm remove-active-admin`); что мягкий режим — честный fallback.

- [ ] **Step 3: Обновить `Home.md` и `Журнал`, закоммитить**

```bash
git add -A
git commit -m "docs: device installation guide"
git push
```
