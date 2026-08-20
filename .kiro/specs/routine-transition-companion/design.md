# Design Document

## Overview

The Routine & Transition Companion is a native Android application written in **Kotlin** with a **Jetpack Compose** UI, following an **MVVM** architecture. All schedules, app rules, and social scripts are stored on-device in a **Room** database (the `Local_Store`). App-launch gating is achieved through a background detection layer built on an **Accessibility Service** with a **UsageStatsManager** fallback, and the app can optionally run as the device **home launcher**. When a `Distracting_App` is opened outside its allowed window, a foreground **overlay service** (using the `SYSTEM_ALERT_WINDOW` permission) draws a calm full-screen `Soft_Block_Screen`. Transition warnings are scheduled via `WorkManager`/`AlarmManager` and delivered as notifications plus optional `TextToSpeech`. Cloud synchronization is an optional, toggleable secondary layer that never replaces the local store.

The design goals, in priority order:

1. **Reliability offline** — the local Room database is the source of truth; the app is fully usable with no network.
2. **Calm, non-punitive gating** — the soft block reminds and delays but never hard-locks the user out.
3. **Low-stimulus accessibility** — high contrast, limited palette, large touch targets, no flashing.
4. **Clear role separation** — a PIN-protected `Caregiver_Mode` for setup and a simplified `User_Mode` for daily use.

### Technology Stack

| Concern | Choice |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM (ViewModel + StateFlow), unidirectional data flow |
| Persistence | Room (SQLite) |
| Dependency Injection | Hilt |
| Background work | WorkManager + AlarmManager + foreground `Service` |
| App detection | AccessibilityService, UsageStatsManager, optional HOME launcher |
| Overlay | Foreground `Service` + `WindowManager` (`TYPE_APPLICATION_OVERLAY`) |
| Speech | Android `TextToSpeech` |
| Optional sync | Retrofit/OkHttp client behind a repository interface (secondary) |

---

## Architecture

### High-Level Component Architecture

```
┌───────────────────────────────────────────────────────────────────────┐
│                         Presentation (Jetpack Compose)                  │
│                                                                         │
│  User_Mode                              Caregiver_Mode (PIN-gated)      │
│  ┌────────────┐ ┌────────────────┐      ┌──────────────┐ ┌───────────┐ │
│  │ HomeView   │ │ SocialScript   │      │ ScheduleEdit │ │ AppRules  │ │
│  │ Screen     │ │ Library Screen │      │ Screen       │ │ Screen    │ │
│  └─────┬──────┘ └───────┬────────┘      └──────┬───────┘ └─────┬─────┘ │
│        │                │                      │               │       │
│  ┌─────┴────────────────┴──────────────────────┴───────────────┴─────┐ │
│  │                        ViewModels (StateFlow)                      │ │
│  │  HomeVM · ScheduleVM · AppRulesVM · SocialScriptVM · SettingsVM ·  │ │
│  │  PermissionVM · RoleVM                                             │ │
│  └─────────────────────────────┬─────────────────────────────────────┘ │
└────────────────────────────────┼───────────────────────────────────────┘
                                  │
┌─────────────────────────────────┴──────────────────────────────────────┐
│                             Domain Layer                                 │
│  Use cases / services (pure Kotlin, unit-testable):                      │
│  · GateDecisionEngine   (allow vs soft-block)                            │
│  · ScheduleConflictDetector (overlap detection)                          │
│  · CurrentBlockResolver (which block is "now")                           │
│  · TransitionWarningScheduler                                            │
│  · RoleGuard / PinVerifier                                               │
│  · PermissionEvaluator                                                   │
└─────────────────────────────────┬────────────────────────────────────────┘
                                  │
┌─────────────────────────────────┴──────────────────────────────────────┐
│                          Data Layer (Repositories)                       │
│  ScheduleRepository · AppRuleRepository · SocialScriptRepository ·       │
│  SettingsRepository · SyncRepository (optional)                          │
│         │                                        │                       │
│   ┌─────┴───────────┐                     ┌──────┴───────────┐           │
│   │  Room DAOs      │                     │ Cloud_Sync (opt) │           │
│   │  (Local_Store)  │                     │ Retrofit/OkHttp  │           │
│   └─────────────────┘                     └──────────────────┘           │
└──────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────────────────────────────────────────────────────┐
│                    Background / System Integration Layer                    │
│  ┌──────────────────────┐   ┌────────────────────┐   ┌──────────────────┐ │
│  │ AppDetectionService  │   │ SoftBlockOverlay   │   │ TransitionWarning│ │
│  │ (AccessibilityService│──▶│ Service            │   │ Worker / Receiver│ │
│  │  + UsageStats poll)  │   │ (SYSTEM_ALERT_WIN) │   │ (WorkManager/    │ │
│  └──────────┬───────────┘   └─────────┬──────────┘   │  AlarmManager)   │ │
│             │                         │              └────────┬─────────┘ │
│             ▼                         ▼                       ▼           │
│      GateDecisionEngine        WindowManager overlay    NotificationMgr + │
│                                (Compose in overlay)     TextToSpeech      │
│  ┌──────────────────────┐   ┌────────────────────┐                        │
│  │ HomeLauncherActivity │   │ BootCompleted      │                        │
│  │ (HOME intent-filter) │   │ Receiver           │                        │
│  └──────────────────────┘   └────────────────────┘                        │
└──────────────────────────────────────────────────────────────────────────┘
```

