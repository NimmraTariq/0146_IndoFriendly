# IndoFriendly

IndoFriendly is an Android application designed to help international
students studying in Indonesia understand everyday Indonesian language,
local etiquette, cultural traditions, and places offering familiar food
and cultural products.

This project is being developed for the Mobile Application Development
course at Universitas Muhammadiyah Yogyakarta (UMY).

The implementation follows IndoFriendly Software Requirement
Specification (SRS) v0.2.

## Project Scope

The application has two roles:

- STUDENT: An international student who uses the AI assistant,
  manages personal AI history, exports history, and browses the Local Guide.
- ADMIN: An administrator who manages places displayed in the Local Guide.

## Planned Features

### 1. Authentication and Session Management
- [x] Login screen UI
- [x] Student registration screen UI
- [x] Client-side form validation
- [ ] Student registration through the REST API
- [ ] Login through the REST API
- [ ] JWT access and refresh token management
- [ ] Logout and session expiration handling
- [ ] Secure token storage using DataStore

### 2. Role-Based Access Control
- [ ] STUDENT and ADMIN role handling
- [ ] Role-based screen access
- [ ] Backend authorization for protected endpoints

### 3. AI Language and Culture Assistant
- [ ] Ask language and cultural questions
- [ ] Receive AI explanations through the backend
- [ ] Save and search personal AI history
- [ ] Read, update notes, and delete history entries
- [ ] Export and read history text files

### 4. Local Guide
- [ ] Browse and search places
- [ ] Filter places by category
- [ ] View place details
- [ ] Admin create, update, and delete places

## Technology Stack

### Android Application
- Kotlin
- Jetpack Compose
- Material 3
- MVVM architecture
- Navigation Compose
- ViewModel and StateFlow
- Retrofit and OkHttp
- DataStore (planned)

### Backend and Database
- PHP REST API
- Apache through XAMPP
- MySQL
- PHP PDO and prepared statements

### AI Integration
- Gemini API called by the PHP backend only

## Architecture

The Android application follows a layered structure:

- UI: Jetpack Compose screens
- ViewModel: UI state and screen logic
- Repository: Data access and API coordination (to be implemented)
- REST API: Authentication, authorization, validation, business logic,
  database operations, and AI integration
- MySQL: Persistent server-side application data

The application will not use Room or a local database.

## Development Progress

### Week 1 — Initial Android Setup
- Created the Android Studio project and GitHub repository.
- Configured Jetpack Compose and Material 3.
- Added Navigation Compose.
- Created initial login and registration screens.
- Added authentication data models.
- Created an AuthViewModel using StateFlow.
- Added initial client-side form validation.
- Added Retrofit and OkHttp dependencies.

### Current Week — SRS Alignment and Registration Improvements
- Update the README to match SRS v0.2.
- Remove the unsupported local-student registration role.
- Add home-country input for student registration.
- Improve name, email, country, and password validation.
- Align authentication models with the SRS data fields.
- Set the minimum Android version to API 26.
- Test the updated registration and login screens.

## Current Limitations

- Authentication forms are UI-only.
- Registration and login are not connected to the PHP REST API.
- JWT access and refresh tokens are not implemented.
- DataStore token persistence is not implemented.
- The AI assistant, AI history, and Local Guide are not implemented yet.
- Backend endpoints and MySQL integration are planned for later milestones.

## Setup

1. Clone or download this repository.
2. Open the project in Android Studio.
3. Allow Gradle sync to finish.
4. Start an Android emulator running API 26 or newer, or connect a
   compatible Android device.
5. Run the `app` configuration.

The current Android screens do not require a running PHP server because
authentication has not been connected yet.

## Security Notes

- Real passwords must never be stored in plain text.
- The backend must hash passwords using PHP password_hash().
- JWT secrets and Gemini API keys must remain in server-side configuration.
- The Android application must communicate with Gemini through the backend,
  not directly using a secret API key.

## Repository

https://github.com/NimmraTariq/0146_IndoFriendly

## Project Documentation

The Software Requirement Specification is IndoFriendly SRS v0.2.
The implementation and this README should remain consistent with it.

## Screenshots
Register
![register.jpg](screenshots/register.jpg)

Login
![login.jpg](screenshots/login.jpg)