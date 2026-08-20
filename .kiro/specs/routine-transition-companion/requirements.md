# Requirements Document

## Introduction

The Routine & Transition Companion is a native Android application that functions as a schedule-driven companion and optional home launcher. The application supports an individual with autism (the primary User) in following a structured daily routine by gating distracting apps according to a caregiver-planned schedule. Rather than prompting for permission each time an app is opened, a Caregiver plans a daily schedule of time blocks, marks which installed apps are distracting, and assigns those apps to the blocks where they are allowed. When the User opens a distracting app outside its allowed window, the application presents a calm, full-screen soft-block pause screen that reminds the User of the current planned activity, introduces a short delay, and still permits the User to continue.

The application is built with Kotlin and Jetpack Compose, stores all schedules and rules on-device using a Room database, and uses Android's UsageStatsManager together with an Accessibility Service (and/or operation as a custom home launcher) to detect app launches. Optional cloud synchronization is a secondary feature and is not the primary storage mechanism. The application uses a two-role model: a PIN-protected Caregiver mode for setup and management, and a simplified User mode for daily use. The interface is mobile-first, high-contrast, and low-stimulus.

## Glossary

- **App**: The native Android Routine & Transition Companion application described in this document
- **Caregiver**: A person who configures schedules, app rules, and social scripts using the PIN-protected Caregiver_Mode
- **User**: The individual who follows the daily schedule through the simplified User_Mode
- **Caregiver_Mode**: The PIN-protected interface for creating and managing schedules, app rules, and social scripts
- **User_Mode**: The simplified daily-use interface presented to the User
- **Schedule**: An ordered collection of Time_Blocks that defines the User's day
- **Time_Block**: A single scheduled activity with a start time, end time, and title (for example, "8:00 School prep")
- **Distracting_App**: An installed Android application marked by the Caregiver as potentially distracting (for example, a game or social media application)
- **App_Rule**: An association that specifies which Time_Blocks a Distracting_App is allowed in
- **App_Detection_Service**: The component that detects when the User opens an application, using UsageStatsManager and an Accessibility Service and/or launcher behavior
- **Soft_Block_Screen**: The calm full-screen overlay presented when the User opens a Distracting_App outside its allowed window, offering a reminder, a delay, and a continue option
- **Transition_Warning**: A proactive notification alerting the User that a Time_Block change is approaching
- **TTS_Engine**: The Android TextToSpeech component used to read alerts aloud
- **Home_View**: The low-stimulus launcher/home screen showing the current activity and the day's schedule
- **Social_Script**: A calm, step-by-step guide for navigating an anxiety-inducing social situation
- **Social_Script_Library**: The collection of built-in and Caregiver-created Social_Scripts
- **Local_Store**: The on-device Room database that stores schedules, rules, and scripts
- **Cloud_Sync_Service**: The optional secondary service that synchronizes Local_Store data to a remote backend
- **Permission_Manager**: The component that requests and verifies the Android runtime permissions the App requires

## Requirements

### Requirement 1: Android Runtime Permissions

**User Story:** As a caregiver, I want the app to request and confirm the required Android permissions during setup, so that app detection, overlays, and alerts function reliably.

#### Acceptance Criteria

1. WHEN the App is launched for the first time, THE Permission_Manager SHALL guide the Caregiver through granting Usage Access permission.
2. WHEN the App is launched for the first time, THE Permission_Manager SHALL guide the Caregiver through enabling the Accessibility Service.
3. WHEN the App is launched for the first time, THE Permission_Manager SHALL guide the Caregiver through granting the Display over other apps (overlay) permission.
4. WHEN the App is launched for the first time, THE Permission_Manager SHALL request the notifications permission.
5. IF a required permission is not granted, THEN THE Permission_Manager SHALL display the specific missing permission and provide a control that opens the corresponding Android settings screen.
6. WHILE any required permission is missing, THE Permission_Manager SHALL indicate which App features are unavailable.
7. WHEN the Caregiver returns to the App after changing a permission in Android settings, THE Permission_Manager SHALL re-check permission status and update the displayed state.

### Requirement 2: Caregiver and User Roles

**User Story:** As a caregiver, I want a PIN-protected management mode separate from the simplified user experience, so that the user cannot alter the schedule or rules.

#### Acceptance Criteria

1. THE App SHALL provide two modes: Caregiver_Mode and User_Mode.
2. WHEN the App starts and setup is complete, THE App SHALL display User_Mode as the default mode.
3. WHEN a person requests Caregiver_Mode, THE App SHALL require entry of a Caregiver PIN.
4. IF the entered PIN does not match the stored Caregiver PIN, THEN THE App SHALL deny access to Caregiver_Mode and remain in User_Mode.
5. WHEN the Caregiver sets up the App for the first time, THE App SHALL require creation of a Caregiver PIN.
6. WHILE in User_Mode, THE App SHALL restrict access to schedule editing, app rule editing, and social script management.
7. WHEN the Caregiver exits Caregiver_Mode, THE App SHALL return to User_Mode.

