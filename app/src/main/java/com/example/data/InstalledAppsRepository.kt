package com.example.data

import android.app.SearchManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import com.example.model.AppCategory
import com.example.model.DeviceFileItem
import com.example.model.IconPackMode
import com.example.model.InstalledApp
import com.example.model.InstalledIconPack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Set by the Home screen right before an app is launched: the tapped icon's on-screen rect, so the app grows out of it. */
object LaunchOrigin {
    @Volatile var rect: android.graphics.Rect? = null
    @Volatile var view: android.view.View? = null
}

class InstalledAppsRepository(private val context: Context) {

    private val iconDiskCacheDir: File
        get() = File(context.cacheDir, "icon_cache_v5")

    private val metadataSnapshotFile: File
        get() = File(context.cacheDir, "apps_snapshot_v2.json")

    companion object {
        @Volatile
        private var memoryCachedApps: List<InstalledApp>? = null

        @Volatile
        private var memoryCachedPackMode: IconPackMode? = null

        @Volatile
        private var memoryCachedCustomPackPkg: String? = null

        @Volatile
        private var memoryCachedFiles: List<DeviceFileItem>? = null
        fun createLauncherSettingsApp(
            iconPackMode: IconPackMode = IconPackMode.IOS_SQUIRCLE,
            customIconPackPackage: String? = null
        ): InstalledApp {
            val pair = SquircleIconProcessor.processIconPair(
                drawable = null,
                packageName = com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_PACKAGE,
                label = com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_LABEL,
                iconPackMode = iconPackMode,
                customIconPackPackage = customIconPackPackage
            )
            return InstalledApp(
                packageName = com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_PACKAGE,
                activityName = com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_ACTIVITY,
                label = com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_LABEL,
                category = AppCategory.SYSTEM,
                icon = null,
                fittedIcon = pair?.fittedIcon,
                foregroundGlyph = pair?.foregroundGlyph,
                badgeCount = 0
            )
        }
    }

    fun getInstantMemoryApps(
        expectedPackMode: IconPackMode? = null,
        expectedCustomPackPkg: String? = null
    ): List<InstalledApp>? {
        val cached = memoryCachedApps ?: return null
        if (expectedPackMode != null && memoryCachedPackMode != expectedPackMode) return null
        if (memoryCachedCustomPackPkg != expectedCustomPackPkg) return null
        return cached
    }

    fun getInstantMemoryFiles(): List<DeviceFileItem>? = memoryCachedFiles

    fun clearCaches() {
        memoryCachedApps = null
        memoryCachedFiles = null
    }

    suspend fun loadInstalledIconPacks(): List<InstalledIconPack> = withContext(Dispatchers.IO) {
        ThirdPartyIconPackManager.getInstalledIconPacks(context)
    }

