package com.example.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.util.Xml
import androidx.compose.runtime.mutableStateListOf
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

// ---------------------------------------------------------------------------------------------------------------------
// Up Next: real events from the phone's calendar
// ---------------------------------------------------------------------------------------------------------------------

data class AgendaEvent(
    val id: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    val location: String,
    val color: Int
)

object AgendaRepository {
    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Events that have not ended yet, starting within the next [days] days, soonest first. */
    suspend fun upcoming(context: Context, now: Long, days: Int = 7, limit: Int = 8): List<AgendaEvent> = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) return@withContext emptyList()
        runCatching {
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, now)
            ContentUris.appendId(builder, now + days * 24L * 60L * 60L * 1000L)
            val out = ArrayList<AgendaEvent>()
            context.contentResolver.query(
                builder.build(),
                arrayOf(
                    CalendarContract.Instances.EVENT_ID,
                    CalendarContract.Instances.TITLE,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END,
                    CalendarContract.Instances.ALL_DAY,
                    CalendarContract.Instances.EVENT_LOCATION,
                    CalendarContract.Instances.CALENDAR_COLOR
                ),
                null, null, CalendarContract.Instances.BEGIN + " ASC"
            )?.use { c ->
                while (c.moveToNext() && out.size < limit) {
                    val end = c.getLong(3)
                    if (end <= now) continue
                    out.add(
                        AgendaEvent(
                            id = c.getLong(0),
                            title = c.getString(1)?.takeIf { it.isNotBlank() } ?: "Untitled event",
                            begin = c.getLong(2),
                            end = end,
                            allDay = c.getInt(4) == 1,
                            location = c.getString(5).orEmpty(),
                            color = c.getInt(6)
                        )
                    )
                }
            }
            out.toList()
        }.getOrDefault(emptyList())
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Favorites: starred contacts
// ---------------------------------------------------------------------------------------------------------------------

data class FavoriteContact(val contactId: Long, val name: String, val number: String, val lookupUri: String)

object FavoritesRepository {
    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    suspend fun starred(context: Context, limit: Int = 12): List<FavoriteContact> = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) return@withContext emptyList()
        runCatching {
            val seen = HashSet<Long>()
            val out = ArrayList<FavoriteContact>()
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                ContactsContract.Contacts.STARRED + "=1", null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC"
            )?.use { c ->
                while (c.moveToNext() && out.size < limit) {
                    val id = c.getLong(0)
                    if (!seen.add(id)) continue
                    val lookupKey = c.getString(1) ?: continue
                    out.add(
                        FavoriteContact(
                            contactId = id,
                            name = c.getString(2).orEmpty(),
                            number = c.getString(3).orEmpty(),
                            lookupUri = ContactsContract.Contacts.getLookupUri(id, lookupKey).toString()
                        )
                    )
                }
            }
            out.toList()
        }.getOrDefault(emptyList())
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Headlines: live top stories (Google News RSS), cached for a while
// ---------------------------------------------------------------------------------------------------------------------

data class Headline(val title: String, val source: String, val url: String, val publishedMillis: Long)

object HeadlinesRepository {
    private const val PREFS = "today_headlines"
    private const val MAX_AGE_MS = 20 * 60 * 1000L

    fun cached(context: Context): List<Headline> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("json", null) ?: return emptyList()
        return runCatching { decode(raw) }.getOrDefault(emptyList())
    }

    suspend fun load(context: Context, force: Boolean = false): List<Headline> = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val at = prefs.getLong("at", 0L)
        val old = cached(context)
        if (!force && old.isNotEmpty() && System.currentTimeMillis() - at < MAX_AGE_MS) return@withContext old
        val locale = Locale.getDefault()
        val lang = locale.language.ifBlank { "en" }
        val country = locale.country.ifBlank { "US" }
        val url = "https://news.google.com/rss?hl=$lang-$country&gl=$country&ceid=$country:$lang"
        val fresh = runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Home-Launcher")
            try {
                if (c.responseCode != 200) emptyList() else parse(c.inputStream.bufferedReader().use { it.readText() })
            } finally {
                c.disconnect()
            }
        }.getOrDefault(emptyList())
        if (fresh.isEmpty()) return@withContext old
        prefs.edit().putString("json", encode(fresh)).putLong("at", System.currentTimeMillis()).apply()
        fresh
    }

    private fun parse(xml: String): List<Headline> {
        val parser = Xml.newPullParser()
        parser.setInput(xml.reader())
        val out = ArrayList<Headline>()
        var title = ""
        var link = ""
        var source = ""
        var pub = 0L
        var inItem = false
        var tag = ""
        var event = parser.eventType
        val fmt = java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
        while (event != XmlPullParser.END_DOCUMENT && out.size < 20) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name
                    if (tag == "item") { inItem = true; title = ""; link = ""; source = ""; pub = 0L }
                }
                XmlPullParser.TEXT -> if (inItem) {
                    val t = parser.text.orEmpty()
                    when (tag) {
                        "title" -> title += t
                        "link" -> link += t
                        "source" -> source += t
                        "pubDate" -> pub = runCatching { fmt.parse(t.trim())?.time ?: 0L }.getOrDefault(0L)
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "item") {
                        inItem = false
                        var clean = title.trim()
                        val src = source.trim()
                        if (src.isNotEmpty() && clean.endsWith(" - $src")) clean = clean.removeSuffix(" - $src")
                        if (clean.isNotEmpty() && link.isNotBlank()) out.add(Headline(clean, src, link.trim(), pub))
                    }
                    tag = ""
                }
            }
            event = parser.next()
        }
        return out
    }

    private fun encode(list: List<Headline>): String {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("t", it.title).put("s", it.source).put("u", it.url).put("p", it.publishedMillis)) }
        return arr.toString()
    }

    private fun decode(raw: String): List<Headline> {
        val arr = JSONArray(raw)
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Headline(o.getString("t"), o.optString("s"), o.getString("u"), o.optLong("p"))
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// To-Do: tiny local checklist shared by every To-Do widget
// ---------------------------------------------------------------------------------------------------------------------

class TodoItem(val id: Long, val text: String, val done: Boolean)

object TodoStore {
    private const val PREFS = "today_todo"
    val items = mutableStateListOf<TodoItem>()
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("items", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                items.add(TodoItem(o.getLong("i"), o.getString("t"), o.optBoolean("d")))
            }
        }
    }

    private fun save(context: Context) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("i", it.id).put("t", it.text).put("d", it.done)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("items", arr.toString()).apply()
    }

    fun add(context: Context, text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        // new tasks go on top of the open ones
        items.add(0, TodoItem(System.nanoTime(), t, false))
        save(context)
    }

    fun toggle(context: Context, id: Long) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx < 0) return
        val cur = items[idx]
        items[idx] = TodoItem(cur.id, cur.text, !cur.done)
        save(context)
    }

    fun remove(context: Context, id: Long) {
        items.removeAll { it.id == id }
        save(context)
    }

    fun clearDone(context: Context) {
        items.removeAll { it.done }
        save(context)
    }
}
