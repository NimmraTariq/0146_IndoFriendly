# IndoFriendly

IndoFriendly is an Android application designed to help international students studying in Indonesia understand everyday Indonesian language, local etiquette, cultural traditions, and local places offering affordable groceries, imported ingredients, cultural clothing, and international cuisines.

This project is developed for the **Mobile Application Development** course at **Universitas Muhammadiyah Yogyakarta (UMY)** and strictly follows **IndoFriendly Software Requirement Specification (SRS) v0.2**.

---

## Project Scope & User Roles

The system supports two isolated roles (`FR-007`–`FR-012`):

- **International Student (`STUDENT`)**: Registers through the app, uses the AI Language & Culture Assistant, manages personal AI history (view, search, edit personal notes, delete), exports history to UTF-8 text files and reads them in-app, browses/searches the Local Guide, and views their profile.
- **Administrator (`ADMIN`)**: Provisioned only via a server-side seed script (no in-app Admin registration or role promotion). Browses/searches the Local Guide, adds/edits/deletes places, and views their profile.

---

## Feature Checklist (SRS v0.2)

### 1. Authentication & Session Management (`UC-01`–`UC-03`, `FR-001`–`FR-007`)
- [x] Login screen UI & Register screen UI (Jetpack Compose, Material 3)
- [x] Client-side and server-side form validation (field-level errors)
- [x] Student registration through `POST /api/v1/auth/register` (assigns `STUDENT`, bcrypt password hash, rejects `role` field and duplicate email with `409`)
- [x] Login through `POST /api/v1/auth/login` for `STUDENT` and `ADMIN`
- [x] 15-minute HS256 JWT access tokens & 7-day rotating opaque refresh tokens (SHA-256 hash stored in `auth_tokens`)
- [x] Silent token refresh via OkHttp `TokenAuthenticator` (single retry on `401`, clears session with `"Please log in again"` on refresh failure)
- [x] Session restore on app startup using app-private Jetpack DataStore Preferences
- [x] Logout via `POST /api/v1/auth/logout` with back stack cleared

### 2. Role-Based Access Control (`FR-008`–`FR-012`)
- [x] `STUDENT` bottom navigation: **Assistant**, **History**, **Guide**, **Profile**
- [x] `ADMIN` bottom navigation: **Places**, **Profile**
- [x] Profile screen loaded from `GET /api/v1/me` (Admin home country displays `"–"`)
- [x] Backend JWT verification (`401`), role authorization (`403`), and AI history ownership enforcement (`404`)

### 3. AI Language & Culture Assistant (`UC-04`, `UC-05`, `UC-08`, `FR-013`–`FR-023`)
- [x] Topic selector (`TRANSLATION` default, `CULTURE`) and 1–500 character question validation
- [x] Backend-only Gemini API integration (`POST /api/v1/ai/ask`, 30s timeout, `502`/`504` handling without saving partial records)
- [x] AI safety notice shown on every answer (`"AI-generated answer. Please double-check important information with local people."`)
- [x] Full CRUDS for personal AI history: list newest first, search (`q`) + topic filter (`AND`), view detail, edit personal note (`PATCH /api/v1/ai/history/{id}`), delete with confirmation dialog (`DELETE /api/v1/ai/history/{id}`)
- [x] Local UTF-8 file export to app-private `exports/IndoFriendly_AI_History_<yyyyMMdd_HHmmss>.txt` with atomic write (`"No entries to export"` / `"Export failed"`)
- [x] In-app Exported Files list (newest first) and text viewer (`"Cannot open file"` on error)

### 4. Local Guide & Admin Place Management (`UC-06`, `UC-07`, `FR-024`–`FR-030`)
- [x] Five seeded categories (`GET /api/v1/categories`) with dynamically calculated `place_count`
- [x] Browse and search places (`GET /api/v1/places`, sorted by name) with combined `AND` filters: keyword `q`, `category_id`, and `price_level` (`BUDGET`, `MODERATE`, `PREMIUM`)
- [x] Place detail screen (`GET /api/v1/places/{id}`)
- [x] Admin-only create, edit, and delete places (`POST`, `PATCH`, `DELETE /api/v1/places/{id}`) with `FR-028` validation and delete confirmation dialogs
- [x] Student UI hides all Admin Add/Edit/Delete controls