### Module / Package Structure

```
com.rtc.companion
├── RtcApplication.kt                 // Hilt @HiltAndroidApp, TTS init, DB bootstrap
├── di/                               // Hilt modules (DatabaseModule, RepositoryModule…)
├── data/
│   ├── local/
│   │   ├── RtcDatabase.kt            // @Database (Room)
│   │   ├── entity/                   // ScheduleEntity, TimeBlockEntity, …
│   │   ├── dao/                      // ScheduleDao, TimeBlockDao, AppRuleDao, …
│   │   └── seed/BuiltInScripts.kt    // built-in Social_Scripts
│   ├── remote/                       // optional cloud sync (Retrofit API, DTOs)
│   └── repository/                   // *RepositoryImpl
├── domain/
│   ├── model/                        // domain models (Schedule, TimeBlock, …)
│   ├── repository/                   // repository interfaces
│   └── usecase/                      // GateDecisionEngine, ConflictDetector, …
├── detection/
│   ├── AppDetectionAccessibilityService.kt
│   ├── UsageStatsPoller.kt
│   ├── DetectionSourceResolver.kt
│   └── BootCompletedReceiver.kt
├── overlay/
│   ├── SoftBlockOverlayService.kt    // foreground service + WindowManager
│   └── SoftBlockContent.kt           // Compose UI hosted in the overlay
├── warning/
│   ├── TransitionWarningScheduler.kt
│   ├── TransitionWarningWorker.kt
│   └── TtsController.kt
├── permission/
│   ├── PermissionManager.kt
│   └── PermissionEvaluator.kt        // pure logic
├── ui/
│   ├── theme/                        // low-stimulus Material 3 theme, palette
│   ├── user/                         // HomeView, SocialScriptLibrary, …
│   ├── caregiver/                    // ScheduleEdit, AppRules, Settings, PIN
│   └── common/                       // shared composables (LargeButton, BlockCard)
└── launcher/
    └── HomeLauncherActivity.kt       // optional HOME category activity
```

### MVVM Data Flow

- **View (Compose)** collects immutable UI state from a **ViewModel** exposed as `StateFlow<UiState>` and emits user intents as function calls.
- **ViewModel** invokes **domain use cases**, which read/write through **repository interfaces**.
- **Repositories** wrap **Room DAOs** (returning `Flow` for reactive reads) and, when enabled, the **cloud sync** client.
- Background services communicate their results into the app via repositories and the notification/overlay system, keeping the detection/gating logic in testable pure functions.

---

## App Launch Detection Layer

Detecting which app is in the foreground on modern Android requires elevated access; there is no single public API guaranteed on all OEMs. The design uses two complementary sources plus an optional launcher.

### Detection sources

1. **Accessibility Service (primary).** `AppDetectionAccessibilityService` subscribes to `TYPE_WINDOW_STATE_CHANGED` events. Each event carries the `packageName` of the window gaining focus, giving near-real-time foreground detection with the lowest latency. Requires the user to enable the service under Accessibility settings.

