# HabitOS:

Build plan and master prompt for an AI coding agent (Antigravity or Cursor). Stack: Kotlin + Jetpack Compose. The APK is built by a GitHub Actions workflow.

## Part 0: Notes for the human (the AI can skip this part)

1. Create an empty GitHub repo (for example `HabitOS-android`), clone it, and open the folder in Antigravity or Cursor.
2. Save this document as `PLAN.md` in the repo root (download it as Markdown). The agent reads the file from disk, so you never paste 6,000 words again.
3. Install Android Studio (it brings the Android SDK and JDK 17) so the agent can run `./gradlew assembleDebug` itself. Without it, GitHub Actions is the only compiler and you will need more fix-and-retry rounds.
4. First message to the agent (copy exactly):

> Read PLAN.md completely. Follow every rule in Part 2. Do Phase 0 only. When it is finished, run the checks for that phase, tell me what you did, and stop. Do not start Phase 1 until I write ‘next’.

5. After every phase: commit and push, wait for the green tick in the GitHub Actions tab, optionally install the APK, then send this message:

> next. Do the next phase from PLAN.md only. Same rules. Stop at the end of the phase.

6. If a build fails, paste the red error text and send:

> The CI build failed with the error below. Fix only this error. Do not refactor or add features.

7. Installing on your phone: Actions run > Artifacts > download the zip > unzip > copy the `.apk` to the phone > open it > allow ‘Install unknown apps’ for your file manager. Later builds install over the old one and keep your data (see Phase 0, step 7).

## Part 1: Master prompt (the AI reads from here)

Your role: you are a senior Android engineer building a complete app, phase by phase, from this document.

What we are building: HabitOS, an offline Android app where one person plans their whole life (study, health, social, chores, rest) and actually follows the plan. The user has ADHD, so every design decision must reduce friction, shame, and overwhelm.

Product principles (use them to settle any doubt):

1. Capture in 2 taps or less.
2. Show one thing at a time.
3. Make time visible (timeline, countdown ring).
4. Never shame: no red overdue lists, no guilt text. Missed tasks move forward quietly.
5. Plans break, so recovery is a first-class feature.
6. Small wins: celebrate every completion.
7. Calm visuals: soft colours, big touch targets, few elements per screen.
8. Private and offline: no accounts, no network, no analytics.

## Part 2: Rules for the AI agent (never break these)

1. Work on one phase at a time. Stop at the end of each phase.
2. Never guess library or plugin versions. Open the official release page, pick the latest stable version, and make sure the versions work together (Part 3 lists what is already fixed).
3. Use only modern APIs: Compose, Material 3, ViewModel + StateFlow, Room with KSP, DataStore, WorkManager. Do NOT use XML layouts, LiveData, kapt, Hilt, or Accompanist.
4. Every phase must end with `./gradlew assembleDebug` succeeding (locally, or by reading CI logs if you cannot run it). Run `./gradlew testDebugUnitTest` whenever the phase adds tests.
5. Keep every version in `gradle/libs.versions.toml` (version catalog). No hard-coded versions in build files.
6. All user-visible text goes in `res/values/strings.xml`.
7. Split any composable longer than about 80 lines into its own file. Add a `@Preview` for every screen-level composable.
8. Each screen has one ViewModel exposing one `StateFlow<UiState>`. Events go in as functions. Composables never touch the database directly.
9. Use `java.time` for all dates and times. Store dates as epoch day (Long) and times as minute-of-day (Int).
10. Never block the main thread. Database and file work run in coroutines.
11. Do not add the INTERNET permission or any network library in v1.
12. Every interactive element is at least 48dp and has a content description.
13. If this plan is unclear or contradicts itself, pick the simplest option, write the decision in `DECISIONS.md`, and continue.
14. Do not add features that are not in this document. Put ideas in `IDEAS.md`.
15. Do not run `git push`. The user pushes.

## Part 3: Tech stack (fixed)

