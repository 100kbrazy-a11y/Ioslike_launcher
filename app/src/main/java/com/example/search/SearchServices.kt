package com.example.search

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import com.example.model.InstalledApp
import com.example.search.db.SearchDatabase
import com.example.search.index.CalendarIndexer
import com.example.search.index.ContactsIndexer
import com.example.search.index.DeepIndexer
import com.example.search.index.FilesIndexer
import com.example.search.index.IndexScheduler
import com.example.search.index.TextExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Process-wide wiring of the whole search engine. Created on first use; nothing heavy happens on the calling thread. */
class SearchServices private constructor(context: Context) {
    private val app: Context = context.applicationContext
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val prefs = SearchPrefs(app)
    val db: SearchDatabase = SearchDatabase.get(app)
    val appIndex = AppIndex(app, scope)
    val engine = AdaptiveEmbeddingEngine(app)
    private val vectors = VectorIndex()
    val semantic = RoomSemanticIndexer(db.items(), db.embeddings(), engine, vectors)
    val frecency = FrecencyStore(db.frecency(), scope)
    val indexedProvider = IndexedContentProvider(db.items(), prefs)

    val contactsIndexer = ContactsIndexer(app, db, prefs)
    val calendarIndexer = CalendarIndexer(app, db, prefs)
    val filesIndexer = FilesIndexer(app, db, prefs)
    val deepIndexer by lazy { DeepIndexer(db, TextExtractor(app), prefs) }

    val actions = SearchActionExecutor(app, appIndex)
    val quick = QuickActionRunner(app, actions)

    val repository = SearchRepository(
        providers = listOf(
            InstantAnswerProvider(),
            BangProvider(),
            AppProvider(appIndex),
            ShortcutProvider(appIndex),
            SettingsProvider(),
            indexedProvider,
            SemanticProvider(semantic, db.items(), appIndex, prefs),
            WebSuggestionProvider(prefs)
        ),
        ranker = ResultRanker(),
        frecency = frecency,
        semanticMin = { if (semantic.ready) engine.minScore else 0.5f },
        scope = scope
    )

    private val loadJob: Job = scope.launch(Dispatchers.IO) {
        try { engine.warmUp() } catch (_: Throwable) {}
        try { semantic.load() } catch (_: Throwable) {}
    }

    private val handler = Handler(Looper.getMainLooper())
    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            IndexScheduler.requestQuick(app)
        }
    }
    private val registered = HashSet<String>()

    init {
        scope.launch(Dispatchers.IO) {
            try { CurrencyRates.load(app); CurrencyRates.refresh(app) } catch (_: Throwable) {}
        }
        try { IndexScheduler.schedule(app) } catch (_: Throwable) {}
        registerObservers()
    }

    /** waits until stored vectors are in memory (used by background work) */
    suspend fun ensureLoaded() { loadJob.join() }

    /** the launcher's app list changed: refresh caches and make sure every app has a vector */
    fun onAppsChanged(apps: List<InstalledApp>) {
        appIndex.update(apps)
        scope.launch(Dispatchers.IO) {
            try {
                loadJob.join()
                semantic.indexApps(appIndex.apps)
            } catch (_: Throwable) {
            }
        }
    }

    /** call after the user grants or revokes a permission or flips a source switch */
    fun onSourcesChanged() {
        registerObservers()
        IndexScheduler.requestQuick(app, delaySeconds = 1)
    }

    fun missingPermissions(): Array<String> = SearchPermissions.missing(app, prefs)

    @Synchronized
    private fun registerObservers() {
        if (SearchPermissions.contacts(app)) register(ContactsContract.Contacts.CONTENT_URI)
        if (SearchPermissions.calendar(app)) register(CalendarContract.CONTENT_URI)
        if (SearchPermissions.files(app)) register(MediaStore.Files.getContentUri("external"))
    }

    private fun register(uri: android.net.Uri) {
        if (!registered.add(uri.toString())) return
        try {
            app.contentResolver.registerContentObserver(uri, true, observer)
        } catch (_: Throwable) {
            registered.remove(uri.toString())
        }
    }

    companion object {
        @Volatile private var instance: SearchServices? = null

        fun get(context: Context): SearchServices =
            instance ?: synchronized(this) {
                instance ?: SearchServices(context).also { instance = it }
            }
    }
}
