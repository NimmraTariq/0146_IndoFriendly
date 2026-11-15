package com.example.indofriendly.data.remote

/**
 * Single place to configure the XAMPP backend URL (SRS 4.4, 6.7).
 * - Android Emulator: use 10.0.2.2 to reach your PC's localhost.
 * - Physical Android device on same Wi-Fi/LAN: replace 10.0.2.2 with your PC's LAN IP (e.g. 192.168.1.10).
 * Always keep the trailing slash '/' for Retrofit.
 */
object ApiConfig {
    const val BASE_URL = "http://10.0.2.2/indofriendly/backend/public/api/v1/"
}
