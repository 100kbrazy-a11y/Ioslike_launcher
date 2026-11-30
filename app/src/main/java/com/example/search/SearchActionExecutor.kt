package com.example.search

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

/** Performs what a result does when tapped. Apps are launched by the caller (it owns the launch animation). */
class SearchActionExecutor(private val context: Context, private val appIndex: AppIndex) {

    fun execute(action: SearchAction, launchApp: (String) -> Unit) {
        try {
            when (action) {
                is SearchAction.LaunchApp -> launchApp(action.appKey)
                is SearchAction.LaunchShortcut -> {
                    if (!appIndex.launchShortcut(action.packageName, action.shortcutId)) toast("Couldn’t open that shortcut")
                }
                is SearchAction.StartIntent -> startSafely(action.intent, fallbackToSettings = true)
                is SearchAction.OpenUri -> {
                    val i = Intent(Intent.ACTION_VIEW).apply {
                        if (action.mime.isNullOrBlank()) data = Uri.parse(action.uri) else setDataAndType(Uri.parse(action.uri), action.mime)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startSafely(i)
                }
                is SearchAction.Copy -> {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Spotlight", action.text))
                    toast("Copied")
                }
                is SearchAction.WebUrl -> startSafely(Intent(Intent.ACTION_VIEW, Uri.parse(action.url)))
                is SearchAction.Dial -> startSafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(action.number))))
            }
        } catch (_: Throwable) {
            toast("Couldn’t open that")
        }
    }

    private fun startSafely(intent: Intent, fallbackToSettings: Boolean = false) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            if (fallbackToSettings) {
                try {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) {
                    toast("Couldn’t open that")
                }
            } else {
                toast("No app can open that")
            }
        }
    }

    private fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}