| Item | Decision |
| --- | --- |
| App name / package | HabitOS / `com.enzatech.HabitOS` (change if you like) |
| Language | Kotlin 2.x (latest stable that AGP 8.13.2 supports) |
| UI | Jetpack Compose + Material 3, latest stable Compose BOM |
| Android Gradle Plugin | 8.13.2. Do NOT use 9.x yet: it changes how Kotlin is built in and breaks some plugins |
| Gradle | 8.13 (wrapper) |
| JDK | 17 |
| compileSdk / targetSdk | 36 |
| minSdk | 26 |
| Architecture | Single activity, MVVM, repositories, manual dependency container `AppContainer` (no Hilt: fewer plugins, fewer build failures) |
| Database | Room with the KSP compiler |
| Settings and stats | DataStore Preferences |
| Background work | WorkManager (daily rollover, weekly reset) + AlarmManager (exact reminders) |
| Navigation | Navigation Compose, bottom bar with 5 tabs |
| Plugins | `com.android.application`, `org.jetbrains.kotlin.android`, `org.jetbrains.kotlin.plugin.compose` (same version as Kotlin), `com.google.devtools.ksp` (version that matches Kotlin), `org.jetbrains.kotlin.plugin.serialization` |
| Libraries | core-ktx, activity-compose, lifecycle-runtime-compose, lifecycle-viewmodel-compose, navigation-compose, room-runtime, room-ktx, room-compiler (ksp), datastore-preferences, work-runtime-ktx, kotlinx-serialization-json, kotlinx-coroutines-android |
| Test libraries | junit4, kotlinx-coroutines-test |

Manifest permissions: `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE`.

## Part 4: Folder structure

```
app/src/main/java/com/enzatech/HabitOS/
  HabitOSApp.kt            Application class, owns AppContainer
  MainActivity.kt           single activity, sets the Compose content
  di/AppContainer.kt        creates database, repositories, stores
  data/db/                  AppDatabase, entities, DAOs, converters
  data/repo/                TaskRepository, AreaRepository, RoutineRepository, FocusRepository
  data/prefs/               SettingsStore, StatsStore (DataStore)
  domain/                   RolloverUseCase, StreakCalculator, XpCalculator, ReminderTimes
  notifications/            Channels, ReminderScheduler, ReminderReceiver, BootReceiver
  work/                     RolloverWorker, WeeklyResetWorker
  ui/theme/                 Color, Type, Shape, Theme
  ui/components/            shared composables
  ui/navigation/            NavHost + bottom bar
  ui/today  ui/inbox  ui/plan  ui/focus  ui/routines  ui/rewards  ui/settings
.github/workflows/build-apk.yml
PLAN.md  DECISIONS.md  IDEAS.md  README.md
```

## Part 5: Data model

All ids are auto-generated Long. Database version 1, `exportSchema = true`. Add TypeConverters for enums. Index `Task(scheduledEpochDay)` and `Task(status)`.

- LifeArea: id, name, colorHex, iconKey, sortOrder. Seed six areas on first create: Study, Health, Social, Chores, Rest, Fun.
- Task: id, title, notes, areaId?, status (INBOX, PLANNED, DONE, SKIPPED), isBig3, scheduledEpochDay?, startMinute?, durationMin (default 25), estimateMin?, travelMin (default 0), parentTaskId? (subtasks), rolledOverCount (default 0), reminderEnabled (default true), completedAtMillis?, createdAtMillis.
- Routine: id, name, areaId?, daysMask (bit0 = Monday ... bit6 = Sunday), startMinute?, isEssential, isActive.
- RoutineStep: id, routineId, title, durationMin, sortOrder.
- RoutineLog: id, routineId, epochDay, completedStepIds (comma-separated), finished.
- FocusSession: id, taskId?, startedAtMillis, plannedMin, endAtMillis, status (RUNNING, PAUSED, DONE, ABANDONED), remainingMsWhenPaused?.
- DataStore keys: themeMode, accentKey, bufferMultiplier (Float, default 1.5), reminderLeadMin (default 10), xp, streak, freezeTokens, lastSuccessEpochDay, badDayEpochDay, achievements (string set), onboardingDone.

