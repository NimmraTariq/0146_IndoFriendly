package com.example.indofriendly.ui.navigation

/**
 * Navigation Compose routes for Auth graph and Role-based Main graphs (SRS 4.1, 4.3, FR-011).
 */
sealed class Screen(val route: String) {
    // Root navigation graphs (SRS 4.3, 6.8)
    data object AuthGraph : Screen("auth_graph")
    data object StudentGraph : Screen("student_graph")
    data object AdminGraph : Screen("admin_graph")

    // Authentication screens
    data object Login : Screen("login")
    data object Register : Screen("register")

    // STUDENT bottom navigation tabs (FR-011)
    data object Assistant : Screen("assistant")
    data object History : Screen("history")
    data object Guide : Screen("guide")
    data object StudentProfile : Screen("student_profile")

    // STUDENT detail & export screens (UC-05, UC-06, UC-08)
    data object HistoryDetail : Screen("history_detail/{id}") {
        fun createRoute(id: Int) = "history_detail/$id"
    }
    data object ExportedFiles : Screen("exported_files")
    data object StudentPlaceDetail : Screen("student_place_detail/{id}") {
        fun createRoute(id: Int) = "student_place_detail/$id"
    }

    // ADMIN bottom navigation tabs & place management routes (FR-011, UC-07)
    data object AdminPlaces : Screen("admin_places")
    data object AdminProfile : Screen("admin_profile")
    data object AdminPlaceDetail : Screen("admin_place_detail/{id}") {
        fun createRoute(id: Int) = "admin_place_detail/$id"
    }
    data object AdminPlaceAdd : Screen("admin_place_add")
    data object AdminPlaceEdit : Screen("admin_place_edit/{id}") {
        fun createRoute(id: Int) = "admin_place_edit/$id"
    }
}
