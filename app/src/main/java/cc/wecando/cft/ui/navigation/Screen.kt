
package cc.wecando.cft.ui.navigation

/**
 * Sealed class to define the navigation routes in the application.
 * Using a sealed class ensures type safety and centralizes route definitions.
 *
 * @param route The string representation of the route.
 */
sealed class Screen(val route: String) {
    // Main screen for performing speed tests
    data object Test : Screen("test")

    // Screen to display the history of past test runs
    data object History : Screen("history")

    // Screen for application settings
    data object Settings : Screen("settings")

    // Screen for viewing the details of a specific historical test run
    // Note: It includes an argument for the runId.
    data object HistoryDetail : Screen("history_detail/{runId}") {
        fun createRoute(runId: Long) = "history_detail/$runId"
    }

    // Screen for editing the CIDR list in settings
    data object CidrListEditor : Screen("cidr_list_editor")
}