## Part 6: Design system

Colour tokens (define in `Color.kt`, map to the Material 3 color scheme, and expose extras through a `HabitOSColors` CompositionLocal):

| Token | Light | Dark | Use |
| --- | --- | --- | --- |
| background | `#F6F4EF` | `#12151C` | screen background (never pure white or black) |
| surface | `#FFFFFF` | `#1B202B` | cards, sheets |
| onSurface | `#232733` | `#ECEEF4` | main text |
| onSurfaceVariant | `#5E6472` | `#A3A9B8` | secondary text |
| primary | `#4F5FC9` | `#8E9BFF` | main buttons, active tab |
| onPrimary | `#FFFFFF` | `#12151C` | text on primary |
| nowMarker | `#E8694F` | `#F08A73` | current-time line |
| success | `#4FAE87` | `#6BC7A1` | done states, progress |
| warning | `#E9A93B` | `#F0BC62` | running late (never red) |
| outline | `#D9D5CA` | `#2C3340` | 1dp card borders |
| track | `#E6E2D8` | `#2C3340` | progress and ring tracks |

Life-area colours (store the accent in LifeArea.colorHex; chip background = accent at 18% opacity, chip text = dark shade in light mode, light shade in dark mode):

| Area | Accent | Light chip fill | Light chip text |
| --- | --- | --- | --- |
| Study | `#7C9BE8` | `#DCE6FB` | `#1F3A7A` |
| Health | `#4FAE87` | `#DDF0E6` | `#1E5A3E` |
| Social | `#E58AA8` | `#FBE3EA` | `#7A2A45` |
| Rest | `#5DB5B0` | `#D8F0EE` | `#145A57` |
| Fun | `#E9A93B` | `#FCEBC8` | `#6B4A0F` |
| Chores | `#9A93D6` | `#E9E6F5` | `#3E3A6B` |

Other rules:

- Font: system default. Body 16sp, titles 22sp medium, Today headline 28sp. Never below 12sp.
- Shapes: cards 16dp, chips 8dp, buttons 14dp, bottom sheets 24dp top corners.
- Spacing scale: 4, 8, 12, 16, 24 dp. Flat look: no shadows, 1dp outline instead.
- One primary button per screen. Never use red anywhere.
- Motion: 200 to 300 ms. Completing a task = checkbox pops (scale 1 to 1.2 to 1) + light haptic + 800 ms confetti. Skip animations when the system animation scale is 0.

## Part 7: Build phases

### Phase 0: Skeleton and CI

Goal: an empty app that builds an APK on GitHub.

1. Create the Gradle project by hand (no wizard): `settings.gradle.kts`, root `build.gradle.kts` (plugins with `apply false`), `gradle/libs.versions.toml`, `gradle.properties` (`org.gradle.jvmargs=-Xmx3g`, `android.useAndroidX=true`), `app/build.gradle.kts` (with `namespace`), `AndroidManifest.xml`, `MainActivity`.
2. Generate the Gradle wrapper at 8.13 (`gradle wrapper --gradle-version 8.13`). Commit `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle-wrapper.properties`.
3. `MainActivity` shows the centred text ‘HabitOS’ using Material 3.
4. Placeholder adaptive icon: indigo `#4F5FC9` background, white check mark.
5. Create an Android `.gitignore` (ignore `build/`, `.gradle/`, `local.properties`, `.idea/`). It must NOT ignore `*.jar` inside `gradle/wrapper/` or `app/debug.keystore`.
6. Create `.github/workflows/build-apk.yml` from Part 8.
7. Fixed debug key: create `app/debug.keystore` with the command in Part 8 and point `signingConfigs.debug` at it. Why: every CI run is a fresh machine, so without a fixed key each APK gets a different signature and the phone refuses to update the app (you would have to uninstall and lose your data).