    /**
     * Loads from disk metadata + disk PNG icon cache in milliseconds before PackageManager finishes.
     */
    suspend fun loadFastSnapshotApps(
        iconPackMode: IconPackMode = IconPackMode.IOS_SQUIRCLE,
        customIconPackPackage: String? = null
    ): List<InstalledApp>? = withContext(Dispatchers.IO) {
        memoryCachedApps?.takeIf {
            memoryCachedPackMode == iconPackMode && memoryCachedCustomPackPkg == customIconPackPackage
        }?.let { return@withContext it }
        if (!metadataSnapshotFile.exists()) return@withContext null

        val pm = context.packageManager
        runCatching {
            val raw = metadataSnapshotFile.readText()
            val arr = JSONArray(raw)
            val entries = (0 until arr.length()).map { arr.getJSONObject(it) }
            val semaphore = Semaphore(4)
            val result = coroutineScope {
                entries.map { obj ->
                    async {
                        val pkg = obj.optString("pkg")
                        val act = obj.optString("act")
                        val lbl = obj.optString("lbl")
                        val catName = obj.optString("cat", AppCategory.OTHER.name)
                        val badge = obj.optInt("badge", 0)
                        if (pkg.isBlank() || act.isBlank()) return@async null

                        semaphore.withPermit {
                            val cat = runCatching { AppCategory.valueOf(catName) }.getOrDefault(AppCategory.OTHER)
                            var pair = SquircleIconProcessor.processIconPair(
                                drawable = null,
                                packageName = pkg,
                                label = lbl,
                                iconPackMode = iconPackMode,
                                customIconPackPackage = customIconPackPackage,
                                diskCacheDir = iconDiskCacheDir
                            )
                            var resolvedDrawable: android.graphics.drawable.Drawable? = null
                            if (pair == null) {
                                resolvedDrawable = if (!customIconPackPackage.isNullOrBlank()) {
                                    ThirdPartyIconPackManager.loadThemedDrawable(context, customIconPackPackage, pkg, act)
                                } else null
                                if (resolvedDrawable == null) {
                                    resolvedDrawable = runCatching {
                                        pm.getActivityIcon(ComponentName(pkg, act))
                                    }.getOrNull()
                                }
                                if (resolvedDrawable != null) {
                                    pair = SquircleIconProcessor.processIconPair(
                                        drawable = resolvedDrawable,
                                        packageName = pkg,
                                        label = lbl,
                                        iconPackMode = iconPackMode,
                                        customIconPackPackage = customIconPackPackage,
                                        diskCacheDir = iconDiskCacheDir
                                    )
                                }
                            }
                            InstalledApp(
                                packageName = pkg,
                                activityName = act,
                                label = lbl,
                                category = cat,
                                icon = resolvedDrawable,
                                fittedIcon = pair?.fittedIcon,
                                foregroundGlyph = pair?.foregroundGlyph,
                                badgeCount = badge
                            )
                        }
                    }
                }.awaitAll().filterNotNull().toMutableList()
            }
            if (result.isNotEmpty()) {
                result.removeAll { it.packageName == com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_PACKAGE }
                memoryCachedApps = result
                memoryCachedPackMode = iconPackMode
                memoryCachedCustomPackPkg = customIconPackPackage
                result
            } else null
        }.getOrNull()
    }

