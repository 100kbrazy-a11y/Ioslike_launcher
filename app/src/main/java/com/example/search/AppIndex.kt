package com.example.search

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Process
import android.os.UserHandle
import com.example.model.InstalledApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference

/** What the search engine knows about an app without touching a database. */
class IndexedApp(
    val appKey: String,
    val packageName: String,
    val label: String,
    val category: String,
    /** extra words that describe what the app does ("photos camera gallery"), used for aliases and semantic text */
    val keywords: String
) {
    /** other names to match against: the useful tail of the package name ("com.google.android.apps.photos" -> "photos") */
    val packageAlias: String = packageName.substringAfterLast('.').replace('_', ' ')
}

class IndexedShortcut(
    val packageName: String,
    val id: String,
    val label: String,
    val appLabel: String,
    val user: UserHandle
)

/**
 * In-memory cache of every installed app and its deep App Shortcuts, so Tier 1 lookups never wait on anything.
 * Apps come from the launcher's own list ([update]); a package BroadcastReceiver keeps the shortcut cache fresh.
 */
class AppIndex(private val context: Context, private val scope: CoroutineScope) {
    private val appsRef = AtomicReference<List<IndexedApp>>(emptyList())
    private val shortcutsRef = AtomicReference<List<IndexedShortcut>>(emptyList())
    private var shortcutJob: Job? = null
    @Volatile private var lastApps: List<InstalledApp> = emptyList()

    val apps: List<IndexedApp> get() = appsRef.get()
    val shortcuts: List<IndexedShortcut> get() = shortcutsRef.get()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            refreshShortcuts()
        }
    }

    init {
        runCatching {
            val f = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            }
            context.applicationContext.registerReceiver(receiver, f)
        }
    }

    fun update(installed: List<InstalledApp>) {
        lastApps = installed
        appsRef.set(
            installed
                .filter { !it.isInternalLauncherApp || it.label.isNotBlank() }
                .map { a ->
                    IndexedApp(
                        appKey = a.appKey,
                        packageName = a.packageName,
                        label = a.label,
                        category = a.category.displayName,
                        keywords = SemanticLexicon.describeApp(a.label, a.packageName, a.category.displayName)
                    )
                }
        )
        refreshShortcuts()
    }

    /** Re-reads App Shortcuts (manifest + dynamic + pinned). Needs the launcher to be the default Home app; otherwise stays empty. */
    fun refreshShortcuts() {
        shortcutJob?.cancel()
        shortcutJob = scope.launch(Dispatchers.IO) {
            delay(600) // package events arrive in bursts
            val la = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return@launch
            if (!runCatching { la.hasShortcutHostPermission() }.getOrDefault(false)) {
                shortcutsRef.set(emptyList())
                return@launch
            }
            val out = ArrayList<IndexedShortcut>()
            val user = Process.myUserHandle()
            val flags = LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            for (app in lastApps.distinctBy { it.packageName }) {
                try {
                    val q = LauncherApps.ShortcutQuery().setPackage(app.packageName).setQueryFlags(flags)
                    val list: List<ShortcutInfo> = la.getShortcuts(q, user) ?: continue
                    for (s in list) {
                        val label = (s.longLabel ?: s.shortLabel)?.toString().orEmpty()
                        if (label.isBlank() || !s.isEnabled) continue
                        out.add(IndexedShortcut(s.`package`, s.id, label, app.label, user))
                    }
                } catch (_: Exception) {
                    // one app failing must not break the rest
                }
            }
            shortcutsRef.set(out)
        }
    }

    fun launchShortcut(packageName: String, shortcutId: String): Boolean {
        val s = shortcuts.firstOrNull { it.packageName == packageName && it.id == shortcutId } ?: return false
        return try {
            val la = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            la.startShortcut(s.packageName, s.id, null, null, s.user)
            true
        } catch (_: Exception) {
            false
        }
    }
}
