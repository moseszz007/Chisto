package io.github.samolego.canta.data.app

/** What applying the selection does to the selected apps. */
enum class AppAction {
    /** Switch installed apps off; they can be enabled again. */
    DISABLE,

    /** Remove installed apps for the user; they can be reinstalled. */
    UNINSTALL,

    /** Switch disabled apps back on. */
    ENABLE,

    /** Put uninstalled apps back for the user. */
    REINSTALL,
}