Done when: `./gradlew assembleDebug` works, and a push to GitHub gives a green workflow with an APK artifact.

### Phase 1: Theme, shared components, navigation

1. `ui/theme`: Color, Type, Shape, Theme with light and dark schemes from Part 6. Follow the system theme by default.
2. `ui/components`: `HabitOSCard`, `AreaChip`, `BigButton` (primary, 52dp tall), `EmptyState` (icon, headline, one line, one button), `SoftProgressBar` (6dp, rounded).
3. `ui/navigation`: `HabitOSNavHost` with a bottom bar: Today, Inbox, Plan, Routines, Me. Each tab is a placeholder showing its title.
4. Enable edge-to-edge and handle insets correctly with `Scaffold` padding.

Done when: all 5 tabs open, switching tabs keeps state, light and dark both match Part 6.

### Phase 2: Data layer

1. Entities, DAOs, converters, `AppDatabase` exactly as in Part 5. Seed the six life areas on first create.
2. DAOs expose `Flow` for lists: tasks for a day, inbox tasks, open tasks before a day, subtasks of a task, routines with steps.
3. Repositories + `SettingsStore` + `StatsStore`, all created inside `AppContainer` from `HabitOSApp`.
4. Unit tests for converters.

Done when: the app launches, the database is created, `assembleDebug` is green.

### Phase 3: Inbox (brain dump) and task editor

1. Inbox screen top: always-visible text field ‘What’s on your mind?’ and a mic button (system `RecognizerIntent` speech input; hide the button if no recognizer exists). Pressing Enter adds a task with status INBOX instantly and keeps the keyboard open.
2. List below, newest first. Swipe right = ‘Do today’ (status PLANNED, date = today). Swipe left = delete with an Undo snackbar. Tap = open the task editor.
3. Task editor (modal bottom sheet): title, notes, area chips, date picker, start-time picker, duration chips (5, 15, 25, 45, 60, 90), estimate, Big 3 star, subtasks (add, remove, check), reminder switch, Save.
4. Realistic-time helper: under the estimate show ‘Plan for X min’ where X = estimate x bufferMultiplier, rounded up to 5. Tapping it sets the duration. (People with ADHD under-estimate time, so the buffer is deliberate.)

Done when: add, edit, schedule, and delete-with-undo all work, and data survives an app restart.

### Phase 4: Today screen

1. Header: weekday, date, ‘X of Y done’ with a progress bar.
2. ‘Your Big 3’: up to 3 starred tasks for today. A 4th star shows the gentle message ‘Pick the 3 that matter most’ and is not added. Each card: checkbox, title, area chip, duration, ‘Start’ button (opens Focus mode).
3. ‘Now / Next / Later’: Now = block covering the current time (else the first unfinished Big 3). Next = the following scheduled block. Later = everything else, collapsed by default.
4. ‘Routines today’: cards for routines whose days include today, each with a ‘Run’ button (wired in Phase 8).
5. List/Timeline toggle. Timeline: 06:00 to 23:00, 64dp per hour, blocks positioned by startMinute and durationMin and coloured by area, a coral ‘now’ line that moves every minute, auto-scroll to now. Tap a block to open the editor.
6. Completing a task plays the Part 6 animation. Leave a hook for XP (Phase 10).
7. Empty state: ‘Nothing planned yet’ with a button ‘Pick your Big 3’ that opens Inbox.

Done when: tasks from the Inbox appear here, completing and un-completing works, the timeline shows blocks in the right place.

### Phase 5: Plan tab

1. Week strip (Monday to Sunday) with a dot under days that have tasks. Tap selects a day. Swipe changes week.
2. The selected day reuses the timeline from Phase 4, plus an ‘Unscheduled’ section for tasks with a date but no time.
3. Floating button ‘Schedule’ opens the task editor with the selected date filled in.
4. Overlapping blocks are drawn side by side (split the width).
5. Long-press a block: menu with ‘Move to tomorrow’ and ‘Move to next free slot’ (first gap at least as long as the task, starting from now if today).