### Requirement 3: Schedule Planning

**User Story:** As a caregiver, I want to create a daily schedule of time blocks, so that the user has a clear structure for the day.

#### Acceptance Criteria

1. THE Caregiver_Mode SHALL provide an interface to create a Schedule composed of ordered Time_Blocks.
2. WHEN the Caregiver creates a Time_Block, THE Caregiver_Mode SHALL require a title, a start time, and an end time.
3. THE Caregiver_Mode SHALL allow the Caregiver to edit an existing Time_Block.
4. THE Caregiver_Mode SHALL allow the Caregiver to delete a Time_Block.
5. THE Caregiver_Mode SHALL allow the Caregiver to reorder Time_Blocks within the Schedule.
6. IF a new or edited Time_Block overlaps the time range of an existing Time_Block, THEN THE Caregiver_Mode SHALL display a conflict message and require the Caregiver to resolve the overlap before saving.
7. WHEN the Caregiver saves a Schedule, THE App SHALL store the Schedule in the Local_Store.

### Requirement 4: App Categorization and Rules

**User Story:** As a caregiver, I want to mark which installed apps are distracting and choose when they are allowed, so that the phone supports the schedule automatically.

#### Acceptance Criteria

1. THE Caregiver_Mode SHALL display a list of applications installed on the device.
2. THE Caregiver_Mode SHALL allow the Caregiver to mark an installed application as a Distracting_App.
3. THE Caregiver_Mode SHALL allow the Caregiver to unmark a Distracting_App.
4. WHEN the Caregiver marks a Distracting_App, THE Caregiver_Mode SHALL allow the Caregiver to assign the Distracting_App to one or more Time_Blocks in which the Distracting_App is allowed.
5. WHERE a Distracting_App is not assigned to any Time_Block, THE App SHALL treat the Distracting_App as not allowed in any Time_Block.
6. WHEN the Caregiver saves an App_Rule, THE App SHALL store the App_Rule in the Local_Store.

### Requirement 5: App Launch Detection

**User Story:** As a user, I want the app to notice when I open an app, so that it can help me stay on my schedule.

#### Acceptance Criteria

1. THE App_Detection_Service SHALL detect when the User brings an application to the foreground.
2. WHEN the App_Detection_Service detects a foreground application, THE App SHALL identify whether the application is a Distracting_App.
3. WHEN a Distracting_App is brought to the foreground, THE App SHALL determine whether the current time falls within a Time_Block to which the Distracting_App is assigned.
4. IF the Accessibility Service is disabled, THEN THE App_Detection_Service SHALL rely on UsageStatsManager to detect foreground applications.
5. WHILE required detection permissions are granted, THE App_Detection_Service SHALL operate as a background component that persists across device restarts.

### Requirement 6: Soft-Block Pause Screen

**User Story:** As a user, I want a calm reminder when I open a distracting app at the wrong time, so that I can choose to return to my planned activity without being forcibly locked out.

#### Acceptance Criteria

1. WHEN the User opens a Distracting_App outside a Time_Block to which the Distracting_App is assigned, THE App SHALL display the Soft_Block_Screen as a full-screen overlay.
2. THE Soft_Block_Screen SHALL display the title of the current Time_Block as a reminder of the planned activity.
3. WHEN the Soft_Block_Screen is displayed, THE App SHALL enforce a configurable delay before enabling the continue control.
4. THE Soft_Block_Screen SHALL provide a control to return to the Home_View.
5. THE Soft_Block_Screen SHALL provide a continue control that dismisses the Soft_Block_Screen and allows the User to proceed to the Distracting_App.
6. THE Caregiver_Mode SHALL allow the Caregiver to configure the delay duration of the Soft_Block_Screen.
7. WHEN the User opens a Distracting_App inside a Time_Block to which the Distracting_App is assigned, THE App SHALL allow the Distracting_App to open without displaying the Soft_Block_Screen.

### Requirement 7: Proactive Transition Warnings

**User Story:** As a user, I want a warning before my activity changes, so that I have time to prepare for the transition.

#### Acceptance Criteria

1. THE App SHALL monitor the current time against the start times of the Time_Blocks in the active Schedule.
2. WHEN a Time_Block transition is within a configurable lead time, THE App SHALL issue a Transition_Warning.
3. THE Transition_Warning SHALL state the time remaining and the title of the next Time_Block.
4. WHERE the TTS_Engine is enabled, THE App SHALL read the Transition_Warning aloud using the TTS_Engine.
5. THE Caregiver_Mode SHALL allow the Caregiver to configure the Transition_Warning lead time.
6. THE App SHALL issue no more than one Transition_Warning for a single Time_Block transition.
7. IF the TTS_Engine is unavailable on the device, THEN THE App SHALL present the Transition_Warning as a visual notification only.

