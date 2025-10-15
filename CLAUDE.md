# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**Visitor Management System** - A complete Android application for managing visitor entries with offline-first architecture. The app allows security personnel to register visitors, track check-ins/check-outs, and view visitor logs by date.

**Key Technologies:**
- Kotlin 2.0.21
- Jetpack Compose with Material3
- Room Database (SQLite) for local persistence
- Retrofit for REST API communication
- CameraX for photo capture
- Hilt for Dependency Injection
- Coroutines & Flow for async operations
- WorkManager for background sync
- Navigation Compose for screen navigation
- Minimum SDK: 24 (Android 7.0)
- Target SDK: 36
- Compile SDK: 36
- Java 17+ required (uses Android Studio's bundled JDK 21)

## Important Configuration

**Java Version:** The project requires Java 17+. It's configured to use Android Studio's bundled JDK 21 in `gradle.properties`:
```properties
org.gradle.java.home=C\:\\Program Files\\Android\\Android Studio\\jbr
```

**KSP Version:** Currently using KSP 2.0.21-1.0.28 (compatible with Kotlin 2.0.21)

## Build Commands

### Build and install
```bash
# Build debug APK
./gradlew assembleDebug

# Build and install on connected device/emulator
./gradlew installDebug

# Clean build
./gradlew clean build
```

### Run tests
```bash
# Run unit tests (JVM)
./gradlew test

# Run instrumented tests (requires emulator/device)
./gradlew connectedAndroidTest
```

### Launch app on emulator
```bash
# After installation, launch the app
adb shell am start -n com.example.visitormanagement/.MainActivity
```

### Database management
```bash
# Clear app data (resets database)
adb shell pm clear com.example.visitormanagement
```

## Project Structure

**Package:** `com.example.visitormanagement`

### Main source: `app/src/main/java/com/example/visitormanagement/`

```
├── MainActivity.kt                      # Main activity with Navigation
├── VisitorManagementApp.kt             # Application class (Hilt + WorkManager)
│
├── presentation/                        # UI Layer (Compose)
│   ├── home/
│   │   └── HomeScreen.kt               # Home screen with navigation buttons
│   ├── visitor/
│   │   ├── NewVisitorScreen.kt         # Visitor entry form
│   │   └── NewVisitorViewModel.kt      # ViewModel for visitor entry
│   └── viewvisitors/
│       ├── ViewVisitorsScreen.kt       # Date-filtered visitor list
│       └── ViewVisitorsViewModel.kt    # ViewModel for visitor list
│
├── domain/                              # Domain Layer (Business Logic)
│   ├── model/
│   │   └── Models.kt                   # Domain models (Visitor, Destination, enums)
│   └── repository/
│       └── VisitorRepository.kt        # Repository interface
│
├── data/                                # Data Layer (Database + API)
│   ├── local/
│   │   ├── VisitorDatabase.kt          # Room database
│   │   ├── Converters.kt               # Type converters for Room
│   │   ├── DatabasePopulator.kt        # Sample data populator
│   │   ├── entity/
│   │   │   ├── VisitorEntity.kt        # Visitor table entity
│   │   │   └── DestinationEntity.kt    # Destination table entity
│   │   └── dao/
│   │       ├── VisitorDao.kt           # Visitor database operations
│   │       └── DestinationDao.kt       # Destination database operations
│   ├── remote/
│   │   ├── VisitorApi.kt               # Retrofit API interface
│   │   └── dto/
│   │       └── ApiModels.kt            # API request/response models
│   └── repository/
│       └── VisitorRepositoryImpl.kt    # Repository implementation
│
├── di/
│   └── AppModule.kt                    # Hilt dependency injection module
│
├── worker/
│   └── SyncWorker.kt                   # Background sync worker
│
└── ui/theme/                            # Theme configuration
    ├── Color.kt
    ├── Type.kt
    └── Theme.kt
```

### Resources: `app/src/main/res/`
```
├── xml/
│   └── file_paths.xml                  # FileProvider configuration for camera
└── values/
    ├── strings.xml
    └── themes.xml
```

### Configuration
```
├── gradle/libs.versions.toml           # Version catalog (20+ dependencies)
├── app/build.gradle.kts                # App module build configuration
├── build.gradle.kts                    # Root project configuration
├── gradle.properties                   # Java home configuration
└── app/src/main/AndroidManifest.xml    # App manifest with permissions
```

## Architecture & Design Patterns

### Clean Architecture (3 Layers)
1. **Presentation Layer:** Compose UI + ViewModels (MVVM pattern)
2. **Domain Layer:** Business logic, models, repository interfaces
3. **Data Layer:** Room database + Retrofit API + Repository implementations

### Key Architectural Decisions

**Offline-First:**
- All data stored locally in Room database first
- Background sync to server via WorkManager (every 15 minutes)
- App works without internet connection

**Single Activity Architecture:**
- One MainActivity with Navigation Compose
- Three main destinations: home, new_visitor, view_visitors

**Dependency Injection:**
- Hilt for compile-time DI
- Singleton scope for database, repository, API client
- ViewModelScope for UI state management

**State Management:**
- StateFlow for reactive UI state
- Flow for database queries (reactive data streams)
- Coroutines for async operations

## Database Schema

### Room Database: `visitor_db`

**Tables:**

1. **visitors** (VisitorEntity)
   - `id` (PrimaryKey, autoGenerate): Long
   - `visitorName`: String
   - `phoneNumber`: String?
   - `idType`: String? (AADHAAR, PAN, DRIVING_LICENSE, etc.)
   - `idNumber`: String?
   - `purpose`: String?
   - `destinationType`: String (plot, resident, office)
   - `destinationId`: String
   - `destinationName`: String
   - `checkInTime`: Long (timestamp)
   - `checkOutTime`: Long? (timestamp)
   - `photoPath`: String? (camera photo path)
   - `exitPhotoPath`: String?
   - `expectedDuration`: String?
   - `escortRequired`: Boolean
   - `isSynced`: Boolean (sync status)
   - `serverId`: String? (server-side ID)
   - `createdAt`: Long (timestamp)
   - `updatedAt`: Long (timestamp)

2. **destinations** (DestinationEntity)
   - `id` (PrimaryKey): String
   - `type`: String (plot, resident, office)
   - `name`: String
   - `details`: String?

**Sample Data:** Pre-populated on first launch
- 8 Plots: Plot 101-402 across Blocks A-D
- 8 Residents: John Smith, Sarah Johnson, etc.
- 6 Offices: Admin Office, Security Office, etc.

## Key Features Implemented

### 1. Home Screen (`HomeScreen.kt`)
- Welcome screen with two navigation buttons
- "New Visitor Entry" - Navigate to registration form
- "View Visitors" - Navigate to visitor log with date picker

### 2. Visitor Entry Form (`NewVisitorScreen.kt`)
- **Destination Selection:**
  - Dropdown for destination type (Plot/Resident/Office)
  - Dynamic destination dropdown based on type
  - Populated from Room database
- **Visitor Details:**
  - Name (required)
  - Phone number
  - ID Type dropdown (Aadhaar, PAN, Driving License, Passport, Voter ID, Other)
  - ID Number
  - Purpose of visit
  - Expected duration
  - Escort required (toggle)
- **Photo Capture:** CameraX integration for visitor photo
- **Submit Button:** Saves visitor to database with current timestamp
- **Validation:** Name and destination are required
- **Navigation:** Back button to return to home

### 3. View Visitors Screen (`ViewVisitorsScreen.kt`)
- **Date Picker:** Material3 DatePickerDialog for date selection
- **Date Display:** Selected date shown in prominent card
- **Visitor List:** LazyColumn of visitor cards for selected date
- **Visitor Card Details:**
  - Visitor name (large, primary color)
  - Destination with type
  - Phone number, ID info, Purpose
  - Check-in time (formatted as "hh:mm a")
  - Check-out time or "Still on premises"
- **Empty State:** Message when no visitors found
- **Loading State:** Progress indicator while fetching
- **Error State:** Error message display
- **Navigation:** Back button to return to home

### 4. Background Sync (`SyncWorker.kt`)
- Periodic sync every 15 minutes
- Syncs unsynced visitors to server
- Requires network connectivity
- Handles photo upload as multipart form data
- Marks records as synced after successful upload

### 5. Database Population (`DatabasePopulator.kt`)
- Runs once on first launch
- Uses SharedPreferences flag: "is_first_launch"
- Populates destinations table with sample data
- Ensures destination dropdowns are never empty

## API Configuration

**Base URL:** `https://your-api-url.com/` (placeholder, needs configuration)

**Authentication:** Bearer token stored in EncryptedSharedPreferences

**Endpoints:**
- `POST /api/auth/login` - User authentication
- `POST /api/visitors` - Create visitor (multipart with photo)
- `PUT /api/visitors/{id}/checkout` - Check out visitor
- `GET /api/destinations?type={type}` - Fetch destinations by type

**Security:**
- OkHttp interceptor adds auth token to all requests
- EncryptedSharedPreferences for secure token storage (AES256_GCM)
- HttpLoggingInterceptor for debugging (level: BODY)

## Important Implementation Details

### Navigation Flow
```
MainActivity (Hilt)
  └── VisitorManagementNavHost
        ├── "home" (HomeScreen) [START DESTINATION]
        ├── "new_visitor" (NewVisitorScreen)
        └── "view_visitors" (ViewVisitorsScreen)
```

### ViewModel Pattern
```kotlin
// StateFlow for UI state
private val _uiState = MutableStateFlow(UiState())
val uiState: StateFlow<UiState> = _uiState.asStateFlow()

// Flow for database queries
val destinations: StateFlow<List<Destination>> =
    repository.getDestinations(type)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
```

### Database Queries (VisitorDao.kt)
```kotlin
// All visitors (latest first, limited to 100)
@Query("SELECT * FROM visitors ORDER BY checkInTime DESC LIMIT 100")
fun getAllVisitors(): Flow<List<VisitorEntity>>

// Visitors by date range (for View Visitors screen)
@Query("SELECT * FROM visitors WHERE checkInTime >= :startOfDay AND checkInTime <= :endOfDay ORDER BY checkInTime DESC")
fun getVisitorsByDateRange(startOfDay: Long, endOfDay: Long): Flow<List<VisitorEntity>>

// Unsynced visitors (for background sync)
@Query("SELECT * FROM visitors WHERE isSynced = 0")
suspend fun getUnsyncedVisitors(): List<VisitorEntity>
```

### Date Handling (ViewVisitorsViewModel.kt)
```kotlin
// Calculate start and end of day for filtering
val calendar = Calendar.getInstance()
calendar.timeInMillis = dateMillis
calendar.set(Calendar.HOUR_OF_DAY, 0)
calendar.set(Calendar.MINUTE, 0)
calendar.set(Calendar.SECOND, 0)
calendar.set(Calendar.MILLISECOND, 0)
val startOfDay = calendar.timeInMillis

calendar.set(Calendar.HOUR_OF_DAY, 23)
calendar.set(Calendar.MINUTE, 59)
calendar.set(Calendar.SECOND, 59)
calendar.set(Calendar.MILLISECOND, 999)
val endOfDay = calendar.timeInMillis
```

## Permissions Required

Defined in `AndroidManifest.xml`:
- `android.permission.CAMERA` - For visitor photo capture
- `android.permission.INTERNET` - For API sync
- `android.permission.ACCESS_NETWORK_STATE` - For network connectivity check

## Dependency Versions (libs.versions.toml)

**Core:**
- Kotlin: 2.0.21
- Compose BOM: 2024.12.01
- Hilt: 2.52
- Room: 2.6.1

**Networking:**
- Retrofit: 2.11.0
- OkHttp: 4.12.0
- Gson: 2.11.0

**Camera & Images:**
- CameraX: 1.4.1
- Coil (image loading): 2.7.0

**Background Work:**
- WorkManager: 2.10.0

**Other:**
- Navigation Compose: 2.8.5
- Hilt Navigation Compose: 1.2.0
- Security Crypto: 1.1.0-alpha06
- KSP: 2.0.21-1.0.28

## Development Workflow

### Adding a New Screen
1. Create Composable in `presentation/[feature]/`
2. Create ViewModel if needed
3. Add navigation route in MainActivity.kt
4. Add navigation action in parent screen
5. Update dependencies in AppModule.kt if needed

### Adding a New Database Table
1. Create Entity in `data/local/entity/`
2. Create DAO in `data/local/dao/`
3. Add to `@Database` annotation in VisitorDatabase.kt
4. Increment database version
5. Add migration if needed

### Adding a New API Endpoint
1. Add method to VisitorApi.kt
2. Create DTO models in `data/remote/dto/ApiModels.kt`
3. Add repository method in VisitorRepository.kt
4. Implement in VisitorRepositoryImpl.kt

## Common Issues & Solutions

### Issue: Empty dropdown in New Visitor Entry
**Solution:** Database needs to be populated. First launch automatically populates sample data via DatabasePopulator.

### Issue: Build fails with Java version error
**Solution:** Ensure `gradle.properties` points to Android Studio's JDK 21:
```properties
org.gradle.java.home=C\:\\Program Files\\Android\\Android Studio\\jbr
```

### Issue: KSP not compatible error
**Solution:** Use KSP version 2.0.21-1.0.28 (matches Kotlin 2.0.21)

### Issue: App crashes on first launch
**Solution:** Check if camera permission is granted. MainActivity requests it on launch.

### Issue: WorkManager not triggering sync
**Solution:** Ensure device has network connectivity. WorkManager requires CONNECTED NetworkType.

## Testing Notes

**Unit Tests:** Located in `app/src/test/`
- Test ViewModels with mocked repositories
- Test repository implementations with fake DAOs

**Instrumented Tests:** Located in `app/src/androidTest/`
- Test Room database operations
- Test Compose UI with ComposeTestRule
- Test navigation flows

**Manual Testing:**
1. Launch app - should show Home Screen
2. Click "New Visitor Entry" - should navigate to form
3. Select destination type - dropdown should populate with options
4. Fill form and submit - should save and navigate back
5. Click "View Visitors" - should show date picker and visitor list
6. Select date - should filter visitors for that date

## Future Enhancements

**Potential additions:**
- Checkout functionality for active visitors
- Search/filter visitors by name or destination
- Export visitor log to PDF/Excel
- QR code generation for visitor passes
- Push notifications for visitor arrivals
- Biometric authentication for security personnel
- Dashboard with visitor statistics
- Multi-language support

## Important Files to Review

When starting a new session, review these key files to understand the implementation:
1. `MainActivity.kt` - Navigation setup
2. `AppModule.kt` - Dependency injection
3. `VisitorDatabase.kt` - Database schema
4. `NewVisitorScreen.kt` - Main feature UI
5. `ViewVisitorsScreen.kt` - Date filtering logic
6. `VisitorRepositoryImpl.kt` - Data operations

## Build Configuration Notes

**Gradle Configuration:**
- Uses Kotlin DSL (build.gradle.kts)
- Version Catalog for dependency management
- KSP for Room annotation processing
- KAPT for Hilt annotation processing
- ProGuard disabled (can enable for production)

**Build Variants:**
- Debug: Includes logging, no minification
- Release: Ready for minification and obfuscation (ProGuard rules needed)

**Minimum Requirements:**
- Android 7.0 (API 24) or higher
- Device with camera (for photo capture)
- 50MB free storage (for database and photos)

---

**Last Updated:** 2025-10-15
**Project Status:** ✅ Fully Functional - Multi-screen app with database, navigation, and camera integration
