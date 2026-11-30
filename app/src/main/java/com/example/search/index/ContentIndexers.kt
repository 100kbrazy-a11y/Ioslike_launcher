package com.example.search.index

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import com.example.search.SearchPermissions
import com.example.search.SearchPrefs
import com.example.search.db.IndexedItem
import com.example.search.db.SearchDatabase
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Shared "what changed" logic: keep rows whose stamp is unchanged, replace the rest, delete what disappeared. */
internal suspend fun SearchDatabase.syncType(type: String, fresh: List<IndexedItem>): Boolean {
    val existing = items().keyStamps(type).associate { it.itemKey to it.stamp }
    val freshKeys = fresh.asSequence().map { it.itemKey }.toHashSet()
    val removed = existing.keys.filter { it !in freshKeys }
    val changed = fresh.filter { existing[it.itemKey] != it.stamp }
    if (removed.isNotEmpty()) removeKeys(removed)
    if (changed.isNotEmpty()) replaceItems(changed)
    if (removed.isNotEmpty()) embeddings().deleteOrphans()
    return removed.isNotEmpty() || changed.isNotEmpty()
}

class ContactsIndexer(private val context: Context, private val db: SearchDatabase, private val prefs: SearchPrefs) {

    /** returns true when the index changed */
    suspend fun sync(): Boolean {
        if (!prefs.contacts || !SearchPermissions.contacts(context)) {
            val had = db.items().keys("contact")
            if (had.isNotEmpty()) { db.removeKeys(had); db.embeddings().deleteOrphans(); return true }
            return false
        }
        val cr = context.contentResolver
        val phones = HashMap<Long, MutableList<String>>()
        val nicks = HashMap<Long, MutableList<String>>()
        val notes = HashMap<Long, String>()

        cr.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data.CONTACT_ID, ContactsContract.Data.MIMETYPE, ContactsContract.Data.DATA1),
            "${ContactsContract.Data.MIMETYPE} IN (?,?,?)",
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
            ),
            null
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val mime = c.getString(1) ?: continue
                val value = c.getString(2)?.trim().orEmpty()
                if (value.isEmpty()) continue
                when (mime) {
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> phones.getOrPut(id) { ArrayList() }.add(value)
                    ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE -> nicks.getOrPut(id) { ArrayList() }.add(value)
                    ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE -> notes[id] = value.take(400)
                }
            }
        }

        val fresh = ArrayList<IndexedItem>()
        cr.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.LOOKUP_KEY,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.CONTACT_LAST_UPDATED_TIMESTAMP
            ),
            null, null, null
        )?.use { c ->
            while (c.moveToNext() && fresh.size < 8000) {
                val id = c.getLong(0)
                val lookup = c.getString(1) ?: continue
                val name = c.getString(2)?.trim().orEmpty()
                if (name.isEmpty()) continue
                val updated = c.getLong(3)
                val numbers = phones[id].orEmpty().distinct()
                val nickList = nicks[id].orEmpty()
                val note = notes[id].orEmpty()
                val body = (numbers + nickList + listOf(note)).filter { it.isNotBlank() }.joinToString(" ")
                val aliases = (nickList + numbers.map { n -> n.filter { it.isDigit() } }).filter { it.isNotBlank() }.joinToString("|")
                fresh.add(
                    IndexedItem(
                        itemKey = "contact:$id", type = "contact", title = name,
                        subtitle = numbers.firstOrNull() ?: "Contact", body = body,
                        uri = ContactsContract.Contacts.getLookupUri(id, lookup).toString(), mime = "",
                        aliases = aliases, stamp = updated, deep = 1, hash = (name + "|" + body).hashCode(),
                        extra = numbers.firstOrNull().orEmpty()
                    )
                )
            }
        }
        return db.syncType("contact", fresh)
    }
}

class CalendarIndexer(private val context: Context, private val db: SearchDatabase, private val prefs: SearchPrefs) {

    suspend fun sync(): Boolean {
        if (!prefs.calendar || !SearchPermissions.calendar(context)) {
            val had = db.items().keys("event")
            if (had.isNotEmpty()) { db.removeKeys(had); db.embeddings().deleteOrphans(); return true }
            return false
        }
        val now = System.currentTimeMillis()
        val begin = now - 14L * 86_400_000L
        val end = now + 180L * 86_400_000L
        val fresh = ArrayList<IndexedItem>()
        val fmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, begin)
        ContentUris.appendId(builder, end)
        context.contentResolver.query(
            builder.build(),
            arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.DESCRIPTION
            ),
            null, null, "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { c ->
            while (c.moveToNext() && fresh.size < 1500) {
                val eventId = c.getLong(0)
                val title = c.getString(1)?.trim().orEmpty()
                if (title.isEmpty()) continue
                val start = c.getLong(2)
                val place = c.getString(3)?.trim().orEmpty()
                val desc = c.getString(4)?.trim().orEmpty().take(400)
                val whenText = fmt.format(Date(start))
                val subtitle = if (place.isEmpty()) whenText else "$whenText • $place"
                val body = (listOf(place, desc)).filter { it.isNotBlank() }.joinToString(" ")
                fresh.add(
                    IndexedItem(
                        itemKey = "event:$eventId:$start", type = "event", title = title, subtitle = subtitle, body = body,
                        uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId).toString(),
                        mime = "", aliases = "", stamp = start, deep = 1, hash = (title + "|" + subtitle + "|" + body).hashCode(),
                        extra = "$start|$place"
                    )
                )
            }
        }
        return db.syncType("event", fresh)
    }
}