### Requirement 8: Text-to-Speech Alerts

**User Story:** As a user, I want alerts spoken aloud, so that I receive auditory cues in addition to visual ones.

#### Acceptance Criteria

1. THE App SHALL use the Android TextToSpeech component as the TTS_Engine.
2. WHEN a Transition_Warning is issued and the TTS_Engine is enabled, THE App SHALL convert the Transition_Warning text to speech.
3. THE Caregiver_Mode SHALL allow the Caregiver to enable or disable the TTS_Engine.
4. THE User_Mode SHALL provide a mute control for the TTS_Engine.
5. WHILE the TTS_Engine is disabled, THE App SHALL suppress auditory output.

### Requirement 9: Home View and Launcher Behavior

**User Story:** As a user, I want a clean home screen that shows my current activity and the rest of my day, so that I always know what I should be doing.

#### Acceptance Criteria

1. THE Home_View SHALL display the title of the current Time_Block using large, readable text.
2. THE Home_View SHALL display the ordered sequence of the day's Time_Blocks.
3. THE Home_View SHALL visually highlight the current Time_Block within the displayed sequence.
4. WHERE the App is set as the device home launcher, THE Home_View SHALL be presented when the User presses the device home control.
5. THE Home_View SHALL provide access to the Social_Script_Library.
6. WHILE displaying the Home_View, THE App SHALL avoid animations, flashing content, and dense blocks of text.
7. WHEN the current time enters a new Time_Block, THE Home_View SHALL update the highlighted current Time_Block.

### Requirement 10: Social Scripts

**User Story:** As a user, I want step-by-step scripts for stressful social situations, so that I have calm guidance when I need it.

#### Acceptance Criteria

1. THE Social_Script_Library SHALL provide a set of built-in Social_Scripts for common anxiety-inducing situations.
2. THE Caregiver_Mode SHALL provide an interface to create a custom Social_Script with a title and step-by-step content.
3. THE Caregiver_Mode SHALL allow the Caregiver to edit a custom Social_Script.
4. THE Caregiver_Mode SHALL allow the Caregiver to delete a custom Social_Script.
5. WHEN the User opens the Social_Script_Library, THE User_Mode SHALL display the available Social_Scripts.
6. WHEN the User selects a Social_Script, THE User_Mode SHALL display the Social_Script steps in high-contrast, readable text.
7. WHEN a Social_Script is saved, THE App SHALL store the Social_Script in the Local_Store.

### Requirement 11: On-Device Storage

**User Story:** As a caregiver, I want all schedules and rules stored on the device, so that the app works reliably without a network connection.

#### Acceptance Criteria

1. THE App SHALL store Schedules, Time_Blocks, App_Rules, and Social_Scripts in the Local_Store using a Room database.
2. WHILE the device has no network connection, THE App SHALL provide full access to Schedules, App_Rules, and Social_Scripts from the Local_Store.
3. WHEN the App restarts, THE App SHALL load the active Schedule and App_Rules from the Local_Store.
4. WHEN the Caregiver saves a change, THE App SHALL persist the change to the Local_Store before returning to the previous view.

### Requirement 12: Optional Cloud Synchronization

**User Story:** As a caregiver, I want the option to back up and sync data to the cloud, so that I can restore or manage the schedule from another device.

#### Acceptance Criteria

1. THE Caregiver_Mode SHALL allow the Caregiver to enable or disable the Cloud_Sync_Service.
2. WHERE the Cloud_Sync_Service is enabled, THE App SHALL synchronize Local_Store data to the remote backend.
3. WHERE the Cloud_Sync_Service is disabled, THE App SHALL operate using only the Local_Store.
4. IF a cloud synchronization attempt fails, THEN THE App SHALL retain the Local_Store data and display a synchronization status message.

### Requirement 13: Accessible and Low-Stimulus Interface

**User Story:** As a user with sensory sensitivities, I want a calm, high-contrast interface, so that I can use the app without feeling overwhelmed.

#### Acceptance Criteria

1. THE App SHALL meet WCAG 2.1 Level AA contrast requirements for text and interactive elements.
2. THE App SHALL use a limited color palette of no more than 4 primary colors in User_Mode.
3. THE App SHALL provide touch targets with a minimum size of 48 by 48 density-independent pixels.
4. THE App SHALL avoid flashing and rapidly changing content.
5. THE App SHALL provide spacing between interactive elements sufficient to prevent accidental activation.
6. THE User_Mode SHALL present concise text without dense paragraphs.