2. **UsageStatsManager (fallback).** When the Accessibility Service is disabled but Usage Access is granted, `UsageStatsPoller` queries recent `UsageEvents` (filtering `MOVE_TO_FOREGROUND` / `ACTIVITY_RESUMED`) on a short interval from the foreground detection service to determine the most recent foreground package. Higher latency than accessibility, but works without accessibility.

3. **Custom home launcher (optional).** `HomeLauncherActivity` declares an intent filter for `android.intent.category.HOME` + `DEFAULT`. When the user sets the app as the default launcher, the app owns the home screen and observes app starts as the launch surface, reinforcing detection and enabling the `Home_View` on the HOME control.

### Source selection (fallback logic)

`DetectionSourceResolver` chooses the active source purely from permission state (Requirement 5.4):

```kotlin
enum class DetectionSource { ACCESSIBILITY, USAGE_STATS, NONE }

fun resolveSource(state: PermissionState): DetectionSource = when {
    state.accessibilityEnabled -> DetectionSource.ACCESSIBILITY
    state.usageAccessGranted   -> DetectionSource.USAGE_STATS
    else                       -> DetectionSource.NONE
}
```

### Detection-to-decision flow

```
Foreground package detected (Accessibility event OR UsageStats poll)
        │
        ▼
Is package a Distracting_App?  ──no──▶ ignore (allow)
        │ yes
        ▼
GateDecisionEngine.decide(pkg, now, rules, schedule)
        │
   ┌────┴─────────────────────────┐
   ▼                              ▼
ALLOW (time inside an          SOFT_BLOCK (time outside all
assigned Time_Block)           assigned Time_Blocks)
   │                              │
   ▼                              ▼
do nothing                    start SoftBlockOverlayService(currentBlockTitle)
```

### Persistence across restarts

The detection component runs as a **foreground `Service`** (with an ongoing low-priority notification) so the OS is less likely to kill it, and a `BootCompletedReceiver` (`RECEIVE_BOOT_COMPLETED`) restarts it after reboot when the required permissions are granted (Requirement 5.5). The Accessibility Service is itself system-managed and re-binds automatically when enabled.

---

## Soft-Block Overlay

### Mechanism

`SoftBlockOverlayService` is a foreground service that draws a full-screen window using `WindowManager` with layout type `TYPE_APPLICATION_OVERLAY`, gated on the `SYSTEM_ALERT_WINDOW` ("Display over other apps") permission. The overlay hosts a Compose UI via a `ComposeView` attached to a `LifecycleOwner`/`SavedStateRegistryOwner`-capable window wrapper.

The overlay is intentionally **soft**: it covers the distracting app and delays the user, but always allows continuing. It is not a `FLAG_SECURE` kiosk lock.

```kotlin
class SoftBlockOverlayService : LifecycleService() {
    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null

    override fun onStartCommand(intent: Intent, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildQuietNotification())
        val blockTitle = intent.getStringExtra(EXTRA_CURRENT_BLOCK_TITLE).orEmpty()
        val delaySeconds = intent.getIntExtra(EXTRA_DELAY_SECONDS, DEFAULT_DELAY)
        showOverlay(blockTitle, delaySeconds)
        return START_NOT_STICKY
    }

    private fun showOverlay(blockTitle: String, delaySeconds: Int) {
        val params = WindowManager.LayoutParams(
            MATCH_PARENT, MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            FLAG_NOT_TOUCH_MODAL or FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE
        )
        overlayView = buildComposeOverlay(blockTitle, delaySeconds,
            onReturnHome = { goHomeAndDismiss() },
            onContinue   = { dismiss() }
        )
        windowManager.addView(overlayView, params)
    }
}
```

### Soft-block screen contents (Requirement 6)

- **Reminder:** large text showing the title of the current `Time_Block` (6.2).
- **Delay:** the continue control is disabled until a configurable delay elapses; a calm countdown communicates remaining time (6.3, 6.6). Delay duration comes from `SettingsRepository`.
- **Return home:** dismisses the overlay and launches `HomeLauncherActivity` / brings `Home_View` forward (6.4).
- **Continue anyway:** enabled only after the delay; dismisses the overlay and lets the user proceed to the distracting app (6.5).

### Delay state logic (pure, testable)

```kotlin
data class SoftBlockState(val delaySeconds: Int, val elapsedSeconds: Int) {
    val continueEnabled: Boolean get() = elapsedSeconds >= delaySeconds
    val remainingSeconds: Int get() = (delaySeconds - elapsedSeconds).coerceAtLeast(0)
}
```