/** Documents, downloads, screenshots and media files from MediaStore. Text inside them is added later by [DeepIndexer]. */
class FilesIndexer(private val context: Context, private val db: SearchDatabase, private val prefs: SearchPrefs) {

    private val docExt = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "rtf", "csv", "epub", "odt", "ods", "odp", "json", "log", "zip", "apk"
    )
    private val deepExt = setOf("pdf", "docx", "txt", "md", "csv", "log", "json")

    suspend fun sync(): Boolean {
        if (!prefs.files || !SearchPermissions.files(context)) {
            val had = db.items().keys("file") + db.items().keys("screenshot")
            if (had.isNotEmpty()) { db.removeKeys(had); db.embeddings().deleteOrphans(); return true }
            return false
        }
        val files = ArrayList<IndexedItem>()
        val shots = ArrayList<IndexedItem>()
        var media = 0
        val uri = MediaStore.Files.getContentUri("external")
        @Suppress("DEPRECATION")
        val cols = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATA
        )
        context.contentResolver.query(
            uri, cols,
            "${MediaStore.Files.FileColumns.SIZE} > 0",
            null, "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
        )?.use { c ->
            var scanned = 0
            while (c.moveToNext() && scanned < 80_000 && files.size + shots.size < 20_000) {
                scanned++
                val id = c.getLong(0)
                val name = c.getString(1)?.trim().orEmpty()
                if (name.isEmpty() || name.startsWith(".")) continue
                val mime = c.getString(2).orEmpty()
                val modified = c.getLong(3)
                val size = c.getLong(4)
                val path = c.getString(5).orEmpty()
                val ext = name.substringAfterLast('.', "").lowercase()
                val lowerPath = path.lowercase()
                val folder = path.substringBeforeLast('/', "").substringAfterLast('/')
                val itemUri = ContentUris.withAppendedId(uri, id).toString()
                val sub = (if (folder.isNotEmpty()) "$folder • " else "") + sizeLabel(size)

                when {
                    mime.startsWith("image/") -> {
                        if ("screenshot" in lowerPath || "screenshot" in name.lowercase()) {
                            shots.add(item("file:$id", "screenshot", name, sub, itemUri, mime, modified, deep = if (prefs.ocr) 0 else 1))
                        }
                    }
                    mime.startsWith("audio/") || mime.startsWith("video/") -> {
                        if (media < 4000) {
                            media++
                            files.add(item("file:$id", "file", name, sub, itemUri, mime, modified, deep = 1))
                        }
                    }
                    ext in docExt || mime.startsWith("text/") || "/download" in lowerPath -> {
                        val deep = if (ext in deepExt || mime.startsWith("text/")) 0 else 1
                        files.add(item("file:$id", "file", name, sub, itemUri, mime.ifBlank { guessMime(ext) }, modified, deep))
                    }
                }
            }
        }
        val changedFiles = db.syncType("file", files)
        val changedShots = db.syncType("screenshot", shots)
        return changedFiles || changedShots
    }

    private fun item(key: String, type: String, name: String, sub: String, uri: String, mime: String, stamp: Long, deep: Int) =
        IndexedItem(
            itemKey = key, type = type, title = name, subtitle = sub, body = "", uri = uri, mime = mime,
            aliases = name.substringBeforeLast('.').replace('_', ' ').replace('-', ' '),
            stamp = stamp, deep = deep, hash = (name + "|" + sub).hashCode()
        )

    private fun sizeLabel(bytes: Long): String = when {
        bytes >= 1_048_576L -> "%.1f MB".format(Locale.US, bytes / 1_048_576.0)
        bytes >= 1024L -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }

    private fun guessMime(ext: String): String = when (ext) {
        "pdf" -> "application/pdf"
        "doc" -> "application/msword"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xls" -> "application/vnd.ms-excel"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "ppt" -> "application/vnd.ms-powerpoint"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        "txt", "md", "log" -> "text/plain"
        "csv" -> "text/csv"
        "apk" -> "application/vnd.android.package-archive"
        else -> ""
    }
}