Done when: tasks can be scheduled on any day, overlap is readable, the menu actions work.

### Phase 6: Focus mode

1. Route `focus/{taskId}`. Full screen, keep the screen on, no bottom bar.
2. Layout: task title, large ring (Canvas arc, 12dp stroke, primary on track colour), `mm:ss` in the centre, ‘of 25 min’ under it.
3. Buttons: Pause/Resume, Done (primary), ‘+5 min’, ‘Stuck? Make it smaller’.
4. Timer must be reliable: on start save a FocusSession with `endAtMillis`. Remaining time is always computed from the system clock, never by counting ticks. Pausing stores `remainingMsWhenPaused`. After rotation or process death, the screen restores from the RUNNING or PAUSED session.
5. ‘Stuck? Make it smaller’ sheet: three built-in suggestions (‘Open it and read the first line’, ‘Do just 2 minutes’, ‘Write the next 3 steps’). Choosing one creates a subtask and starts a new 2 to 5 minute focus on it. The user can also type their own.
6. On finish: alarm notification (Phase 7) and a screen ‘Nice. 25 minutes done.’ with ‘Take a 5-minute break’ (starts a 5-minute timer) and ‘Next task’.
7. Pressing Done marks the task DONE and the session DONE.

Done when: the timer survives rotation and leaving the app, pause and resume are exact, and the finish screen works.

### Phase 7: Reminders and notifications

1. Channels: `reminders` (high importance), `focus` (default), `summary` (low). Ask for `POST_NOTIFICATIONS` on API 33+ the first time a task with a reminder is saved, after a one-line explanation.
2. `ReminderScheduler` with `scheduleFor(task)` and `cancelFor(taskId)`. Four kinds: LEAD (start minus reminderLeadMin minus travelMin: ‘Starting soon: title’), START (‘Time to start: title’), NUDGE (start plus 10 min if the task was not started: ‘Still on for title? Start small.’), WRAP\_UP (end minus 10 min: ‘Wrap up soon’). At most one nudge.
3. Use `setExactAndAllowWhileIdle` when `canScheduleExactAlarms()` is true. Otherwise use `setAndAllowWhileIdle` and show a banner in Settings (Phase 11).
4. Notification actions: Start (opens Focus for that task), Snooze 5 min, Skip (status SKIPPED).
5. PendingIntent request code = hash of (taskId, kind), flags `FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT`.
6. `BootReceiver` (BOOT\_COMPLETED, TIME\_SET, TIMEZONE\_CHANGED) reschedules every future reminder. Also reschedule on app start and after any task edit. Declare receivers with `android:exported` set correctly.
7. Pure function `computeReminderTimes(task, settings)` with unit tests: normal case, no start time, travel time, times already in the past (skipped).

Done when: a task scheduled 2 minutes ahead fires LEAD/START correctly, actions work, reminders survive a phone restart, tests pass.

### Phase 8: Routines

1. Routines tab: list with name, area chip, weekday letters, step count and total minutes. Button ‘New routine’.
2. Routine editor: name, area, 7 day toggle chips, optional start time, ‘Essential’ switch (kept in bad day mode), steps (title + minutes, reorder with up/down buttons, no drag).
3. Empty state offers two templates. Morning: Drink water, Wash up, Breakfast, Plan the day (5 min). Night: Pack bag, Phone on charger, Brush teeth.
4. Run mode: full screen, one step at a time with its own timer ring (reuse the focus ring). Buttons: Done step, Skip, Back. The last screen is a small celebration.
5. A routine with a start time gets a START reminder through `ReminderScheduler`.
6. RoutineLog stores progress so leaving and coming back resumes where you stopped.

Done when: a routine can be created, scheduled, run to the end, and resumed halfway.

### Phase 9: Recovery tools

