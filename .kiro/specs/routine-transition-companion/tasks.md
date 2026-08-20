# Implementation Plan: Routine & Transition Companion (Android)

## Overview

This plan builds the native Android app in Kotlin with Jetpack Compose, MVVM, Room, and Hilt. Work proceeds bottom-up: project scaffolding first, then the Room persistence layer, then the pure-Kotlin domain logic (which carries the bulk of the property tests), followed by permission handling and the two-role model, the caregiver and user UIs, the system-integration layer (detection, overlay, warnings, launcher), optional cloud sync, low-stimulus theming, and finally end-to-end wiring and instrumented tests.

The pure domain services (`GateDecisionEngine`, `ScheduleConflictDetector`, `CurrentBlockResolver`, `TransitionWarningEvaluator`, `PinVerifier`/`RoleGuard`, `PermissionEvaluator`, `TtsController`, `SoftBlockState`, `DetectionSourceResolver`) are implemented as framework-free Kotlin so the 14 correctness properties can be validated with jqwik on the JVM. Room DAO round-trips are exercised against an in-memory database.

## Tasks

- [ ] 1. Set up Android project structure and build configuration
  - [ ] 1.1 Configure Gradle build with Kotlin, Compose, Hilt, and Room
    - Create the Gradle project (root + `app` module) with the Kotlin and Android Gradle plugins, Compose compiler, and KSP
    - Add dependencies: Jetpack Compose (Material 3), Hilt, Room (runtime + KSP), WorkManager, Lifecycle/ViewModel, Coroutines/Flow
    - Add test dependencies: JUnit5, jqwik (JVM property testing), Room in-memory testing, AndroidX test/instrumented harness
    - Define the `com.rtc.companion` package structure (di, data, domain, detection, overlay, warning, permission, ui, launcher)
    - _Requirements: 11.1_
  - [ ] 1.2 Create the Android manifest, Application class, and Hilt bootstrap
    - Declare `RtcApplication` (`@HiltAndroidApp`) and register it in the manifest
    - Declare required permissions in the manifest: `PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, accessibility service usage, and foreground-service types
    - Create the base `di` Hilt modules (empty `DatabaseModule`, `RepositoryModule` placeholders) so later tasks can add bindings
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 5.5_

- [ ] 2. Implement the Room persistence layer (Local_Store)
  - [ ] 2.1 Define Room entities and type converters
    - Create `ScheduleEntity`, `TimeBlockEntity`, `DistractingAppEntity`, `AppRuleEntity`, `SocialScriptEntity`, `SettingsEntity` per the design
    - Add a `TypeConverter` for `SocialScriptEntity.steps` (List<String>)
    - Encode time blocks as minutes-from-midnight and include the `position` ordering field
    - _Requirements: 11.1_
  - [ ] 2.2 Define DAOs for all entities
    - Create `ScheduleDao`, `TimeBlockDao`, `AppRuleDao`, `DistractingAppDao`, `SocialScriptDao`, `SettingsDao` with the queries in the design (Flow-based reactive reads, upsert/delete, `allowedBlockIds`, active-schedule query)
    - _Requirements: 3.7, 4.6, 10.7, 11.1, 11.3_
  - [ ] 2.3 Create the RtcDatabase and DatabaseModule with built-in script seeding
    - Assemble `RtcDatabase` (`@Database`) referencing all entities, wire it and DAOs through Hilt `DatabaseModule`
    - Seed built-in Social_Scripts from `BuiltInScripts` on first creation, marking them `isBuiltIn = true`
    - Set up versioned migrations (destructive fallback only as a documented last resort)
    - _Requirements: 10.1, 11.1, 11.3_
  - [ ]* 2.4 Write DAO round-trip property test against an in-memory database
    - **Property 3: Persistence round-trip**
    - **Validates: Requirements 3.7, 4.6, 10.7, 11.1, 11.4**
  - [ ]* 2.5 Write unit test for built-in script seeding
    - Verify built-in scripts are present after first launch and are flagged non-deletable
    - _Requirements: 10.1_

- [ ] 3. Implement domain models and repositories
  - [ ] 3.1 Define domain models and repository interfaces
    - Create framework-free domain models (`Schedule`, `TimeBlock`, `AppRule`, `SocialScript`, `Settings`) and mapping to/from entities
    - Define repository interfaces: `ScheduleRepository`, `AppRuleRepository`, `SocialScriptRepository`, `SettingsRepository`, `SyncRepository`
    - _Requirements: 11.1, 11.2_
  - [ ] 3.2 Implement repository classes over the DAOs
    - Implement `*RepositoryImpl` wrapping the DAOs, returning Flows for reactive reads and persisting before returning on writes
    - Bind implementations in the Hilt `RepositoryModule`
    - _Requirements: 3.7, 4.6, 10.7, 11.2, 11.4_

- [ ] 4. Implement pure domain logic with property tests
  - [ ] 4.1 Implement GateDecisionEngine
    - Implement `decide(pkg, nowMinutes, distractingApps, allowedBlocksByApp)` returning ALLOW/SOFT_BLOCK, with empty-block set treated as never allowed and half-open interval containment
    - _Requirements: 4.5, 5.2, 5.3, 6.1, 6.7_
  - [ ]* 4.2 Write property test for GateDecisionEngine
    - **Property 5: Gate decision correctness**
    - **Validates: Requirements 4.5, 5.2, 5.3, 6.1, 6.7**
  - [ ] 4.3 Implement ScheduleConflictDetector
    - Implement `overlaps(a, b)` and `conflicts(candidate, existing)` using half-open interval intersection, excluding the candidate itself when editing
    - _Requirements: 3.6_
  - [ ]* 4.4 Write property test for ScheduleConflictDetector
    - **Property 4: Overlap conflict detection**
    - **Validates: Requirements 3.6**
  - [ ] 4.5 Implement CurrentBlockResolver and schedule reorder logic
    - Implement `current(nowMinutes, blocks)` returning the containing block or none (gap), and a reorder function that permutes blocks by `position` while preserving the block set
    - _Requirements: 3.5, 9.3, 9.7_
  - [ ]* 4.6 Write property test for CurrentBlockResolver
    - **Property 10: Current block resolution**
    - **Validates: Requirements 9.3, 9.7**
  - [ ]* 4.7 Write property test for reorder preservation
    - **Property 6: Reorder preserves the block set**
    - **Validates: Requirements 3.5**
  - [ ] 4.8 Implement TransitionWarningEvaluator
    - Implement `due(nowMinutes, leadTimeMinutes, blocks, alreadyIssuedBlockIds)` returning at most one warning for the next not-yet-warned block within lead time, referencing its title and remaining minutes
    - _Requirements: 7.2, 7.3, 7.6_
  - [ ]* 4.9 Write property test for TransitionWarningEvaluator
    - **Property 7: Transition warning issuance**
    - **Validates: Requirements 7.2, 7.3, 7.6**
  - [ ] 4.10 Implement PinVerifier and RoleGuard
    - Implement salted-hash PIN verification and a `RoleGuard` that enters Caregiver only on PIN match, exits to User, and gates editing via `canEditSchedulesAndRules()`
    - _Requirements: 2.3, 2.4, 2.6, 2.7_
  - [ ]* 4.11 Write property test for PIN verification and role gating
    - **Property 1: PIN verification governs caregiver access**
    - **Validates: Requirements 2.3, 2.4**
  - [ ]* 4.12 Write property test for User_Mode editing block
    - **Property 2: User_Mode blocks editing**
    - **Validates: Requirements 2.6**
  - [ ] 4.13 Implement PermissionEvaluator and DetectionSourceResolver
    - Implement `availableFeatures(state)` mapping permission state to feature set, and `resolveSource(state)` selecting Accessibility > UsageStats > None
    - _Requirements: 1.6, 1.7, 5.4_
  - [ ]* 4.14 Write property test for permission-driven feature availability
    - **Property 13: Permission-driven feature availability**
    - **Validates: Requirements 1.6, 1.7**
  - [ ]* 4.15 Write property test for detection source fallback
    - **Property 12: Detection source fallback**
    - **Validates: Requirements 5.4**
  - [ ] 4.16 Implement TtsController and SoftBlockState logic
    - Implement `TtsController.outputMode(settings)` (visual-only vs visual+speech, with unavailable-engine fallback) and `SoftBlockState` (`continueEnabled`, `remainingSeconds`)
    - _Requirements: 6.3, 7.4, 7.7, 8.1, 8.2, 8.5_
  - [ ]* 4.17 Write property test for TTS output gating
    - **Property 8: TTS output gating**
    - **Validates: Requirements 7.4, 8.2, 8.5**
  - [ ]* 4.18 Write property test for TTS availability fallback
    - **Property 9: TTS availability fallback**
    - **Validates: Requirements 7.7, 8.1**
  - [ ]* 4.19 Write property test for soft-block continue delay
    - **Property 11: Soft-block continue delay**
    - **Validates: Requirements 6.3**

- [ ] 5. Checkpoint - Ensure all domain tests pass
  - Ensure all property and unit tests for the persistence and domain layers pass, ask the user if questions arise.

- [ ] 6. Implement permission management and first-run wizard
  - [ ] 6.1 Implement PermissionManager and PermissionState reading
    - Implement `PermissionManager` reading live status for Usage Access, Accessibility, overlay, and notifications; expose intents to open the matching Android settings screens; re-check on resume
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.7_
  - [ ] 6.2 Build the first-run wizard and permission UI (Compose + PermissionVM)
    - Create the PIN-creation step and the per-capability wizard steps (explain why, open settings), and surface which features are unavailable while permissions are missing
    - _Requirements: 1.5, 1.6, 2.5_

- [ ] 7. Implement the two-role model and mode switching
  - [ ] 7.1 Wire RoleGuard/PinVerifier into RoleVM and navigation
    - Implement `RoleVM` exposing current role, PIN entry to enter Caregiver_Mode (deny + stay in User_Mode on mismatch), exit to User_Mode, and default to User_Mode after setup
    - Guard all schedule/app-rule/social-script editing routes behind `canEditSchedulesAndRules()`
    - _Requirements: 2.1, 2.2, 2.3, 2.4, 2.6, 2.7_

- [ ] 8. Implement Caregiver_Mode UIs
  - [ ] 8.1 Build the Schedule planning screen with conflict handling
    - Create `ScheduleEditScreen` + `ScheduleVM` for create/edit/delete/reorder of Time_Blocks (title, start, end); block saving while `conflicts(...)` is non-empty and show a conflict message; persist on save
    - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6, 3.7_
  - [ ] 8.2 Build the App categorization and rules screen
    - Create `AppRulesScreen` + `AppRulesVM` listing installed apps via `PackageManager`, marking/unmarking Distracting_Apps, and assigning allowed Time_Blocks; persist rules
    - _Requirements: 4.1, 4.2, 4.3, 4.4, 4.5, 4.6_
  - [ ] 8.3 Build the caregiver settings screen
    - Create `SettingsScreen` + `SettingsVM` to configure soft-block delay, transition lead time, TTS enable/disable, and cloud-sync enable/disable; persist to settings
    - _Requirements: 6.6, 7.5, 8.3, 12.1_

- [ ] 9. Implement Social Scripts feature
  - [ ] 9.1 Build the Social_Script_Library and editor
    - Create `SocialScriptLibraryScreen` + `SocialScriptVM` to list built-in and custom scripts (User_Mode read view with high-contrast steps) and caregiver create/edit/delete of custom scripts (built-ins non-deletable); persist on save
    - _Requirements: 10.2, 10.3, 10.4, 10.5, 10.6, 10.7_

- [ ] 10. Checkpoint - Ensure UI and settings tests pass
  - Ensure all tests pass and the caregiver flows persist correctly, ask the user if questions arise.

- [ ] 11. Implement the app launch detection layer
  - [ ] 11.1 Implement AppDetectionAccessibilityService and foreground service
    - Implement the accessibility service subscribing to `TYPE_WINDOW_STATE_CHANGED` to read the foreground package, running as a persistent foreground service with a quiet notification, and feeding packages into `GateDecisionEngine`
    - _Requirements: 5.1, 5.2, 5.3, 5.5_
  - [ ] 11.2 Implement UsageStatsPoller fallback and DetectionSourceResolver wiring
    - Implement the UsageStats-based poller for foreground detection when accessibility is disabled, selecting the active source via `DetectionSourceResolver`
    - _Requirements: 5.1, 5.4_
  - [ ] 11.3 Implement BootCompletedReceiver
    - Restart the detection foreground service after reboot when required permissions are granted
    - _Requirements: 5.5_

- [ ] 12. Implement the soft-block overlay service
  - [ ] 12.1 Implement SoftBlockOverlayService with WindowManager overlay
    - Implement the foreground service that draws a full-screen `TYPE_APPLICATION_OVERLAY` window hosting a Compose UI, started when the gate engine returns SOFT_BLOCK
    - _Requirements: 6.1, 6.7_
  - [ ] 12.2 Build the SoftBlockContent Compose UI driven by SoftBlockState
    - Show the current Time_Block title reminder, a calm countdown that enables Continue only after the configured delay, a Return-to-Home control, and a Continue control; read delay from settings
    - _Requirements: 6.2, 6.3, 6.4, 6.5, 6.6_

- [ ] 13. Implement transition warnings and TTS
  - [ ] 13.1 Implement TransitionWarningScheduler and TransitionWarningWorker
    - Schedule a worker/alarm for `leadTime` minutes before each block start; reschedule on schedule or lead-time change and on boot; evaluate due warnings via `TransitionWarningEvaluator`
    - _Requirements: 7.1, 7.2, 7.5, 7.6_
  - [ ] 13.2 Implement notification delivery and TtsController integration
    - Always deliver the warning as a visual notification stating remaining time and next block title; speak it via Android `TextToSpeech` per `TtsController.outputMode`, with visual-only fallback when the engine is unavailable
    - _Requirements: 7.3, 7.4, 7.7, 8.1, 8.2, 8.5_
  - [ ] 13.3 Add the User_Mode TTS mute control
    - Expose a mute control in User_Mode that sets `ttsMuted` and suppresses auditory output while muted
    - _Requirements: 8.4, 8.5_

- [ ] 14. Implement Home_View and launcher behavior
  - [ ] 14.1 Build HomeView screen and HomeViewModel
    - Create `HomeView` + `HomeViewModel` combining the active schedule with a minute-ticking clock via `CurrentBlockResolver`; show large current-activity title, the ordered day sequence with the current block highlighted, and access to the Social_Script_Library; update on boundary crossing
    - _Requirements: 9.1, 9.2, 9.3, 9.5, 9.7, 11.3_
  - [ ] 14.2 Implement HomeLauncherActivity with the HOME intent filter
    - Declare the HOME + DEFAULT + LAUNCHER intent filter so pressing HOME presents the Home_View when the app is the default launcher
    - _Requirements: 9.4_

- [ ] 15. Implement optional cloud synchronization
  - [ ] 15.1 Implement SyncRepository and SyncWorker
    - Implement `SyncRepository` behind a Retrofit/OkHttp client and a network-constrained `SyncWorker`; sync only when enabled, operate local-only when disabled, and on failure retain local data and surface an error status
    - _Requirements: 12.1, 12.2, 12.3, 12.4_
  - [ ]* 15.2 Write property test for cloud sync gating and local retention
    - **Property 14: Cloud sync gating and local retention**
    - **Validates: Requirements 12.2, 12.3, 12.4**

- [ ] 16. Implement low-stimulus accessible theming
  - [ ] 16.1 Create the Material 3 low-stimulus theme and shared composables
    - Define `UserModeTheme` with a palette of at most 4 primary colors meeting WCAG AA contrast, shared `LargeButton`/`BlockCard` composables enforcing ≥48dp touch targets and ≥8dp spacing, no flashing/looping animations, and concise text styles
    - _Requirements: 13.1, 13.2, 13.3, 13.4, 13.5, 13.6_
  - [ ]* 16.2 Write static checks for accessibility constraints
    - Assert the User_Mode palette size is ≤ 4 and the minimum touch-target constant is ≥ 48dp
    - _Requirements: 13.2, 13.3_

- [ ] 17. Integration and end-to-end wiring
  - [ ] 17.1 Wire navigation, ViewModels, services, and DI together
    - Connect the first-run wizard → role switching → User_Mode/Caregiver_Mode navigation, start the detection service after setup, and route SOFT_BLOCK results to the overlay service and warnings to notifications/TTS
    - _Requirements: 2.2, 5.5, 6.1, 7.1, 9.4_
  - [ ]* 17.2 Write instrumented tests for system integration
    - Test launching the correct settings intents, detection service restart after simulated boot, the HOME intent filter, and overlay window creation
    - _Requirements: 1.5, 5.5, 6.1, 9.4_

- [ ] 18. Final checkpoint - Ensure all tests pass
  - Ensure all property, unit, and instrumented tests pass, ask the user if questions arise.

## Notes

- Tasks marked with `*` are optional test sub-tasks and can be skipped for a faster MVP.
- Each task references specific requirements for traceability, and every property test task references a numbered correctness property from the design.
- The 14 correctness properties map to tasks 4.2, 4.4, 4.6, 4.7, 4.9, 4.11, 4.12, 4.14, 4.15, 4.17, 4.18, 4.19, 2.4, and 15.2.
- Pure domain logic is framework-free so property tests run on the JVM with jqwik; Room round-trips use an in-memory database.
- Checkpoints (tasks 5, 10, 18) provide incremental validation points.

## Task Dependency Graph

```json
{
  "waves": [
    { "id": 0, "tasks": ["1.1"] },
    { "id": 1, "tasks": ["1.2", "2.1"] },
    { "id": 2, "tasks": ["2.2", "16.1"] },
    { "id": 3, "tasks": ["2.3", "2.4", "2.5", "16.2"] },
    { "id": 4, "tasks": ["3.1"] },
    { "id": 5, "tasks": ["3.2", "4.1", "4.3", "4.5", "4.8", "4.10", "4.13", "4.16"] },
    { "id": 6, "tasks": ["4.2", "4.4", "4.6", "4.7", "4.9", "4.11", "4.12", "4.14", "4.15", "4.17", "4.18", "4.19"] },
    { "id": 7, "tasks": ["6.1", "15.1"] },
    { "id": 8, "tasks": ["6.2", "7.1", "15.2"] },
    { "id": 9, "tasks": ["8.1", "8.2", "8.3", "9.1", "14.1", "14.2"] },
    { "id": 10, "tasks": ["11.1", "12.1", "13.1"] },
    { "id": 11, "tasks": ["11.2", "11.3", "12.2", "13.2"] },
    { "id": 12, "tasks": ["13.3", "17.1"] },
    { "id": 13, "tasks": ["17.2"] }
  ]
}
```