---

## Permission Management Flow

`PermissionManager` orchestrates the four required capabilities; `PermissionEvaluator` is a pure function that maps the current permission set to feature availability.

| Permission | How requested | Feature gated |
| --- | --- | --- |
| Usage Access (`PACKAGE_USAGE_STATS`) | `Settings.ACTION_USAGE_ACCESS_SETTINGS` | Fallback detection |
| Accessibility Service | `Settings.ACTION_ACCESSIBILITY_SETTINGS` | Primary detection |
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | `Settings.ACTION_MANAGE_OVERLAY_PERMISSION` | Soft-block overlay |
| Notifications (`POST_NOTIFICATIONS`, API 33+) | runtime permission request | Transition warnings |

### First-run guided flow (Requirement 1)

```
First launch
   │
   ▼
Create Caregiver PIN (Req 2.5)
   │
   ▼
Permission wizard (one step per capability):
   Usage Access → Accessibility → Overlay → Notifications
   Each step: explain why → button opens the matching Android settings screen (1.5)
   │
   ▼
On return to app (onResume): PermissionManager re-checks all statuses (1.7)
   │
   ▼
Show which features are unavailable while any permission is missing (1.6)
```

### Permission evaluation (pure logic)

```kotlin
data class PermissionState(
    val usageAccessGranted: Boolean,
    val accessibilityEnabled: Boolean,
    val overlayGranted: Boolean,
    val notificationsGranted: Boolean
)

enum class Feature { DETECTION, SOFT_BLOCK, TRANSITION_WARNINGS }

fun availableFeatures(state: PermissionState): Set<Feature> = buildSet {
    if (state.accessibilityEnabled || state.usageAccessGranted) add(Feature.DETECTION)
    if (state.overlayGranted && (state.accessibilityEnabled || state.usageAccessGranted))
        add(Feature.SOFT_BLOCK)
    if (state.notificationsGranted) add(Feature.TRANSITION_WARNINGS)
}
```

Re-checking happens in `onResume` of the hosting screen so returning from Android settings immediately refreshes the displayed state (1.7).

---

## Two-Role Model

`RoleGuard` and `PinVerifier` enforce the separation between `Caregiver_Mode` and `User_Mode` (Requirement 2).

```kotlin
enum class Role { USER, CAREGIVER }

class PinVerifier(private val settings: SettingsRepository) {
    // PIN is stored as a salted hash, never in plaintext.
    suspend fun verify(entered: String): Boolean =
        settings.caregiverPinHash()?.let { stored -> Hash.matches(entered, stored) } ?: false
}

class RoleGuard(private var role: Role = Role.USER) {
    fun enterCaregiver(pinOk: Boolean): Role {
        if (pinOk) role = Role.CAREGIVER
        return role                     // stays USER if PIN wrong (2.4)
    }
    fun exitCaregiver(): Role { role = Role.USER; return role }   // (2.7)

    fun canEditSchedulesAndRules(): Boolean = role == Role.CAREGIVER  // (2.6)
}
```

- Default mode after setup is `User_Mode` (2.2).
- Requesting `Caregiver_Mode` prompts for the PIN (2.3); wrong PIN denies and stays in `User_Mode` (2.4).
- First-time setup requires creating a PIN (2.5).
- All schedule/app-rule/social-script editing routes are guarded by `canEditSchedulesAndRules()` (2.6).

---

## Schedule Planning

### Conflict / overlap detection (Requirement 3.6)

Two half-open intervals `[startA, endA)` and `[startB, endB)` overlap iff `startA < endB && startB < endA`. `ScheduleConflictDetector` checks a candidate block against all others in the schedule (excluding itself when editing):

```kotlin
fun overlaps(a: TimeBlock, b: TimeBlock): Boolean =
    a.startMinutes < b.endMinutes && b.startMinutes < a.endMinutes

fun conflicts(candidate: TimeBlock, existing: List<TimeBlock>): List<TimeBlock> =
    existing.filter { it.id != candidate.id && overlaps(candidate, it) }
```

Saving is blocked while `conflicts(...)` is non-empty; the UI shows a conflict message and requires resolution (3.6).

### Editing operations

