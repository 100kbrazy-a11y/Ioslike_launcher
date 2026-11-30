package com.example.search

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment

/** Which parts of the on-device index the user has allowed. */
object SearchPermissions {
    private fun granted(c: Context, p: String) =
        c.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    fun contacts(c: Context) = granted(c, Manifest.permission.READ_CONTACTS)
    fun calendar(c: Context) = granted(c, Manifest.permission.READ_CALENDAR)

    fun allFilesAccess(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)

    /** true when MediaStore can show us at least media files (documents of other apps also need all-files access on Android 11+) */
    fun files(c: Context): Boolean = allFilesAccess() || if (Build.VERSION.SDK_INT >= 33) {
        granted(c, Manifest.permission.READ_MEDIA_IMAGES) ||
            granted(c, Manifest.permission.READ_MEDIA_VIDEO) ||
            granted(c, Manifest.permission.READ_MEDIA_AUDIO)
    } else {
        granted(c, Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    /** runtime permissions that are still missing for the enabled sources */
    fun missing(c: Context, prefs: SearchPrefs): Array<String> {
        val out = ArrayList<String>()
        if (prefs.contacts && !contacts(c)) out.add(Manifest.permission.READ_CONTACTS)
        if (prefs.calendar && !calendar(c)) out.add(Manifest.permission.READ_CALENDAR)
        if ((prefs.files || prefs.photos) && !files(c)) {
            if (Build.VERSION.SDK_INT >= 33) {
                out.add(Manifest.permission.READ_MEDIA_IMAGES)
                out.add(Manifest.permission.READ_MEDIA_VIDEO)
                out.add(Manifest.permission.READ_MEDIA_AUDIO)
            } else {
                out.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
        return out.toTypedArray()
    }
}