---

## Technology Stack & Architecture

### Android Client (`minSdk = 26`, Android 8.0+)
- **UI**: Jetpack Compose & Material 3 (English UI, loading / empty / error states on every data screen)
- **Architecture**: MVVM (`ViewModel` + `StateFlow`), Repository layer, manual DI via `AppContainer` & `IndoFriendlyApp`
- **Navigation**: Navigation Compose (`AuthGraph`, `StudentGraph`, `AdminGraph`)
- **Networking**: Retrofit 2 + Gson + OkHttp (`AuthInterceptor`, `TokenAuthenticator`, `HttpLoggingInterceptor` at `BASIC` level)
- **Storage**: Jetpack DataStore Preferences (tokens + role) and app-private file storage (`exports/`) for exported text files. **Room / local SQLite is not used.**

### Backend & Database (Local XAMPP)
- **Runtime**: PHP 8.x on Apache (XAMPP) with `.htaccess` URL rewriting and `Authorization` header passthrough
- **Database**: MySQL / MariaDB (`utf8mb4`) via PHP PDO prepared statements (`users`, `auth_tokens`, `categories`, `places`, `ai_explanations`)
- **External Service**: Google Gemini API over HTTPS called **only** from `backend/src/GeminiClient.php`

---

## REST API Endpoints (`/api/v1`)

| Group | Method | Endpoint | Access |
| :--- | :--- | :--- | :--- |
| Health | `GET` | `/health` | Public |
| Auth | `POST` | `/auth/register` | Public |
| Auth | `POST` | `/auth/login` | Public |
| Auth | `POST` | `/auth/refresh` | Refresh token in body |
| Auth | `POST` | `/auth/logout` | Refresh token in body |
| Profile | `GET` | `/me` | Any authenticated role |
| Categories | `GET` | `/categories` | Any authenticated role |
| Places | `GET` | `/places` | Any authenticated role |
| Places | `GET` | `/places/{id}` | Any authenticated role |
| Places | `POST` | `/places` | `ADMIN` only |
| Places | `PATCH` | `/places/{id}` | `ADMIN` only |
| Places | `DELETE` | `/places/{id}` | `ADMIN` only |
| AI | `POST` | `/ai/ask` | `STUDENT` only |
| AI | `GET` | `/ai/history` | `STUDENT` only |
| AI | `GET` | `/ai/history/{id}` | `STUDENT` only (owner) |
| AI | `PATCH` | `/ai/history/{id}` | `STUDENT` only (owner) |
| AI | `DELETE` | `/ai/history/{id}` | `STUDENT` only (owner) |

---

## Setup & Installation Guide

### 1. Prerequisites
- **Android Studio** with Android SDK (API 26+ emulator or physical Android 8.0+ device)
- **XAMPP** (Apache, PHP 8.x with `pdo_mysql` and `curl` enabled, MySQL / MariaDB)
- Internet access on the XAMPP host computer so PHP can reach the Gemini API over HTTPS

### 2. Configure XAMPP & Apache
1. Start **Apache** and **MySQL** in the XAMPP Control Panel.
2. Expose the repository's `backend/` folder under XAMPP (for example by copying/linking the project into `htdocs/indofriendly` or configuring an Apache `Alias /indofriendly` with `AllowOverride All`) so that `backend/public/index.php` serves `/indofriendly/backend/public/api/v1/`.
3. Ensure Apache `mod_rewrite` is enabled so `backend/public/.htaccess` forwards API routes and preserves the `Authorization` header.
4. For physical-device demos on the same Wi-Fi/LAN, allow inbound traffic on Apache's port (`80`) in Windows Firewall for the Private network.

### 3. Import Database Schema & Seed Data
Run the SQL and PHP scripts in this exact order:

```powershell
# 1. Create database and 5 tables (utf8mb4)
mysql -u root < backend/database/schema.sql

# 2. Seed the 5 fixed categories (idempotent)
mysql -u root < backend/database/seed.sql

# 3. Create the initial ADMIN account (hashes password with bcrypt)
php backend/database/seed_admin.php admin@indofriendly.local "AdminPass123" "IndoFriendly Admin"

# 4. Seed the 20 Yogyakarta-area places (idempotent; requires an ADMIN account)
mysql -u root < backend/database/seed_places.sql
```