Create/edit/delete/reorder map to DAO operations (3.1–3.5). Reorder updates a persisted `position` field and preserves the set of blocks. Times are stored as minutes-from-midnight for simple, timezone-free comparison. Saving persists to the local store before returning (3.7, 11.4).

---

## App Categorization and Rules

- `Caregiver_Mode` lists installed apps via `PackageManager.getInstalledApplications` (filtered to launchable, non-system where appropriate) (4.1).
- Marking/unmarking a `Distracting_App` toggles a `DistractingAppEntity` row (4.2, 4.3).
- Assigning allowed windows creates `AppRuleEntity` rows linking a distracting app to one or more `Time_Blocks` (4.4).
- An app with no assigned blocks is allowed in no block — the empty-set case handled directly by the gate engine (4.5).

### Gate decision engine (Requirements 4.5, 5.2, 5.3, 6.1, 6.7)

```kotlin
enum class GateDecision { ALLOW, SOFT_BLOCK }

class GateDecisionEngine {
    fun decide(
        pkg: String,
        nowMinutes: Int,
        distractingApps: Set<String>,
        allowedBlocksByApp: Map<String, List<TimeBlock>>,
    ): GateDecision {
        if (pkg !in distractingApps) return GateDecision.ALLOW          // not distracting
        val allowedBlocks = allowedBlocksByApp[pkg].orEmpty()           // empty ⇒ never allowed (4.5)
        val insideAllowed = allowedBlocks.any { b ->
            nowMinutes >= b.startMinutes && nowMinutes < b.endMinutes
        }
        return if (insideAllowed) GateDecision.ALLOW else GateDecision.SOFT_BLOCK
    }
}
```

---

## Transition Warnings and TTS

### Scheduling

`TransitionWarningScheduler` computes, for the active schedule, the moment `leadTime` minutes before each `Time_Block` start, and schedules a `TransitionWarningWorker` (WorkManager) or exact `AlarmManager` alarm for each. Rescheduling occurs whenever the schedule or lead-time setting changes and on boot.

### Warning issuance logic (Requirement 7)

```kotlin
data class TransitionWarning(val nextTitle: String, val remainingMinutes: Int)

class TransitionWarningEvaluator {
    // Returns a warning iff a transition is within leadTime and not already issued.
    fun due(
        nowMinutes: Int,
        leadTimeMinutes: Int,
        blocks: List<TimeBlock>,
        alreadyIssuedBlockIds: Set<Long>,
    ): TransitionWarning? {
        val next = blocks
            .filter { it.startMinutes > nowMinutes && it.id !in alreadyIssuedBlockIds }
            .minByOrNull { it.startMinutes } ?: return null
        val remaining = next.startMinutes - nowMinutes
        return if (remaining in 1..leadTimeMinutes)
            TransitionWarning(next.title, remaining) else null
    }
}
```

- At most one warning per transition, tracked by `alreadyIssuedBlockIds` (7.6).
- The warning text states remaining time and the next block title (7.3).
- Configurable lead time via `Caregiver_Mode` (7.5).

### TTS gating and fallback (Requirements 7.4, 7.7, 8)

```kotlin
data class TtsSettings(val enabled: Boolean, val muted: Boolean, val engineAvailable: Boolean)

class TtsController(private val tts: TextToSpeech?) {
    fun outputMode(s: TtsSettings): OutputMode = when {
        !s.engineAvailable        -> OutputMode.VISUAL_ONLY        // (7.7)
        s.enabled && !s.muted     -> OutputMode.VISUAL_AND_SPEECH  // (8.2)
        else                      -> OutputMode.VISUAL_ONLY        // (8.5)
    }
}
enum class OutputMode { VISUAL_ONLY, VISUAL_AND_SPEECH }
```

Every warning is always delivered as a visual notification; speech is added only when the output mode includes it. `Caregiver_Mode` enables/disables TTS (8.3); `User_Mode` exposes a mute control (8.4).

---

## Home View and Launcher Behavior

`HomeView` (Compose) subscribes to `HomeViewModel`, which combines the active schedule with a ticking clock to resolve the current block.

### Current block resolution (Requirements 9.3, 9.7)

```kotlin
class CurrentBlockResolver {
    fun current(nowMinutes: Int, blocks: List<TimeBlock>): TimeBlock? =
        blocks.firstOrNull { nowMinutes >= it.startMinutes && nowMinutes < it.endMinutes }
}
```

