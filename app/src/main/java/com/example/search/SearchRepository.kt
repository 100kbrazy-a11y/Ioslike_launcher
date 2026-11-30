package com.example.search

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Runs every [SearchProvider] in parallel for the current query and publishes ranked results as they arrive.
 *
 *  - typing cancels the previous query completely (flatMapLatest)
 *  - Tier 1 (in-memory) providers run together, with no debounce, and the first list is published as soon as they finish
 *  - Tier 2 providers wait out their own debounce, run in the background, and each one republishes when it lands
 *  - one provider failing or timing out never affects the others (supervisorScope + per-provider isolation)
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchRepository(
    private val providers: List<SearchProvider>,
    private val ranker: ResultRanker,
    private val frecency: FrecencyStore,
    private val semanticMin: () -> Float,
    scope: CoroutineScope
) {
    private val query = MutableStateFlow("")

    /** last finished Tier 2 candidates per provider; reused (re-scored) while the next query's own results are still loading */
    @Volatile private var lastAsync: Map<String, List<Candidate>> = emptyMap()

    val output: StateFlow<SearchOutput> = query
        .flatMapLatest { raw -> pipeline(raw) }
        .stateIn(scope, SharingStarted.Eagerly, SearchOutput("", emptyList()))

    fun setQuery(raw: String) {
        query.value = raw
    }

    private fun pipeline(raw: String): Flow<SearchOutput> = channelFlow {
        val parsed = ParsedQuery.of(raw)
        if (parsed.isEmpty) {
            send(SearchOutput(raw, emptyList()))
            return@channelFlow
        }

        val pool = HashMap<String, List<Candidate>>()
        val lock = Mutex()
        for ((id, list) in lastAsync) {
            // drop the old scores: the ranker re-matches the titles against the new query and discards what no longer fits
            pool[id] = list.map { it.copy(lexicalOverride = null, semantic = 0f) }
        }

        suspend fun publish() {
            lock.withLock {
                val all = pool.values.flatten()
                val ranked = withContext(Dispatchers.Default) {
                    ranker.rank(parsed, all, frecency.snapshot(), semanticMin())
                }
                send(SearchOutput(raw, ranked))
            }
        }

        suspend fun run(p: SearchProvider, timeoutMs: Long) {
            val found = try {
                withTimeoutOrNull(timeoutMs) { p.search(parsed) }.orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                emptyList()
            }
            lock.withLock { pool[p.id] = found }
        }

        supervisorScope {
            // Tier 1: all together, no debounce
            val instant = providers.filter { it.tier == SearchTier.INSTANT }
            instant.map { p -> async(Dispatchers.Default) { run(p, INSTANT_TIMEOUT_MS) } }.awaitAll()
            publish()

            // Tier 2: independent background jobs, each one republishes when finished
            providers.filter { it.tier == SearchTier.ASYNC }.forEach { p ->
                launch(Dispatchers.Default) {
                    if (p.debounceMs > 0) delay(p.debounceMs)
                    run(p, ASYNC_TIMEOUT_MS)
                    lock.withLock { pool[p.id] }?.let { lastAsync = lastAsync + (p.id to it) }
                    publish()
                }
            }
        }
    }

    private companion object {
        const val INSTANT_TIMEOUT_MS = 400L
        const val ASYNC_TIMEOUT_MS = 3000L
    }
}
