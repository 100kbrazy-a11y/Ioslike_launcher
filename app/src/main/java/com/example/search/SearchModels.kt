package com.example.search

import android.content.Intent
import androidx.compose.runtime.Immutable

/** What a result is. [order] is the section order in the Spotlight screen. */
enum class ResultType(val label: String, val order: Int) {
    INSTANT("Top Hit", 0),
    APP("Apps", 1),
    SHORTCUT("App Shortcuts", 2),
    SETTING("Settings", 3),
    CONTACT("Contacts", 4),
    EVENT("Calendar", 5),
    PHOTO("Photos", 6),
    FILE("Files", 7),
    SCREENSHOT("Screenshots", 8),
    BANG("Search the Web", 9),
    WEB("Web Suggestions", 10)
}

/** What happens when a result is opened. */
sealed interface SearchAction {
    data class LaunchApp(val appKey: String) : SearchAction
    data class LaunchShortcut(val packageName: String, val shortcutId: String) : SearchAction
    data class StartIntent(val intent: Intent) : SearchAction
    data class OpenUri(val uri: String, val mime: String?) : SearchAction
    data class Copy(val text: String) : SearchAction
    data class WebUrl(val url: String) : SearchAction
    data class Dial(val number: String) : SearchAction
}

@Immutable
data class SearchResult(
    val id: String,
    val type: ResultType,
    val title: String,
    val subtitle: String,
    val action: SearchAction,
    val score: Float,
    /** extra detail for the UI, e.g. "calc", "unit", "currency", "url", "phone", "semantic" */
    val badge: String? = null,
    /** type-specific payload: contact -> first phone number, event -> "startMillis|location" */
    val extra: String? = null
)

/** The ranked output for one query. The UI only trusts it when [query] still equals what is typed. */
@Immutable
data class SearchOutput(val query: String, val results: List<SearchResult>)

/** Which latency tier a provider belongs to. */
enum class SearchTier {
    /** in-memory, answers in a few ms, never debounced */
    INSTANT,
    /** database, vectors or network: runs in the background after a short debounce */
    ASYNC
}

/** A result before ranking. Providers fill in what they know; [ResultRanker] does the scoring. */
data class Candidate(
    val id: String,
    val type: ResultType,
    val title: String,
    val subtitle: String,
    val action: SearchAction,
    /** other names the item is known by (synonyms, nicknames, phone digits) */
    val aliases: List<String> = emptyList(),
    /** the provider already knows how well this matches (0..1); skips text matching */
    val lexicalOverride: Float? = null,
    /** cosine similarity from the vector index (0..1), if any */
    val semantic: Float = 0f,
    /** small additive boost, e.g. for events that start soon */
    val boost: Float = 0f,
    /** always shown, above everything else (calculator answers, bangs) */
    val pinned: Boolean = false,
    val badge: String? = null,
    val extra: String? = null
)

data class ParsedQuery(val raw: String, val text: String, val tokens: List<String>) {
    val isEmpty: Boolean get() = text.isEmpty()

    companion object {
        fun of(raw: String): ParsedQuery {
            val trimmed = raw.trim()
            val norm = TextMatcher.normalize(trimmed)
            return ParsedQuery(trimmed, norm, TextMatcher.words(norm))
        }
    }
}

/** A source of results. Providers must be cheap to call and must never throw into the pipeline (the repository isolates them). */
interface SearchProvider {
    val id: String
    val tier: SearchTier

    /** wait this long (ms) before running; a newer keystroke cancels the wait */
    val debounceMs: Long get() = 0L

    suspend fun search(query: ParsedQuery): List<Candidate>
}
