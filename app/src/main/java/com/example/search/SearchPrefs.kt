package com.example.search

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** User switches for the search engine (Settings > Search). Readable from any thread. */
class SearchPrefs(context: Context) {
    private val sp: SharedPreferences = context.applicationContext.getSharedPreferences("search_prefs", Context.MODE_PRIVATE)

    private val _version = MutableStateFlow(0)
    /** changes whenever any switch changes, so the UI can recompose */
    val version: StateFlow<Int> = _version

    var webSuggestions: Boolean
        get() = sp.getBoolean("web_suggestions", false)
        set(v) = put("web_suggestions", v)

    var semantic: Boolean
        get() = sp.getBoolean("semantic", true)
        set(v) = put("semantic", v)

    var contacts: Boolean
        get() = sp.getBoolean("contacts", true)
        set(v) = put("contacts", v)

    var files: Boolean
        get() = sp.getBoolean("files", true)
        set(v) = put("files", v)

    var photos: Boolean
        get() = sp.getBoolean("photos", true)
        set(v) = put("photos", v)

    var calendar: Boolean
        get() = sp.getBoolean("calendar", true)
        set(v) = put("calendar", v)

    var ocr: Boolean
        get() = sp.getBoolean("ocr", true)
        set(v) = put("ocr", v)

    /** the permission dialog has been shown once; the Spotlight banner stops nagging after that */
    var accessAsked: Boolean
        get() = sp.getBoolean("access_asked", false)
        set(v) = put("access_asked", v)

    private fun put(key: String, v: Boolean) {
        sp.edit().putBoolean(key, v).apply()
        _version.value = _version.value + 1
    }
}