1. Rollover: `RolloverUseCase` runs on app start and from a daily WorkManager job. Every PLANNED task dated before today moves to today, its startMinute is cleared, and rolledOverCount goes up by 1. No red, no overdue list.
2. A task with rolledOverCount of 3 or more shows a soft chip ‘Keeps moving’. Tapping it offers: Make it smaller, Pick a fixed time, Drop it.
3. Bad day mode: chip ‘Rough day?’ on Today, then a sheet ‘Keep only the essentials today?’. Effect: Today shows at most 3 tasks (the Big 3, else the first 3 by time) and only essential routines. All other tasks for today move to tomorrow (never deleted) and their reminders for today are cancelled. Banner: ‘Gentle day on. Finishing one thing counts.’
4. Weekly reset: Sunday 18:00 notification from WorkManager (local time). Screen: ‘This week: X done’, then each still-open task with ‘Keep for next week’ or ‘Drop’, then ‘Pick your Big 3 for Monday’. No judging language.
5. Unit tests: rollover (past tasks move, done tasks untouched, counter increments), bad day selection.

Done when: tests pass and each tool works on a device.

### Phase 10: Rewards

1. XP: task done +10 (+10 more if Big 3), finished focus session +15, finished routine +25. Level = 1 + xp / 200.
2. A day is ‘successful’ if at least one task or routine was completed (bad day mode included).
3. Streak = consecutive successful days. If a day is missed and the user has a freeze token, the token is used silently and the streak continues. Earn 1 token each time the streak reaches a multiple of 7 (max 3). A miss with no token resets the streak with a kind message: ‘Fresh start. Day 1 is today.’
4. Rewards screen inside the Me tab: level, XP bar, streak, tokens, last 7 days as dots, and 5 achievements (First task, 3 focus sessions, 7-day streak, First routine finished, 20 tasks done).
5. Confetti when a Big 3 task is completed and a gentle ‘All done for today’ state when everything is finished.
6. Unit tests for `StreakCalculator` and `XpCalculator` using fixed dates.

Done when: tests pass and XP and streak update correctly across midnight.

### Phase 11: Settings and reliability

1. Settings: theme (System, Light, Dark), accent (6 presets: Indigo default, Teal, Rose, Amber, Sage, Slate), time buffer slider 1.0 to 2.0 in 0.25 steps, default reminder lead (0, 5, 10, 15, 30 min).
2. ‘Reliable reminders’ card with status rows and buttons: notifications allowed, exact alarms allowed (opens `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` on API 31+), battery optimisation off (opens `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`). Add this text: ‘Xiaomi, Redmi, Oppo, Vivo and some other phones also need Autostart turned on and battery set to No restrictions for HabitOS. Find both in the system settings for this app.’
3. Backup: Export JSON (`CreateDocument`) and Import JSON (`OpenDocument`) of all tables and settings with kotlinx.serialization. Import asks for confirmation, replaces data in one Room transaction, then reschedules reminders.
4. About: version number and the line ‘Your data never leaves your phone.’

Done when: each setting takes effect immediately, and export followed by import restores everything.

### Phase 12: Polish and release

1. The final custom adaptive icon (obsidian background, emerald rings, checkmark, and amber dot) is already installed; do not replace it with an indigo placeholder.
2. First-run onboarding: 3 short screens (Capture, Plan, Start small) with a Skip button, then the permission requests.
3. Empty states for every list: kind tone, one line, one action.
4. Accessibility pass: TalkBack labels, 200% font scale does not break layouts, text contrast at least 4.5:1.
5. Performance pass: lists use stable keys, no heavy work inside composition.
6. `README.md`: what the app is, how to build, how to install the APK.
7. Optional: the signed release workflow from Part 8.

Done when: every box in Part 10 is ticked.

## Part 8: GitHub Actions (APK build)

File `.github/workflows/build-apk.yml`:

