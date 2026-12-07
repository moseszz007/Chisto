package io.github.samolego.canta.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Main : Screen("main")
    data object Logs : Screen("logs")
    data object Settings : Screen("settings")
    data object Presets : Screen("presets")
    data object Install : Screen("install")
    data object Tools : Screen("tools")
    data object Shell : Screen("shell")
}