A time source (`Flow` emitting on the minute) drives recomposition so the highlighted block updates when the clock crosses a boundary (9.7).

### Home view content

- Large, readable current-activity title (9.1).
- Ordered day sequence of blocks with the current one visually highlighted (9.2, 9.3).
- Access to the `Social_Script_Library` (9.5).
- Low-stimulus: no animations, no flashing, no dense text (9.6, 13.4, 13.6).

### Launcher behavior

`HomeLauncherActivity` declares:

```xml
<activity android:name=".launcher.HomeLauncherActivity" android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.HOME" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>
```

When the user selects the app as the default launcher, pressing HOME presents the `Home_View` (9.4).

---

## Social Scripts

- Built-in scripts are seeded into Room on first launch from `BuiltInScripts` (10.1).
- `Caregiver_Mode` creates/edits/deletes custom scripts with a title and ordered steps (10.2–10.4).
- `User_Mode` lists available scripts and renders steps in high-contrast, readable text (10.5, 10.6).
- Saving persists to the local store (10.7).

`SocialScriptEntity` distinguishes built-in from custom via an `isBuiltIn` flag; built-in scripts are not deletable through the caregiver UI.

---

## Data Models (Room)

### Entities

```kotlin
@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isActive: Boolean = false
)

@Entity(
    tableName = "time_blocks",
    foreignKeys = [ForeignKey(
        entity = ScheduleEntity::class,
        parentColumns = ["id"], childColumns = ["scheduleId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("scheduleId")]
)
data class TimeBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduleId: Long,
    val title: String,
    val startMinutes: Int,   // minutes from midnight
    val endMinutes: Int,
    val position: Int        // ordering within the schedule
)

@Entity(tableName = "distracting_apps")
data class DistractingAppEntity(
    @PrimaryKey val packageName: String,
    val label: String
)

@Entity(
    tableName = "app_rules",
    primaryKeys = ["packageName", "timeBlockId"],
    foreignKeys = [
        ForeignKey(DistractingAppEntity::class, ["packageName"], ["packageName"], onDelete = CASCADE),
        ForeignKey(TimeBlockEntity::class, ["id"], ["timeBlockId"], onDelete = CASCADE)
    ],
    indices = [Index("timeBlockId")]
)
data class AppRuleEntity(
    val packageName: String,   // Distracting_App
    val timeBlockId: Long      // allowed Time_Block
)

@Entity(tableName = "social_scripts")
data class SocialScriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val steps: List<String>,   // via TypeConverter
    val isBuiltIn: Boolean = false
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 0,          // single-row settings
    val caregiverPinHash: String?,
    val softBlockDelaySeconds: Int = 15,
    val transitionLeadTimeMinutes: Int = 5,
    val ttsEnabled: Boolean = true,
    val ttsMuted: Boolean = false,
    val cloudSyncEnabled: Boolean = false
)
```

### DAOs

```kotlin
@Dao interface ScheduleDao {
    @Insert(onConflict = REPLACE) suspend fun upsert(s: ScheduleEntity): Long
    @Query("SELECT * FROM schedules WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<ScheduleEntity?>
    @Query("SELECT * FROM schedules WHERE id = :id") suspend fun byId(id: Long): ScheduleEntity?
}

@Dao interface TimeBlockDao {
    @Upsert suspend fun upsert(block: TimeBlockEntity): Long
    @Delete suspend fun delete(block: TimeBlockEntity)
    @Query("SELECT * FROM time_blocks WHERE scheduleId = :sid ORDER BY position")
    fun observeForSchedule(sid: Long): Flow<List<TimeBlockEntity>>
}

@Dao interface AppRuleDao {
    @Upsert suspend fun upsert(rule: AppRuleEntity)
    @Query("DELETE FROM app_rules WHERE packageName = :pkg") suspend fun clearFor(pkg: String)
    @Query("SELECT timeBlockId FROM app_rules WHERE packageName = :pkg")
    suspend fun allowedBlockIds(pkg: String): List<Long>
}

@Dao interface DistractingAppDao {
    @Upsert suspend fun upsert(app: DistractingAppEntity)
    @Delete suspend fun delete(app: DistractingAppEntity)
    @Query("SELECT * FROM distracting_apps") fun observeAll(): Flow<List<DistractingAppEntity>>
}

@Dao interface SocialScriptDao {
    @Upsert suspend fun upsert(script: SocialScriptEntity): Long
    @Query("DELETE FROM social_scripts WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: Long)
    @Query("SELECT * FROM social_scripts ORDER BY isBuiltIn DESC, title")
    fun observeAll(): Flow<List<SocialScriptEntity>>
}

@Dao interface SettingsDao {
    @Upsert suspend fun upsert(settings: SettingsEntity)
    @Query("SELECT * FROM settings WHERE id = 0") fun observe(): Flow<SettingsEntity?>
    @Query("SELECT * FROM settings WHERE id = 0") suspend fun get(): SettingsEntity?
}
```