```yaml
name: Build APK

on:
  push:
    branches: [ main ]
  pull_request:
  workflow_dispatch:

permissions:
  contents: read

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - uses: gradle/actions/setup-gradle@v4

      - name: Make gradlew executable
        run: chmod +x gradlew

      - name: Unit tests
        run: ./gradlew testDebugUnitTest --stacktrace

      - name: Build debug APK
        run: ./gradlew assembleDebug --stacktrace

      - uses: actions/upload-artifact@v4
        with:
          name: HabitOS-debug-apk
          path: app/build/outputs/apk/debug/*.apk
          if-no-files-found: error
```

If GitHub warns that an action version is outdated, bump it to the latest major version. The Android SDK is already installed on `ubuntu-latest` runners, so no SDK setup step is needed.

Create the fixed debug key once (run in the repo root, then commit `app/debug.keystore`):

```
keytool -genkeypair -v -keystore app/debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Android Debug,O=Android,C=US'
```

In `app/build.gradle.kts`:

```kotlin
android {
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
}
```

Optional later: a signed release build. Create a keystore (`keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias HabitOS`), convert it with `base64 -w 0 release.jks`, and add four repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Never commit `release.jks`. Add a release signing config that reads `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` from environment variables, keep `isMinifyEnabled = false` for v1, and add a second workflow `release-apk.yml` that runs on tags `v*`: checkout, setup-java 17, setup-gradle, decode the secret with `echo $KEYSTORE_BASE64 | base64 -d > $RUNNER_TEMP/release.jks`, run `./gradlew assembleRelease` with `KEYSTORE_PATH` set to that file, then attach `app/build/outputs/apk/release/*.apk` to a GitHub Release using `softprops/action-gh-release@v2` (this job needs `permissions: contents: write`).

## Part 9: When something fails

| Symptom | Fix |
| --- | --- |
| `Permission denied: ./gradlew` | Run `git update-index --chmod=+x gradlew` and keep the `chmod +x` step in the workflow |
| `Could not find or load main class org.gradle.wrapper.GradleWrapperMain` | `gradle-wrapper.jar` was git-ignored. Remove the rule and commit the jar |
| `Unsupported class file major version` | The build is not on JDK 17. Fix `setup-java` or the local JDK |
| Kotlin, Compose plugin, or KSP version error | Align versions in `libs.versions.toml`: the Compose plugin uses the Kotlin version, and the KSP release notes list which Kotlin version each KSP build needs |
| `Namespace not specified` | Add `namespace = 'com.enzatech.HabitOS'` in `app/build.gradle.kts` (use double quotes in Kotlin DSL) |
| `SDK location not found` (local only) | Create `local.properties` with `sdk.dir=` pointing to the SDK. Never commit it |
| `Manifest merger failed ... android:exported` | Add `android:exported` to every activity and receiver that has an intent filter |
| APK installs but crashes at start | Ask the user to paste the crash text (Logcat). Fix only that crash |
| ‘App not installed’ on the phone | An old build used a different signature. Uninstall once, then install. With the fixed debug key this happens only once |

## Part 10: Definition of done (v1)

- [ ] Debug APK builds on GitHub Actions on every push and installs over the previous build
- [ ] Capture a thought in 2 taps or less
- [ ] Pick a Big 3 and see the day as a timeline with a moving ‘now’ line
- [ ] Start a focus session; the timer survives rotation, pause, and leaving the app
- [ ] Reminders fire on time and survive a phone restart
- [ ] Routines can be created, scheduled, run, and resumed
- [ ] Missed tasks roll forward without any red or shaming text
- [ ] Bad day mode and weekly reset work
- [ ] XP, levels, streaks, and freeze tokens work across midnight
- [ ] Light and dark themes match Part 6, and nothing is red
- [ ] Backup export and import round-trip all data
- [ ] No INTERNET permission in the manifest
- [ ] All unit tests pass

Out of scope for v1 (put in `IDEAS.md`): Google Calendar sync, real multi-person body-doubling rooms, AI task breakdown through the Gemini API, home-screen widgets, Wear OS, cloud sync.