*(You can also import `schema.sql`, `seed.sql`, and `seed_places.sql` via phpMyAdmin, running `seed_admin.php` from the terminal before `seed_places.sql`.)*

### 4. Configure Server Secrets (`backend/config/config.php`)
1. Copy `backend/config/config.example.php` to `backend/config/config.php`.
2. Edit `backend/config/config.php` (this file is listed in `.gitignore` and must **never** be committed):
   - `db`: verify MySQL `dsn`, `user`, and `pass`
   - `jwt.secret`: replace with a random string of at least 32 characters
   - `gemini.api_key`: add your server-side Gemini API key
   - `gemini.model`: set the Gemini model name (e.g., `gemini-2.5-flash`)
3. Verify the API is running: open `http://localhost/indofriendly/backend/public/api/v1/health` in a browser (`{"success":true,"message":"OK",...}`).

### 5. Run Automated Tests
```powershell
# Backend tests (in-memory SQLite PDO, no live Gemini quota used)
php backend/tests/smoke_test.php
php backend/tests/features_test.php

# Android unit tests & debug APK build
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

### 6. Build & Run the Android App
1. Open the project in Android Studio and let Gradle sync finish.
2. Check `app/src/main/java/com/example/indofriendly/data/remote/ApiConfig.kt`:
   - **Android Emulator**: keep `http://10.0.2.2/indofriendly/backend/public/api/v1/`
   - **Physical Android device on same Wi-Fi/LAN**: replace `10.0.2.2` with your PC's LAN IPv4 address (for example `http://192.168.1.10/indofriendly/backend/public/api/v1/`). Keep the trailing `/`.
3. Start an Android 8.0+ (API 26+) emulator or connect your device and run the `app` configuration.

---

## Test Accounts

- **Admin (`ADMIN`)**: Use the email and password you passed to `backend/database/seed_admin.php` (for example `admin@indofriendly.local` / `AdminPass123`). Admin accounts cannot be created in the app (`FR-007`).
- **International Student (`STUDENT`)**: Open the **Register** screen in the app and create any student account (name, unique email, home country, password with 8+ chars including at least 1 letter and 1 digit).

---

## Security & Scope Notes

- Passwords are stored using PHP `password_hash()` (`PASSWORD_BCRYPT`) and are never logged or returned (`NFR-004`).
- All SQL queries use PDO prepared statements (`NFR-006`).
- `backend/config/config.php` is gitignored and lives outside `backend/public/` (`NFR-007`).
- Only the question text and topic are sent to Gemini; student name and email are never sent (`NFR-010`).
- Local HTTP cleartext traffic is enabled via `network_security_config.xml` strictly for the local XAMPP demonstration (`Section 6.7`).
- Features explicitly excluded by SRS Section 6.9 (Room/offline DB, category CRUD, buddy chat, maps/GPS, image uploads, admin registration, direct Android-to-Gemini calls, cloud deployment) are intentionally omitted.

---

## Repository

https://github.com/NimmraTariq/0146_IndoFriendly

## Weekly Progress

Below is the weekly development timeline of **IndoFriendly**, reconstructed directly from the Git commit history:

### 📅 Week 1 (9 Nov – 15 Nov 2026)
- **Application Entry Point & Dependency Container** (`229d5d0`, `954b194`): Created the custom `IndoFriendlyApp` Application class, registered it in `AndroidManifest.xml`, and introduced `AppContainer` as the centralized manual dependency container for networking, session management, and repositories without heavy DI frameworks.
- **API Error Handling & Base URL Configuration** (`c026180`, `3e0de03`): Implemented the `ApiResult` sealed class (`Success` / `Error`) alongside `safeApiCall` to parse standardized backend JSON envelopes (`success`, `message`, `data`, `errors`) and field-level validation errors (`422`), and created `ApiConfig` to configure the local XAMPP REST API base URL (`10.0.2.2` for emulator and LAN IP for physical devices).

