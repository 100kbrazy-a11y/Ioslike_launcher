package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.content.res.ResourcesCompat
import com.example.model.InstalledIconPack
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.util.concurrent.ConcurrentHashMap

/**
 * Discovers installed 3rd-party Android icon pack APKs (ADW / Nova / Lawnchair / Apex standard)
 * and parses their `appfilter.xml` to resolve custom per-activity or per-package icon drawables.
 */
object ThirdPartyIconPackManager {

    private val ICON_PACK_ACTIONS = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.anddoes.launcher.THEME",
        "com.teslacoilsw.launcher.THEME",
        "app.lawnchair.icons.THEMED_ICON"
    )

    data class ParsedAppFilter(
        val componentToDrawable: Map<String, String>,
        val packageToDrawable: Map<String, String>
    )

    private val parsedFilterCache = ConcurrentHashMap<String, ParsedAppFilter>()

    /**
     * Queries PackageManager for all installed 3rd-party icon pack APKs.
     */
    fun getInstalledIconPacks(context: Context): List<InstalledIconPack> {
        val pm = context.packageManager
        val ownPackage = context.packageName
        val discovered = LinkedHashMap<String, InstalledIconPack>()

        for (action in ICON_PACK_ACTIONS) {
            val intent = Intent(action)
            val resolves: List<ResolveInfo> = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(
                        intent,
                        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(intent, 0)
                }
            }.getOrDefault(emptyList())

            for (resolve in resolves) {
                val pkg = resolve.activityInfo?.packageName ?: continue
                if (pkg == ownPackage || pkg in discovered) continue
                val label = runCatching {
                    resolve.loadLabel(pm)?.toString()?.trim()
                }.getOrNull().orEmpty().ifBlank { pkg }
                val icon = runCatching { resolve.loadIcon(pm) }.getOrNull()
                discovered[pkg] = InstalledIconPack(
                    packageName = pkg,
                    label = label,
                    previewIcon = icon
                )
            }
        }

        return discovered.values.sortedBy { it.label.lowercase() }
    }

    /**
     * Loads a themed Drawable from [iconPackPkg] for the target [packageName] and [activityName],
     * or returns null if the icon pack does not define an override for this app.
     */
    fun loadThemedDrawable(
        context: Context,
        iconPackPkg: String,
        packageName: String,
        activityName: String
    ): Drawable? {
        if (iconPackPkg.isBlank() || packageName.isBlank()) return null
        val pm = context.packageManager
        val packResources = runCatching {
            pm.getResourcesForApplication(iconPackPkg)
        }.getOrNull() ?: return null

        val filter = parsedFilterCache.getOrPut(iconPackPkg) {
            parseAppFilter(packResources, iconPackPkg)
        }

        val fullComp = "$packageName/$activityName"
        val shortComp = if (activityName.startsWith(packageName)) {
            "$packageName/${activityName.removePrefix(packageName)}"
        } else {
            fullComp
        }

        val drawableName = filter.componentToDrawable[fullComp]
            ?: filter.componentToDrawable[shortComp]
            ?: filter.packageToDrawable[packageName]
            ?: return null

        val resId = packResources.getIdentifier(drawableName, "drawable", iconPackPkg)
            .takeIf { it != 0 }
            ?: packResources.getIdentifier(drawableName, "mipmap", iconPackPkg)
                .takeIf { it != 0 }
            ?: return null

        return runCatching {
            ResourcesCompat.getDrawable(packResources, resId, null)
        }.getOrNull()
    }

    fun parseAppFilterXmlStream(parser: XmlPullParser): ParsedAppFilter {
        val componentMap = HashMap<String, String>()
        val packageMap = HashMap<String, String>()

        runCatching {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val componentAttr = parser.getAttributeValue(null, "component").orEmpty()
                    val drawableAttr = parser.getAttributeValue(null, "drawable").orEmpty()
                    if (componentAttr.startsWith("ComponentInfo{") &&
                        componentAttr.endsWith("}") &&
                        drawableAttr.isNotBlank()
                    ) {
                        val inner = componentAttr
                            .removePrefix("ComponentInfo{")
                            .removeSuffix("}")
                            .trim()
                        val parts = inner.split("/")
                        if (parts.size == 2) {
                            val pkg = parts[0].trim()
                            val act = parts[1].trim()
                            val normalizedAct = if (act.startsWith(".")) "$pkg$act" else act
                            if (pkg.isNotBlank()) {
                                componentMap["$pkg/$normalizedAct"] = drawableAttr
                                componentMap["$pkg/$act"] = drawableAttr
                                packageMap.putIfAbsent(pkg, drawableAttr)
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        }

        return ParsedAppFilter(
            componentToDrawable = componentMap,
            packageToDrawable = packageMap
        )
    }

    private fun parseAppFilter(packResources: Resources, iconPackPkg: String): ParsedAppFilter {
        // 1. Try res/xml/appfilter.xml first
        val xmlResId = packResources.getIdentifier("appfilter", "xml", iconPackPkg)
        if (xmlResId != 0) {
            runCatching {
                packResources.getXml(xmlResId).use { xmlParser ->
                    return parseAppFilterXmlStream(xmlParser)
                }
            }
        }

        // 2. Fallback to assets/appfilter.xml
        runCatching {
            packResources.assets.open("appfilter.xml").use { inputStream ->
                val factory = XmlPullParserFactory.newInstance()
                val parser = factory.newPullParser()
                parser.setInput(inputStream, "UTF-8")
                return parseAppFilterXmlStream(parser)
            }
        }

        return ParsedAppFilter(emptyMap(), emptyMap())
    }
}
