package com.example.search.index

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.example.search.SearchPermissions
import com.example.search.SearchPrefs
import com.example.search.db.IndexedItem
import com.example.search.db.SearchDatabase
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Photos on this phone (the camera roll, including whatever Google Photos has synced down). Each photo is stored by its date;
 * what is IN the picture is added afterwards by the on-device image labeler ([TextExtractor]).
 */
class PhotosIndexer(private val context: Context, private val db: SearchDatabase, private val prefs: SearchPrefs) {

    suspend fun sync(): Boolean {
        if (!prefs.photos || !SearchPermissions.files(context)) {
            val had = db.items().keys("photo")
            if (had.isNotEmpty()) { db.removeKeys(had); db.embeddings().deleteOrphans(); return true }
            return false
        }
        val fresh = ArrayList<IndexedItem>()
        val fmt = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
        val base = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        @Suppress("DEPRECATION")
        val cols = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_MODIFIED,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATA
        )
        context.contentResolver.query(
            base, cols, "${MediaStore.Images.Media.SIZE} > 0", null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { c ->
            while (c.moveToNext() && fresh.size < MAX_PHOTOS) {
                val id = c.getLong(0)
                val name = c.getString(1).orEmpty()
                val taken = c.getLong(2)
                val modified = c.getLong(3)
                val mime = c.getString(4).orEmpty().ifBlank { "image/*" }
                val path = c.getString(5).orEmpty().lowercase()
                if ("screenshot" in path || "screenshot" in name.lowercase()) continue // the Screenshots section owns these
                val seconds = if (taken > 0) taken / 1000 else modified
                val title = fmt.format(Date(seconds * 1000))
                fresh.add(
                    IndexedItem(
                        itemKey = "photo:$id", type = "photo", title = title, subtitle = "Photo", body = "",
                        uri = ContentUris.withAppendedId(base, id).toString(), mime = mime,
                        aliases = name.substringBeforeLast('.').replace('_', ' ').replace('-', ' '),
                        stamp = seconds, deep = 0, hash = (title + "|photo").hashCode()
                    )
                )
            }
        }
        return db.syncType("photo", fresh)
    }

    private companion object { const val MAX_PHOTOS = 12_000 }
}
