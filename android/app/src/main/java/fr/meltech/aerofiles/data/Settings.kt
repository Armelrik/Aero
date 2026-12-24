package fr.meltech.aerofiles.data

import android.content.Context

/** Préférences persistantes (couleur des fenêtres, affichage). */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("aero_settings", Context.MODE_PRIVATE)

    var glassColor: Int
        get() = prefs.getInt("glassColor", 0)
        set(value) = prefs.edit().putInt("glassColor", value).apply()

    var transparency: Boolean
        get() = prefs.getBoolean("transparency", true)
        set(value) = prefs.edit().putBoolean("transparency", value).apply()

    var showHidden: Boolean
        get() = prefs.getBoolean("showHidden", false)
        set(value) = prefs.edit().putBoolean("showHidden", value).apply()

    var showExtensions: Boolean
        get() = prefs.getBoolean("showExtensions", true)
        set(value) = prefs.edit().putBoolean("showExtensions", value).apply()

    var showDetailsPane: Boolean
        get() = prefs.getBoolean("showDetailsPane", true)
        set(value) = prefs.edit().putBoolean("showDetailsPane", value).apply()

    var viewMode: String
        get() = prefs.getString("viewMode", "DETAILS") ?: "DETAILS"
        set(value) = prefs.edit().putString("viewMode", value).apply()

    var accessExplained: Boolean
        get() = prefs.getBoolean("accessExplained", false)
        set(value) = prefs.edit().putBoolean("accessExplained", value).apply()
}