### Entity–Relationship Diagram

```
Schedule 1───∞ TimeBlock ∞───∞ DistractingApp
                  │  (via AppRule join table:                )
                  └──(AppRule.timeBlockId, AppRule.packageName)

SocialScript  (standalone; isBuiltIn flag)
Settings      (single row: PIN hash, delays, TTS flags, sync flag)
```

`AppRule` is the many-to-many join between `DistractingApp` and `TimeBlock`, expressing "this app is allowed in these blocks."

---

## Optional Cloud Synchronization

Cloud sync is a **secondary, toggleable** layer behind `SyncRepository`; the Room `Local_Store` is always authoritative.

```kotlin
interface SyncRepository {
    suspend fun sync(): SyncResult   // pushes/pulls local snapshot
}
sealed interface SyncResult { object Success : SyncResult; data class Failure(val message: String) : SyncResult }
```

- Caregiver enables/disables sync (12.1); disabled means local-only operation (12.3).
- When enabled, a `SyncWorker` (WorkManager, network-constrained) mirrors local data to the backend (12.2).
- On failure, local data is untouched and a status message is surfaced (12.4).

The remote backend and auth are intentionally abstracted; the app must never block local functionality on sync availability (11.2).

---

## Accessibility and Low-Stimulus Design

| Requirement | Design measure |
| --- | --- |
| 13.1 WCAG 2.1 AA contrast | Theme tokens chosen so text/background pairs meet ≥ 4.5:1 (normal) / 3:1 (large). Verified via contrast checks. |
| 13.2 ≤ 4 primary colors in User_Mode | `UserModeTheme` exposes a palette object with exactly 4 primary colors; enforced by a static test on palette size. |
| 13.3 ≥ 48dp touch targets | Shared `LargeButton`/interactive composables apply `Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)`; static constant check. |
| 13.4 No flashing / rapid change | No blinking/looping animations; block transitions use no animation or a single calm crossfade at most. |
| 13.5 Sufficient spacing | Consistent spacing scale (≥ 8dp gaps, ≥ 48dp target separation) via a shared layout module. |
| 13.6 Concise text | User_Mode content uses short lines and step lists rather than paragraphs. |

---

## Error Handling

| Scenario | Handling |
| --- | --- |
| Required permission revoked at runtime | Feature disabled; `Home_View`/setup surfaces the missing permission and a settings shortcut (1.5, 1.6). |
| Accessibility Service killed by OS | UsageStatsManager fallback continues detection when usage access is granted (5.4). |
| Overlay permission missing when soft block should show | Detection still runs; soft block is skipped and the missing-permission state is shown; app never crashes. |
| Detection service killed / device reboot | Foreground service + `BootCompletedReceiver` restart detection when permissions allow (5.5). |
| TTS engine unavailable / init failure | Fall back to visual-only notification (7.7). |
| Schedule overlap on save | Save blocked, conflict message shown, resolution required (3.6). |
| Cloud sync failure | Local data retained, error status shown; retried later by WorkManager (12.4). |
| Wrong caregiver PIN | Access denied, remains in User_Mode; no lockout of daily use (2.4). |
| Room migration failure | Versioned migrations; destructive fallback only as a last resort with a warning, never silently dropping user schedules. |

---

## Testing Strategy

**Dual approach:**

