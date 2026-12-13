# Smart Expense Tracker

An offline Android expense tracker built with Kotlin and Jetpack Compose. It records expenses locally and displays current-month spending summaries.

## Features

- Add, edit, and delete expenses
- Store money exactly as paise (`Long`), with Indian Rupees formatting only in the UI
- Categories: Food, Travel, Shopping, Bills, Health, and Other
- Dashboard for the current month's total, transaction count, category spending, and five most recent transactions
- Input validation for title and amount
- Local Room database with Room `Flow`, Repository, and MVVM `StateFlow`
- No network, AI, automation, APIs, or authentication

## Architecture

```text
Compose UI → ExpenseViewModel (StateFlow) → ExpenseRepository → Room DAO (Flow) → SQLite
```

Key implementation packages:

- `data/local`: Room entity, DAO, and database
- `data/repository`: repository abstraction over the DAO
- `ui/expenses`: dashboard, Material 3 add/edit dialog, UI state, and ViewModel

## Setup

1. Open the project in Android Studio.
2. Use JDK 11 and an Android SDK that includes API 36.
3. Sync Gradle and run the `app` configuration on an emulator or device running Android 7.0 (API 24) or higher.

The database is named `expense_tracker.db` and is stored in the app's private on-device storage. Clearing app data removes the recorded expenses.

## Commands

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

## Toolchain compatibility

The project keeps AGP 8.11.2, Kotlin 2.0.21, Gradle 8.13, and compile SDK 36. AndroidX Core 1.15.0, Lifecycle 2.8.7, and Activity Compose 1.10.1 are selected to remain compatible with that toolchain and the Compose BOM 2024.09.00.
