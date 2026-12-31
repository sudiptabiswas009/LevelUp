# LevelUp

**Build your world. Build yourself.**

LevelUp is an offline Android app for daily routines and vocabulary practice. Keep a recurring task list, study 630 English words, and review what you did on any day. If you like RPG progression, you can earn XP and choose your own rewards along the way.

[Download the 1.5 debug APK](https://github.com/sudiptabiswas009/LevelUp/releases/download/v1.5/LevelUp-1.5-debug.apk) · [Release notes](https://github.com/sudiptabiswas009/LevelUp/releases/tag/v1.5) · [Build from source](#build-from-source)

**Requires Android 16 or later (API 36+).** No account or internet connection is needed to use the app.

## Screenshots

<table>
  <tr>
    <td width="33%"><img src="docs/screenshots/home.png" alt="Home with daily routines, XP and the vocabulary shortcut" width="260"></td>
    <td width="33%"><img src="docs/screenshots/words.png" alt="Shuffled vocabulary list with search, topic filters and read counts" width="260"></td>
    <td width="33%"><img src="docs/screenshots/map.png" alt="Highland Pass with numbered levels and the current avatar" width="260"></td>
  </tr>
  <tr>
    <th>Home</th>
    <th>Words</th>
    <th>Level map</th>
  </tr>
</table>

## Start using LevelUp

1. Install the APK from [GitHub Releases](https://github.com/sudiptabiswas009/LevelUp/releases). If you already use a compatible build, install the update over it to keep your data. Android requires the same signing certificate for an in-place update.
2. Choose a player name and avatar. A new profile starts at Level 1 with 0 XP and an empty task list.
3. Open **Add** to create a routine. Leave the weekdays unselected for a daily task, or choose specific days. Completing a task records that day’s result and keeps the routine for next time.
4. For reminders, choose a time and reminder preference, then allow notifications in **Profile**. Android may delay reminders when precise alarms are unavailable.

## What changed in 1.5

**Words** replaces Quests in the bottom navigation. The focus timer moved to **Home**.

- Browse 21 sets across 10 topics. The list opens in random order. Tap **Shuffle** for another order, or filter by set, topic or learning status.
- Tap a word to see its part of speech, meaning, synonyms and example sentence. Each opening adds one read. In **Practice**, revealing the answer counts as one read.
- **Mark as learned** is a separate choice. Scrolling and rotating the screen leave the read count unchanged.

## Review progress and set rewards

Open **Progress** to compare today with the last 7 or 30 days. Tap a date in **Analysis** to review completed and planned tasks. Editing or archiving a task keeps its historical results.

With gamification enabled, every 500 XP adds one level. Open **Home → Level map**, tap a numbered stop and choose **Set reward**. You can plan rewards ahead of time and claim each once you reach its level. Vocabulary reads do not award XP.

## Local data

Room stores task definitions, daily records, player data and level rewards in SQLite. Vocabulary progress and theme preferences use local Android preferences. The app has no cloud sync.

**Profile → Export** saves a JSON snapshot of your player, current tasks and level rewards. It omits vocabulary progress and full task history. There is no in-app restore flow. Uninstalling or clearing app storage can erase local progress.

## Build from source

Open the repository root in Android Studio with the Android 37 SDK platform installed. Use the bundled Gradle wrapper and Android Studio’s Gradle JDK. The 1.5 build was verified with JDK 25. The Java source and target compatibility level is 11.

On Windows, run these commands in PowerShell from the project root.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest lintDebug
.\gradlew.bat connectedDebugAndroidTest
```

On macOS or Linux, replace `.\gradlew.bat` with `./gradlew`. The connected tests require an Android device or emulator running API 36 or newer. Use a dedicated test device because instrumentation can replace or remove the installed debug app.

Gradle writes the debug APK to `app/build/outputs/apk/debug/app-debug.apk`. Local builds normally use the developer’s own debug key.

## Project layout

| Path | Contents |
| --- | --- |
| `app/src/main/java/frontend/` | Activity, fragments, view models, adapters and custom views |
| `app/src/main/java/backend/` | Room entities and DAOs, repositories, progression rules and reminders |
| `app/src/main/res/` | Native XML layouts, Material themes, icons and artwork |
| `app/src/main/assets/vocabulary.json` | Bundled English word sets |
| `app/schemas/` | Versioned Room schemas |
| `app/src/test/` and `app/src/androidTest/` | JVM and Android instrumentation tests |

The application ID is `com.example.levelup`. The 1.5 debug build passed 7 JVM tests and 23 Android tests on an Android 17 emulator.
