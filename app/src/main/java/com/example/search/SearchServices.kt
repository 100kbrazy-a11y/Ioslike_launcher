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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import android.os.SystemClock
import com.example.search.index.PhotosIndexer

/** What the Settings progress bar shows. */
data class IndexStatus(
    val running: Boolean = false,
    val phase: String = "",
    /** 0..1 across scanning, reading documents / photos, and learning meanings */
    val overall: Float = 0f,
    val total: Int = 0,
    val understood: Int = 0,
    val pendingReading: Int = 0,
    val counts: Map<String, Int> = emptyMap()
)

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
    val photosIndexer = PhotosIndexer(app, db, prefs)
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
            PhotoProvider(db.items(), prefs),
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

    private val indexLock = Mutex()
    private val _status = MutableStateFlow(IndexStatus())
    val status: StateFlow<IndexStatus> = _status.asStateFlow()
    private var manualJob: Job? = null

    /** recomputes the numbers behind the progress bar from the database */
    suspend fun refreshStatus(phase: String? = null, running: Boolean? = null) {
        try {
            val items = db.items()
            val total = items.count()
            val understood = db.embeddings().countForEngine(engine.name)
            val deepTotal = items.deepTotal()
            val pending = items.pendingDeepCount()
            val counts = items.countByType().associate { it.type to it.n }
            val reading = if (deepTotal == 0) 1f else 1f - pending.toFloat() / deepTotal
            val learning = if (total == 0) 1f else (understood.toFloat() / total).coerceIn(0f, 1f)
            val overall = if (total == 0) 0f else (0.1f + 0.4f * reading + 0.5f * learning).coerceIn(0f, 1f)
            _status.value = _status.value.copy(
                running = running ?: _status.value.running,
                phase = phase ?: _status.value.phase,
                overall = overall, total = total, understood = understood, pendingReading = pending, counts = counts
            )
        } catch (_: Throwable) {
        }
    }

    /**
     * One indexing pass, used by the background worker and by the "Index now" button.
     * [full] also reads text / labels out of documents and photos and learns meanings until [deadline] (SystemClock uptime).
     */
    suspend fun runIndexPass(full: Boolean, deadline: Long): Int {
        var work = 0
        indexLock.withLock {
            try {
                loadJob.join()
                refreshStatus("Scanning your phone", true)
                try { if (contactsIndexer.sync()) indexedProvider.invalidate() } catch (_: Exception) {}
                refreshStatus()
                try { calendarIndexer.sync() } catch (_: Exception) {}
                try { filesIndexer.sync() } catch (_: Exception) {}
                refreshStatus()
                try { photosIndexer.sync() } catch (_: Exception) {}
                refreshStatus()

                if (full) {
                    while (SystemClock.elapsedRealtime() < deadline) {
                        refreshStatus("Reading documents and photos", true)
                        if (db.items().pendingDeepCount() == 0) break
                        val n = deepIndexer.run(12, deadline)
                        if (n == 0) break
                        work += n
                    }
                }
                val batch = if (full) 60 else 120
                while (SystemClock.elapsedRealtime() < deadline) {
                    refreshStatus("Learning what things mean", true)
                    val n = semantic.embedPending(batch)
                    work += n
                    if (n == 0 || !full) break
                }
            } finally {
                refreshStatus(if (_status.value.overall >= 0.999f) "Up to date" else "Paused", false)
            }
        }
        return work
    }

    fun startManualIndex() {
        if (manualJob?.isActive == true) return
        manualJob = scope.launch(Dispatchers.IO) {
            runIndexPass(true, SystemClock.elapsedRealtime() + 6 * 60 * 60_000L)
        }
    }

    fun stopManualIndex() {
        manualJob?.cancel()
        manualJob = null
        scope.launch(Dispatchers.IO) { refreshStatus("Paused", false) }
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