    suspend fun loadInstalledApps(
        iconPackMode: IconPackMode = IconPackMode.IOS_SQUIRCLE,
        customIconPackPackage: String? = null,
        forceRefresh: Boolean = false
    ): List<InstalledApp> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            val existing = memoryCachedApps
            if (existing != null &&
                existing.isNotEmpty() &&
                memoryCachedPackMode == iconPackMode &&
                memoryCachedCustomPackPkg == customIconPackPackage
            ) {
                return@withContext existing
            }
        }

        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val ownPackage = context.packageName
        val filteredInfos = resolveInfos
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != ownPackage }
            .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
            .toList()

        val semaphore = Semaphore(4)
        val loaded = coroutineScope {
            filteredInfos.map { resolveInfo ->
                async {
                    semaphore.withPermit {
                        val activityInfo = resolveInfo.activityInfo
                        val appInfo = activityInfo.applicationInfo
                        val pkg = activityInfo.packageName
                        val label = resolveInfo.loadLabel(pm)?.toString()?.trim().orEmpty()
                            .ifEmpty { pkg }

                        // Check in-memory & disk PNG caches BEFORE calling Binder-heavy resolveInfo.loadIcon(pm)
                        var iconPair = SquircleIconProcessor.getCachedPair(pkg, iconPackMode, customIconPackPackage)
                            ?: SquircleIconProcessor.processIconPair(
                                drawable = null,
                                packageName = pkg,
                                label = label,
                                iconPackMode = iconPackMode,
                                customIconPackPackage = customIconPackPackage,
                                diskCacheDir = iconDiskCacheDir
                            )

                        var systemDrawable: android.graphics.drawable.Drawable? = null
                        if (iconPair == null) {
                            systemDrawable = runCatching { resolveInfo.loadIcon(pm) }.getOrNull()
                            val themedDrawable = if (!customIconPackPackage.isNullOrBlank()) {
                                ThirdPartyIconPackManager.loadThemedDrawable(
                                    context = context,
                                    iconPackPkg = customIconPackPackage,
                                    packageName = pkg,
                                    activityName = activityInfo.name
                                )
                            } else null
                            val effectiveDrawable = themedDrawable ?: systemDrawable

                            iconPair = SquircleIconProcessor.processIconPair(
                                drawable = effectiveDrawable,
                                packageName = pkg,
                                label = label,
                                iconPackMode = iconPackMode,
                                customIconPackPackage = customIconPackPackage,
                                diskCacheDir = iconDiskCacheDir
                            )
                        }

                        val category = classifyApp(appInfo, pkg, label)
                        val badgeCount = defaultBadgeForApp(pkg, label)

                        InstalledApp(
                            packageName = pkg,
                            activityName = activityInfo.name,
                            label = label,
                            category = category,
                            icon = systemDrawable,
                            fittedIcon = iconPair?.fittedIcon,
                            foregroundGlyph = iconPair?.foregroundGlyph,
                            badgeCount = badgeCount
                        )
                    }
                }
            }.awaitAll()
        }
            .sortedBy { it.label.lowercase() }
            .toMutableList()

        loaded.removeAll { it.packageName == com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_PACKAGE }

        memoryCachedApps = loaded
        memoryCachedPackMode = iconPackMode
        memoryCachedCustomPackPkg = customIconPackPackage
        saveSnapshotMetadata(loaded)
        loaded
    }

    private fun saveSnapshotMetadata(apps: List<InstalledApp>) {
        runCatching {
            val arr = JSONArray()
            apps.forEach { app ->
                arr.put(
                    JSONObject().apply {
                        put("pkg", app.packageName)
                        put("act", app.activityName)
                        put("lbl", app.label)
                        put("cat", app.category.name)
                        put("badge", app.badgeCount)
                    }
                )
            }
            val json = arr.toString()
            if (metadataSnapshotFile.exists() && runCatching { metadataSnapshotFile.readText() == json }.getOrDefault(false)) {
                return@runCatching
            }
            metadataSnapshotFile.writeText(json)
        }
    }

    suspend fun reprocessIcons(
        apps: List<InstalledApp>,
        iconPackMode: IconPackMode,
        customIconPackPackage: String? = null
    ): List<InstalledApp> = withContext(Dispatchers.Default) {
        val pm = context.packageManager
        val updated = apps.map { app ->
            val systemDrawable = app.icon ?: runCatching {
                pm.getActivityIcon(ComponentName(app.packageName, app.activityName))
            }.getOrNull()
            val themedDrawable = if (!customIconPackPackage.isNullOrBlank()) {
                ThirdPartyIconPackManager.loadThemedDrawable(
                    context = context,
                    iconPackPkg = customIconPackPackage,
                    packageName = app.packageName,
                    activityName = app.activityName
                )
            } else null
            val effectiveDrawable = themedDrawable ?: systemDrawable

            val pair = SquircleIconProcessor.processIconPair(
                drawable = effectiveDrawable,
                packageName = app.packageName,
                label = app.label,
                iconPackMode = iconPackMode,
                customIconPackPackage = customIconPackPackage,
                diskCacheDir = iconDiskCacheDir
            )
            app.copy(
                icon = systemDrawable,
                fittedIcon = pair?.fittedIcon ?: app.fittedIcon,
                foregroundGlyph = pair?.foregroundGlyph ?: app.foregroundGlyph
            )
        }
        memoryCachedApps = updated
        memoryCachedPackMode = iconPackMode
        memoryCachedCustomPackPkg = customIconPackPackage
        updated
    }

    suspend fun loadSearchableFiles(): List<DeviceFileItem> = withContext(Dispatchers.IO) {
        memoryCachedFiles?.let { return@withContext it }

        val discovered = mutableListOf<DeviceFileItem>()

        val dirs = listOfNotNull(
            runCatching { Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS) }.getOrNull()
                ?.let { "Downloads" to it },
            runCatching { Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS) }.getOrNull()
                ?.let { "Documents" to it },
            "App Files" to context.filesDir
        )

        dirs.forEach { (folderName, dir) ->
            runCatching {
                dir.listFiles()?.take(15)?.forEach { file ->
                    if (file.isFile && !file.name.startsWith(".")) {
                        val kb = (file.length() / 1024L).coerceAtLeast(1L)
                        discovered.add(
                            DeviceFileItem(
                                id = "file_${file.absolutePath.hashCode()}",
                                name = file.name,
                                folderLabel = "On My Phone • $folderName",
                                sizeLabel = if (kb >= 1024) "${kb / 1024} MB" else "$kb KB",
                                pathOrUri = file.absolutePath,
                                mimeType = guessMimeType(file.name)
                            )
                        )
                    }
                }
            }
        }

        val standardEntries = listOf(
            DeviceFileItem(
                id = "sys_downloads",
                name = "Downloads & Archives",
                folderLabel = "Files • On My Phone",
                sizeLabel = "Folder",
                pathOrUri = "content://com.android.externalstorage.documents/root/primary",
                mimeType = "*/*"
            ),
            DeviceFileItem(
                id = "sys_documents",
                name = "Documents & PDFs",
                folderLabel = "Files • iCloud & Local",
                sizeLabel = "PDF / DOC",
                pathOrUri = "application/pdf",
                mimeType = "application/pdf"
            ),
            DeviceFileItem(
                id = "sys_images",
                name = "Screenshots & Camera Roll",
                folderLabel = "Files • Media",
                sizeLabel = "Images",
                pathOrUri = "image/*",
                mimeType = "image/*"
            ),
            DeviceFileItem(
                id = "sys_audio",
                name = "Voice Memos & Audio Tracks",
                folderLabel = "Files • Audio",
                sizeLabel = "Audio",
                pathOrUri = "audio/*",
                mimeType = "audio/*"
            )
        )

        val result = (discovered + standardEntries).distinctBy { it.name }
        memoryCachedFiles = result
        result
    }

    private fun guessMimeType(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") -> "image/*"
            lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".m4a") -> "audio/*"
            lower.endsWith(".mp4") || lower.endsWith(".mov") -> "video/*"
            lower.endsWith(".txt") || lower.endsWith(".md") -> "text/plain"
            else -> "*/*"
        }
    }

    private fun defaultBadgeForApp(packageName: String, label: String): Int {
        val key = "${packageName.lowercase()} ${label.lowercase()}"
        return when {
            key.contains("dialer") || key.contains("phone") || key.contains("telecom") -> 28
            key.contains("gmail") || key.contains("email") -> 3661
            else -> 0
        }
    }

    private fun classifyApp(
        appInfo: ApplicationInfo?,
        packageName: String,
        label: String
    ): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_SOCIAL,
                ApplicationInfo.CATEGORY_NEWS -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_MAPS -> return AppCategory.UTILITIES
            }
        }

        val key = "${packageName.lowercase()} ${label.lowercase()}"
        return when {
            key.contains("dialer") || key.contains("phone") || key.contains("messaging") ||
                key.contains("sms") || key.contains("mms") || key.contains("contacts") ||
                key.contains("chat") || key.contains("discord") || key.contains("tiktok") ||
                key.contains("snapchat") || key.contains("instagram") -> AppCategory.SOCIAL
            key.contains("camera") || key.contains("gallery") || key.contains("photos") ||
                key.contains("music") || key.contains("youtube") || key.contains("media") ||
                key.contains("video") || key.contains("spotify") || key.contains("vlc") -> AppCategory.MEDIA
            key.contains("calendar") || key.contains("docs") || key.contains("notes") ||
                key.contains("drive") || key.contains("keep") || key.contains("mail") ||
                key.contains("gmail") || key.contains("cash") || key.contains("venmo") -> AppCategory.PRODUCTIVITY
            key.contains("settings") || key.contains("system") -> AppCategory.SYSTEM
            key.contains("clock") || key.contains("calc") || key.contains("maps") ||
                key.contains("files") || key.contains("weather") || key.contains("deskclock") ||
                key.contains("chrome") || key.contains("browser") || key.contains("safari") -> AppCategory.UTILITIES
            else -> AppCategory.OTHER
        }
    }

    private fun launchOptions(): android.os.Bundle? {
        val rect = LaunchOrigin.rect ?: return null
        val view = LaunchOrigin.view ?: return null
        LaunchOrigin.rect = null
        return runCatching {
            android.app.ActivityOptions.makeScaleUpAnimation(
                view, rect.left, rect.top, rect.width(), rect.height()
            ).toBundle()
        }.getOrNull()
    }

    fun launchApp(app: InstalledApp): Boolean {
        return runCatching {
            val intent = Intent.makeMainActivity(
                ComponentName(app.packageName, app.activityName)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            context.startActivity(intent, launchOptions())
            true
        }.getOrElse {
            runCatching {
                val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)
                if (fallback != null) {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    fun searchWebInDefaultBrowser(query: String): Boolean {
        val clean = query.trim()
        val targetUrl = if (clean.isEmpty()) {
            "https://www.google.com"
        } else if (
            (clean.startsWith("http://") || clean.startsWith("https://")) && !clean.contains(" ")
        ) {
            clean
        } else if (clean.contains(".") && !clean.contains(" ") && clean.length > 3) {
            "https://$clean"
        } else {
            "https://www.google.com/search?q=${Uri.encode(clean)}"
        }

        return openUrlInDefaultBrowser(targetUrl) || runCatching {
            val webSearch = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webSearch)
            true
        }.getOrDefault(false)
    }

    fun openUrlInDefaultBrowser(url: String): Boolean {
        return runCatching {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(browserIntent)
            true
        }.getOrDefault(false)
    }

    fun openOrSearchKeepNotes(query: String, createNoteBody: String? = null): Boolean {
        val pm = context.packageManager
        val keepPackages = listOf(
            "com.google.android.keep",
            "com.samsung.android.app.notes",
            "com.miui.notes",
            "com.coloros.note"
        )

        val installedKeepPkg = keepPackages.firstOrNull { pkg ->
            runCatching { pm.getLaunchIntentForPackage(pkg) != null }.getOrDefault(false)
        }

        if (installedKeepPkg != null) {
            if (!createNoteBody.isNullOrBlank()) {
                val sendLaunched = runCatching {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        setPackage(installedKeepPkg)
                        putExtra(Intent.EXTRA_SUBJECT, query.ifBlank { "Quick Note" })
                        putExtra(Intent.EXTRA_TEXT, createNoteBody)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(shareIntent)
                    true
                }.getOrDefault(false)
                if (sendLaunched) return true
            }

            if (query.isNotBlank()) {
                val searchLaunched = runCatching {
                    val searchIntent = Intent(Intent.ACTION_SEARCH).apply {
                        setPackage(installedKeepPkg)
                        putExtra(SearchManager.QUERY, query)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(searchIntent)
                    true
                }.getOrDefault(false)
                if (searchLaunched) return true
            }

            val launchIntent = pm.getLaunchIntentForPackage(installedKeepPkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching {
                    context.startActivity(launchIntent)
                    return true
                }
            }
        }

        val keepWebUrl = if (query.isNotBlank()) {
            "https://keep.google.com/#search/text=${Uri.encode(query)}"
        } else {
            "https://keep.google.com/"
        }
        return openUrlInDefaultBrowser(keepWebUrl)
    }

    fun openFilesApp(fileItem: DeviceFileItem? = null): Boolean {
        val pm = context.packageManager
        val filePackages = listOf(
            "com.google.android.documentsui",
            "com.android.documentsui",
            "com.google.android.apps.nbu.files",
            "com.coloros.filemanager",
            "com.sec.android.app.myfiles"
        )

        if (fileItem == null) {
            for (pkg in filePackages) {
                val launch = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull()
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (runCatching { context.startActivity(launch); true }.getOrDefault(false)) {
                        return true
                    }
                }
            }
        }

        return runCatching {
            val mime = fileItem?.mimeType ?: "*/*"
            val openDocIntent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = mime
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(openDocIntent)
            true
        }.getOrElse {
            runCatching {
                val getContent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "*/*"
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(getContent)
                true
            }.getOrDefault(false)
        }
    }

    fun openDocumentScannerOrCamera(): Boolean {
        return runCatching {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            openFilesApp(null)
        }
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun uninstallApp(packageName: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            openAppInfo(packageName)
            false
        }
    }
}