- **Property-based tests** (≥ 100 iterations each) validate the pure domain logic: `GateDecisionEngine`, `ScheduleConflictDetector`, `CurrentBlockResolver`, `TransitionWarningEvaluator`, `PinVerifier`/`RoleGuard`, `PermissionEvaluator`, `TtsController`, and repository round-trips. Recommended library: **jqwik** (JVM) for domain modules, with Room DAO round-trips exercised via an in-memory database.
- **Example / edge-case unit tests** cover seeding of built-in scripts, empty schedules, gap-time (no current block), and boundary times (start inclusive, end exclusive).
- **Integration / instrumented tests** cover system-level behaviors that are not input-varying: launching the correct settings intents, service restart after simulated boot, the HOME intent filter, and overlay window creation.
- **Smoke / static checks** cover the accessibility constraints (palette size ≤ 4, minimum touch-target constants), with manual contrast verification.

Property tests must be tagged: **Feature: routine-transition-companion, Property {n}: {property_text}**.

---

## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system — essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Property 1: PIN verification governs caregiver access

For any stored caregiver PIN and any entered PIN, access to `Caregiver_Mode` is granted if and only if the entered PIN matches the stored PIN; when it does not match, the mode remains `User_Mode`.

**Validates: Requirements 2.3, 2.4**

### Property 2: User_Mode blocks editing

For any editing action targeting schedules, app rules, or social scripts, the role guard permits the action if and only if the current role is `Caregiver`.

**Validates: Requirements 2.6**

### Property 3: Persistence round-trip

For any valid entity (Schedule, Time_Block, App_Rule, or Social_Script), inserting it into the Local_Store and then querying it back returns an equivalent entity.

**Validates: Requirements 3.7, 4.6, 10.7, 11.1, 11.4**

### Property 4: Overlap conflict detection

For any set of existing Time_Blocks and any candidate Time_Block, the conflict detector reports a conflict if and only if the candidate's half-open time interval intersects the interval of at least one other block.

**Validates: Requirements 3.6**

### Property 5: Gate decision correctness

For any foreground application, set of Distracting_Apps, mapping of allowed Time_Blocks per app, and current time, the engine returns SOFT_BLOCK if and only if the application is a Distracting_App and the current time lies within none of its assigned allowed Time_Blocks; otherwise it returns ALLOW. In particular, a Distracting_App with no assigned Time_Blocks is never allowed.

**Validates: Requirements 4.5, 5.2, 5.3, 6.1, 6.7**

### Property 6: Reorder preserves the block set

For any schedule and any permutation of its Time_Blocks, reordering yields a schedule containing exactly the same set of blocks in the requested order.

**Validates: Requirements 3.5**

### Property 7: Transition warning issuance

For any active schedule, configured lead time, and current time, a Transition_Warning is due if and only if there exists a not-yet-warned upcoming Time_Block whose start is within the lead time; when due, the warning references that block's title and its remaining time, and no more than one warning is produced per transition.

**Validates: Requirements 7.2, 7.3, 7.6**

### Property 8: TTS output gating

For any combination of TTS enabled and muted states (with the engine available), spoken output is produced if and only if TTS is enabled and not muted; a visual notification is always produced.

**Validates: Requirements 7.4, 8.2, 8.5**

### Property 9: TTS availability fallback

For any warning, if the TextToSpeech engine is unavailable, the resulting output mode is visual-only.

**Validates: Requirements 7.7, 8.1**

### Property 10: Current block resolution

For any schedule and any current time, the resolver marks as current exactly the Time_Block whose half-open interval contains the time, or none when the time falls in a gap; when the time crosses a boundary the marked current block updates accordingly.

**Validates: Requirements 9.3, 9.7**

### Property 11: Soft-block continue delay

For any configured delay duration and any elapsed time since the Soft_Block_Screen was shown, the continue control is enabled if and only if the elapsed time is greater than or equal to the configured delay.

**Validates: Requirements 6.3**

### Property 12: Detection source fallback

For any permission state, the resolved detection source is Accessibility when the Accessibility Service is enabled, otherwise UsageStats when Usage Access is granted, otherwise none.

**Validates: Requirements 5.4**

### Property 13: Permission-driven feature availability

For any combination of granted and denied permissions, a feature is reported available if and only if all permissions it requires are granted.

**Validates: Requirements 1.6, 1.7**

### Property 14: Cloud sync gating and local retention

For any sync-enabled/disabled state, a synchronization attempt occurs if and only if sync is enabled; and for any local data, a failed synchronization leaves the Local_Store data unchanged and surfaces an error status.

**Validates: Requirements 12.2, 12.3, 12.4**