### 📅 Week 2 (16 Nov – 22 Nov 2026)
- **Project Initialization & Core Dependencies** (`4a0ae92`, `2fd96f4`, `7e8ac00`, `8d487a5`): Set up the Android project with Kotlin, Jetpack Compose, and Material 3; added Navigation Compose, ViewModel Compose, Retrofit, Gson, and OkHttp dependencies; configured the `INTERNET` permission and application label in `AndroidManifest.xml`; and stopped tracking IDE-specific `.idea` workspace files in Git.
- **Authentication Data Models & Navigation Setup** (`8df38bf`, `3da316c`): Defined the initial authentication UI models (`LoginUiState`, `RegisterUiState`, `UserRole`) and established the Navigation Compose `Screen` route definitions and `AppNavHost` structure for transitioning between authentication screens.
- **MVVM Form State & Auth Screens** (`dd8e2f4`, `094fa99`, `8eba0f6`): Implemented `AuthViewModel` using `StateFlow` for reactive form state management and client-side validation, and built the Material 3 `LoginScreen` and `RegisterScreen` composables with password visibility toggles and inline validation feedback.
- **Initial Project Documentation** (`a75d507`): Created the initial `README.md` outlining the IndoFriendly project scope, technology stack, layered MVVM architecture, and Week 1 milestone summary.

### 📅 Week 3 (23 Nov – 29 Nov 2026)
- **UI Preview Screenshots** (`e6f35b4`): Captured and added visual screenshots of the Register (`screenshots/register.jpg`) and Login (`screenshots/login.jpg`) Jetpack Compose screens to `README.md` to document early UI progress.
- **SRS v0.2 Scope & Documentation Alignment** (`83d6b5d`): Reviewed and updated `README.md` to align the feature checklist, role definitions (`STUDENT` and `ADMIN`), architectural constraints (no Room/local SQLite, server-side Gemini API only), and security requirements with IndoFriendly SRS v0.2.

### 📅 Week 4 (30 Nov – 6 Dec 2026)
- **Authentication Model Refactoring** (`12597c0`): Refactored `AuthModels.kt` to match the SRS v0.2 data dictionary fields and prepare clean state structures for upcoming API request/response integration.
- **Form Validation Hardening** (`b90815c`): Strengthened client-side validation logic in `Validators.kt` and `AuthViewModel` for full name length, email format, password complexity (minimum 8 characters with letters and digits), and confirmation matching, ensuring clear field-level error messages before submission.

### 📅 Week 5 (7 Dec – 13 Dec 2026)
- **Platform Compatibility & Local Network Config** (`8feb1b9`): Set `minSdk = 26` (Android 8.0+) in `app/build.gradle.kts` per `NFR-017`, and configured `network_security_config.xml` to permit local HTTP cleartext traffic strictly for connecting to the local XAMPP backend over LAN or `10.0.2.2`.
- **Strict SRS Registration Compliance** (`a03e46e`): Removed the unsupported local-student registration role in accordance with SRS Section 6.9, enforced `STUDENT`-only public registration (`FR-001`, `FR-007`), and added the required `home_country` (2–80 characters) field and validation rules to `RegisterScreen` and `AuthViewModel`.
- **MySQL Database Schema & Fixed Category Seed** (`097dccc`): Authored `backend/database/schema.sql` using `utf8mb4` with all five interconnected tables (`users`, `auth_tokens`, `categories`, `places`, `ai_explanations`), foreign keys (`ON DELETE RESTRICT` / `ON DELETE CASCADE`), and query indexes, plus `backend/database/seed.sql` for the five predefined Local Guide categories (`Budget Groceries`, `Imported Groceries`, `Cultural Clothing (Buy)`, `Cultural Clothing (Rent)`, and `Restaurants`).

### 📅 Week 6 (14 Dec – 20 Dec 2026)
- **Core Backend Utilities & JWT Support** (`96bfeb5`): Built the foundational PHP REST API infrastructure under `backend/src/`, including `ApiException` for standardized HTTP error responses, `Database` for PDO prepared-statement connections (`NFR-006`), `Jwt` for HS256 token signing and verification (`NFR-005`), and `Request` for parsing JSON bodies, query parameters, and headers.
- **Bearer Authentication Guard & Health Endpoint** (`874a45c`): Implemented `Auth` middleware helpers (`Auth::user`, `Auth::requireRole`) to enforce `401` token validation and `403` role-based access control (`FR-008`, `FR-009`), and added `HealthController` (`GET /api/v1/health`) for verifying backend service availability.
- **Front Controller, Router & Apache Rewrite Config** (`85b8d50`): Built the `App` REST router, `backend/public/index.php` front controller with uniform JSON envelope formatting (`success`, `message`, `data`, `errors`), and `backend/public/.htaccess` to enable clean URL routing and preserve the `Authorization` header on XAMPP Apache.

