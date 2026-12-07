package com.filepocket.app

import android.content.SharedPreferences

internal fun browserPreferences(preferences: SharedPreferences) = BrowserPreferences(
    read = { key -> runCatching { preferences.getString(key, null) }.getOrNull() },
    write = { values ->
        preferences.edit().apply { values.forEach { (key, value) -> putString(key, value) } }.apply()
    },
)
