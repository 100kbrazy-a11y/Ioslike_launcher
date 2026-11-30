package com.example.search

import android.content.Intent

/**
 * A static, searchable map of Android settings screens enriched with everyday words, so "internet", "wifi" and "network"
 * all find Wi-Fi settings. Actions are plain strings so the table compiles on every API level; a screen that does not
 * exist on a device falls back to the main Settings app when it is opened.
 */
object SettingsDictionary {
    class Entry(val id: String, val title: String, val action: String, val synonyms: List<String>)

    private fun e(id: String, title: String, action: String, vararg syn: String) =
        Entry(id, title, action, syn.toList())

    val entries: List<Entry> = listOf(
        e("wifi", "Wi-Fi", "android.settings.WIFI_SETTINGS", "wifi", "wi fi", "internet", "network", "wireless", "router", "hotspot connect", "connection"),
        e("bluetooth", "Bluetooth", "android.settings.BLUETOOTH_SETTINGS", "pair", "headphones", "earbuds", "wireless devices", "speaker"),
        e("airplane", "Airplane Mode", "android.settings.AIRPLANE_MODE_SETTINGS", "flight mode", "aeroplane", "offline"),
        e("mobile_data", "Mobile Network & Data", "android.settings.DATA_ROAMING_SETTINGS", "cellular", "mobile data", "roaming", "sim", "4g", "5g", "lte", "carrier"),
        e("data_usage", "Data Usage", "android.settings.DATA_USAGE_SETTINGS", "data saver", "usage", "gigabytes used", "cellular data"),
        e("hotspot", "Hotspot & Tethering", "android.settings.TETHER_SETTINGS", "tethering", "share internet", "portable hotspot"),
        e("vpn", "VPN", "android.settings.VPN_SETTINGS", "virtual private network", "proxy", "private network"),
        e("nfc", "NFC", "android.settings.NFC_SETTINGS", "tap to pay", "contactless", "near field"),
        e("cast", "Cast / Screen Mirroring", "android.settings.CAST_SETTINGS", "mirror", "chromecast", "screen share", "miracast"),
        e("display", "Display", "android.settings.DISPLAY_SETTINGS", "brightness", "screen", "dark mode", "dark theme", "night light", "font size", "screen timeout", "sleep", "refresh rate", "resolution"),
        e("sound", "Sound & Vibration", "android.settings.SOUND_SETTINGS", "volume", "ringtone", "ringer", "vibrate", "silent", "mute", "audio", "notification sound", "alarm volume"),
        e("dnd", "Do Not Disturb", "android.settings.ZEN_MODE_PRIORITY_SETTINGS", "dnd", "focus", "quiet", "silence notifications", "priority mode"),
        e("notifications", "Notifications", "android.settings.NOTIFICATION_SETTINGS", "alerts", "app notifications", "badges", "lock screen notifications"),
        e("battery", "Battery", "android.intent.action.POWER_USAGE_SUMMARY", "power", "battery usage", "charging", "battery health", "drain", "battery percentage"),
        e("battery_saver", "Battery Saver", "android.settings.BATTERY_SAVER_SETTINGS", "power saving", "low power", "save battery", "extend battery"),
        e("storage", "Storage", "android.settings.INTERNAL_STORAGE_SETTINGS", "space", "free up space", "memory", "disk", "storage full", "clean"),
        e("apps", "Apps", "android.settings.APPLICATION_SETTINGS", "applications", "installed apps", "manage apps", "uninstall", "app info", "force stop", "clear cache"),
        e("default_apps", "Default Apps", "android.settings.MANAGE_DEFAULT_APPS_SETTINGS", "default browser", "default launcher", "default home", "set default"),
        e("location", "Location", "android.settings.LOCATION_SOURCE_SETTINGS", "gps", "where am i", "location services", "maps access"),
        e("security", "Security & Privacy", "android.settings.SECURITY_SETTINGS", "screen lock", "passcode", "pin", "password", "fingerprint", "face unlock", "biometrics", "lock", "find my device"),
        e("privacy", "Privacy", "android.settings.PRIVACY_SETTINGS", "permissions", "camera access", "microphone access", "tracking", "ads"),
        e("accounts", "Accounts", "android.settings.SYNC_SETTINGS", "sync", "google account", "sign in", "backup", "email accounts", "profiles"),
        e("accessibility", "Accessibility", "android.settings.ACCESSIBILITY_SETTINGS", "talkback", "magnification", "high contrast", "voice access", "color correction", "captions", "hearing", "vision"),
        e("language", "Languages", "android.settings.LOCALE_SETTINGS", "language", "region", "locale", "translate system"),
        e("keyboard", "Keyboard", "android.settings.INPUT_METHOD_SETTINGS", "input", "typing", "gboard", "autocorrect", "voice typing", "spell check"),
        e("date_time", "Date & Time", "android.settings.DATE_SETTINGS", "clock", "time zone", "timezone", "24 hour", "set time"),
        e("wallpaper", "Wallpaper", Intent.ACTION_SET_WALLPAPER, "background", "lock screen wallpaper", "theme", "change wallpaper"),
        e("about", "About Phone", "android.settings.DEVICE_INFO_SETTINGS", "device info", "phone info", "android version", "model", "imei", "serial", "software update", "build number", "system update"),
        e("update", "System Update", "android.settings.SYSTEM_UPDATE_SETTINGS", "software update", "upgrade", "security patch", "ota"),
        e("developer", "Developer Options", "android.settings.APPLICATION_DEVELOPMENT_SETTINGS", "usb debugging", "adb", "debug", "animation scale", "dev options"),
        e("print", "Printing", "android.settings.ACTION_PRINT_SETTINGS", "printer", "print service"),
        e("nearby", "Nearby Share", "android.settings.NEARBY_SHARING_SETTINGS", "quick share", "share files nearby"),
        e("digital_wellbeing", "Digital Wellbeing", "android.settings.ACTION_DIGITAL_WELLBEING", "screen time", "app timer", "bedtime", "focus mode", "parental"),
        e("autofill", "Autofill", "android.settings.REQUEST_SET_AUTOFILL_SERVICE", "passwords", "saved passwords", "password manager"),
        e("assistant", "Digital Assistant", "android.settings.VOICE_INPUT_SETTINGS", "google assistant", "voice assistant", "ok google", "hey google"),
        e("home", "Home App (Launcher)", "android.settings.HOME_SETTINGS", "launcher", "default home app", "home screen app"),
        e("memory_card", "SD Card", "android.settings.MEMORY_CARD_SETTINGS", "sd card", "external storage"),
        e("all_settings", "Settings", "android.settings.SETTINGS", "system settings", "preferences", "options", "configuration")
    )

    fun intentFor(entry: Entry): Intent =
        Intent(entry.action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
