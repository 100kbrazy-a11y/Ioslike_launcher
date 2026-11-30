package com.example.search.db

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction

/**
 * One searchable thing: a contact, file, screenshot, calendar event, or an app (kept so the vector index can find apps too).
 * [rowId] is the SQLite rowid that the full-text table below mirrors.
 */
@Entity(
    tableName = "items",
    indices = [Index(value = ["itemKey"], unique = true), Index(value = ["type"]), Index(value = ["deep"])]
)
data class IndexedItem(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "rowid") val rowId: Long = 0,
    val itemKey: String,
    /** "app" | "contact" | "file" | "screenshot" | "event" */
    val type: String,
    val title: String,
    val subtitle: String,
    /** searchable text: notes, phone numbers, extracted document text, OCR text */
    val body: String,
    val uri: String,
    val mime: String,
    /** "|"-separated alternative names (nickname, phone digits) */
    val aliases: String,
    /** change marker (last-modified time) used to skip unchanged rows on re-index */
    val stamp: Long,
    /** 0 = text of the file has not been extracted yet, 1 = done (or nothing to extract) */
    val deep: Int,
    /** hash of title+subtitle+body, compared with the stored embedding to know when to re-embed */
    val hash: Int,
    /** contact: first phone number; event: "startMillis|location" */
    val extra: String = ""
)

/**
 * Full-text index over [IndexedItem]. Room supports FTS3/FTS4 (not FTS5) for declared tables; FTS4 gives the same
 * word-prefix MATCH queries and ships on every Android version.
 */
@Fts4(contentEntity = IndexedItem::class)
@Entity(tableName = "items_fts")
data class IndexedItemFts(
    val title: String,
    val subtitle: String,
    val body: String
)

/** Int8-quantised sentence vector for one item, tagged with the engine that produced it. */
@Entity(tableName = "embeddings", primaryKeys = ["itemKey", "engine"])
class ItemEmbedding(
    val itemKey: String,
    val engine: String,
    val dim: Int,
    val hash: Int,
    val vec: ByteArray
)

/** How often and how recently a result was opened. */
@Entity(tableName = "frecency")
data class FrecencyEntry(
    @PrimaryKey val itemKey: String,
    val count: Int,
    val lastUsed: Long
)

data class KeyStamp(val itemKey: String, val stamp: Long)

data class TypeCount(val type: String, val n: Int)

@Dao
interface ItemDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(items: List<IndexedItem>)

    @Query("DELETE FROM items WHERE itemKey IN (:keys)")
    suspend fun deleteKeys(keys: List<String>)

    @Query("SELECT itemKey, stamp FROM items WHERE type = :type")
    suspend fun keyStamps(type: String): List<KeyStamp>

    @Query("SELECT itemKey FROM items WHERE type = :type")
    suspend fun keys(type: String): List<String>

    @Query("UPDATE items SET body = :body, deep = 1, hash = :hash WHERE itemKey = :key")
    suspend fun updateBody(key: String, body: String, hash: Int)

    @Query("SELECT * FROM items WHERE type = :type")
    suspend fun byType(type: String): List<IndexedItem>

    @Query("SELECT * FROM items WHERE itemKey IN (:keys)")
    suspend fun byKeys(keys: List<String>): List<IndexedItem>

    @Query(
        "SELECT items.* FROM items JOIN items_fts ON items.rowid = items_fts.rowid " +
            "WHERE items_fts MATCH :match AND items.type NOT IN ('app','photo') LIMIT :limit"
    )
    suspend fun search(match: String, limit: Int): List<IndexedItem>

    @Query("SELECT * FROM items WHERE deep = 0 AND type IN ('file','screenshot','photo') ORDER BY stamp DESC LIMIT :limit")
    suspend fun pendingDeep(limit: Int): List<IndexedItem>

    @Query("SELECT COUNT(*) FROM items WHERE deep = 0 AND type IN ('file','screenshot','photo')")
    suspend fun pendingDeepCount(): Int

    @Query("SELECT COUNT(*) FROM items")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM items WHERE type IN ('file','screenshot','photo')")
    suspend fun deepTotal(): Int

    @Query("SELECT type, COUNT(*) AS n FROM items GROUP BY type")
    suspend fun countByType(): List<TypeCount>

    @Query(
        "SELECT items.* FROM items JOIN items_fts ON items.rowid = items_fts.rowid " +
            "WHERE items_fts MATCH :match AND items.type = 'photo' AND items.stamp BETWEEN :from AND :to " +
            "ORDER BY items.stamp DESC LIMIT :limit"
    )
    suspend fun searchPhotos(match: String, from: Long, to: Long, limit: Int): List<IndexedItem>

    @Query("SELECT * FROM items WHERE type = 'photo' AND stamp BETWEEN :from AND :to ORDER BY stamp DESC LIMIT :limit")
    suspend fun photosBetween(from: Long, to: Long, limit: Int): List<IndexedItem>

    @Query(
        "SELECT i.* FROM items i LEFT JOIN embeddings e ON e.itemKey = i.itemKey AND e.engine = :engine " +
            "WHERE e.itemKey IS NULL OR e.hash != i.hash LIMIT :limit"
    )
    suspend fun needingEmbedding(engine: String, limit: Int): List<IndexedItem>
}

@Dao
interface EmbeddingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rows: List<ItemEmbedding>)

    @Query("SELECT * FROM embeddings WHERE engine = :engine LIMIT :limit OFFSET :offset")
    suspend fun page(engine: String, limit: Int, offset: Int): List<ItemEmbedding>

    @Query("SELECT COUNT(*) FROM embeddings WHERE engine = :engine")
    suspend fun countForEngine(engine: String): Int

    @Query("DELETE FROM embeddings WHERE itemKey NOT IN (SELECT itemKey FROM items)")
    suspend fun deleteOrphans()

    @Query("DELETE FROM embeddings WHERE engine != :engine")
    suspend fun deleteOtherEngines(engine: String)
}

@Dao
interface FrecencyDao {
    @Query("SELECT * FROM frecency")
    suspend fun all(): List<FrecencyEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: FrecencyEntry)

    @Query("DELETE FROM frecency WHERE lastUsed < :before")
    suspend fun deleteOlderThan(before: Long)
}

@Database(
    entities = [IndexedItem::class, IndexedItemFts::class, ItemEmbedding::class, FrecencyEntry::class],
    version = 2,
    exportSchema = false
)
abstract class SearchDatabase : RoomDatabase() {
    abstract fun items(): ItemDao
    abstract fun embeddings(): EmbeddingDao
    abstract fun frecency(): FrecencyDao

    /** Replaces rows by key inside one transaction (delete first so the full-text index never keeps stale text). */
    suspend fun replaceItems(list: List<IndexedItem>) {
        if (list.isEmpty()) return
        withTransaction {
            list.map { it.itemKey }.chunked(500).forEach { items().deleteKeys(it) }
            list.chunked(500).forEach { items().upsert(it) }
        }
    }

    suspend fun removeKeys(keys: List<String>) {
        if (keys.isEmpty()) return
        withTransaction { keys.chunked(500).forEach { items().deleteKeys(it) } }
    }

    companion object {
        @Volatile private var instance: SearchDatabase? = null

        fun get(context: Context): SearchDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, SearchDatabase::class.java, "search_index.db")
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}