### 📅 Week 7 (21 Dec – 27 Dec 2026)
- **Authentication, Profile Endpoints & Admin Seed Script** (`d396d86`): Extended `Request` and `App` with numeric `{id}` path-parameter routing; implemented `AuthController` (`POST /auth/register`, `/auth/login`, `/auth/refresh` with single-use SHA-256 token rotation, and `/auth/logout` revocation) using `PASSWORD_BCRYPT` (`FR-001`–`FR-006`, `NFR-004`); implemented `MeController` (`GET /me`, `FR-012`); and added `backend/database/seed_admin.php` for out-of-app Admin provisioning (`FR-007`).
- **Local Guide Categories & Places CRUDS API** (`8f2b16a`): Built `CategoryController` (`GET /categories` with dynamically calculated `place_count`, `FR-024`), `PlaceController` (`GET /places` with case-insensitive `q`, `category_id`, and `price_level` AND filtering, `GET /places/{id}`, and Admin-only `POST`/`PATCH`/`DELETE /places`, `FR-025`–`FR-030`), and the initial `seed_places.sql` script.
- **Server-Side Gemini AI API, Full 17-Route Wiring & Automated Tests** (`d7b87ae`): Implemented `GeminiClient` (HTTPS Gemini API calls with fixed SRS `FR-014` system prompt, 30-second timeout, `502`/`504` error handling, and zero PII/key leakage) and `AiController` (`POST /ai/ask`, `GET/PATCH/DELETE /ai/history` enforcing per-student `user_id` ownership, `FR-010`, `FR-013`–`FR-020`); wired all 17 SRS Section 6.4 routes in `App.php`; and verified all endpoints with automated `smoke_test.php` and `features_test.php` test suites.

### 📅 Week 8 (28 Dec – 30 Dec 2026)
- **Android DataStore, Retrofit & Silent Token Refresh** (`033c517`, `c3b0f03`, `3742ecb`): Added Jetpack DataStore Preferences, SRS `@SerializedName` DTOs, `SessionStore`, Retrofit `ApiService` (all 17 endpoints), `AuthInterceptor`, and single-retry `TokenAuthenticator`.
- **End-to-End Auth, Role Navigation & Profile** (`b6939a8`, `da7ce7d`, `7451e74`): Added `AuthRepository`, connected `AuthViewModel` to the REST API, added `SessionViewModel`, `ProfileViewModel`, `ProfileScreen`, startup session restore, and separate `STUDENT` vs `ADMIN` navigation graphs (`UC-01`–`UC-03`).
- **AI Language & Culture Assistant** (`82b9c29`, `1839a33`): Added AI question validation, `AiRepository`, `AssistantViewModel`, and `AssistantScreen` with `TRANSLATION`/`CULTURE` selector and AI disclaimer notice (`UC-04`).
- **AI History CRUDS & Local UTF-8 Export** (`aa1e6b9`, `47d98b8`, `02c3ff0`): Added personal-note validation, atomic `HistoryFileStorage` in app-private `exports/`, `HistoryViewModel`, `HistoryDetailViewModel`, `ExportedFilesViewModel`, and History, History Detail, and Exported Files screens (`UC-05`, `UC-08`).
- **Local Guide Browse/Search & Admin Place Management** (`ca1da0e`, `fa90683`, `8ad61af`): Added `FR-028` place validators, `GuideRepository`, `GuideViewModel`, `PlaceDetailViewModel`, `PlaceFormViewModel`, and Guide, Place Detail, and Admin Place Form screens with delete confirmations (`UC-06`, `UC-07`).
- **Yogyakarta Seed Data & Final Documentation** (`c249e0c`, `a4b1386`): Replaced sample places with 20 idempotent Yogyakarta-area places in `seed_places.sql`, updated `config.example.php`, and finalized `README.md` with the SRS v0.2 setup guide, REST API table, and completed feature checklist.

## Screenshots

Register
![register.jpg](screenshots/register.jpg)

Login
![login.jpg](screenshots/login.jpg)
