package com.example.tikiscanner.ui.navigation

enum class TikiRoute(val route: String, val label: String) {
    HOME("home", "Home"),
    SCANNER("scanner", "Scanner"),
    HEATMAP("heatmap", "Heatmap"),
    HISTORY("history", "History"),
    WIFI_ANALYSIS("wifi_analysis", "Wi-Fi"),
    MOBILE_NETWORK("mobile_network", "Cellular"),
    SPEED_TEST("speed_test", "Speed Test"),
    SETTINGS("settings", "Settings");

    companion object {
        val bottomDestinations = listOf(HOME, SCANNER, HEATMAP, HISTORY)
    }
}
