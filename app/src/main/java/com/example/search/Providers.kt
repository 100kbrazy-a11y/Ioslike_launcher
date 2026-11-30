package com.example.search

import android.content.Context
import com.example.search.db.IndexedItem
import com.example.search.db.ItemDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

// =============================================================================================
// Tier 1: in-memory providers. They never touch disk or network and answer in a few milliseconds.
// =============================================================================================

class AppProvider(private val index: AppIndex) : SearchProvider {
    override val id = "apps"
    override val tier = SearchTier.INSTANT

    override suspend fun search(query: ParsedQuery): List<Candidate> {
        val apps = index.apps
        if (apps.isEmpty()) return emptyList()
        val q = query.text
        val out = ArrayList<Candidate>()
        for (a in apps) {
            var lex = TextMatcher.score(query.raw, a.label, listOf(a.packageAlias))
            // words describing what the app does ("photos camera") match a little weaker than its name
            if (lex < 0.8f && q.length >= 3) {
                for (kw in a.keywords.split(' ')) {
                    if (kw.length < 3) continue
                    val s = when {
                        kw == q -> 0.66f
                        kw.startsWith(q) -> 0.56f
                        else -> 0f
                    }
                    if (s > lex) lex = s
                }
            }
            if (lex < ResultRanker.LEXICAL_MIN) continue
            out.add(
                Candidate(
                    id = "app:${a.appKey}",
                    type = ResultType.APP,
                    title = a.label,
                    subtitle = a.category,
                    action = SearchAction.LaunchApp(a.appKey),
                    lexicalOverride = lex
                )
            )
        }
        return out
    }
}

class ShortcutProvider(private val index: AppIndex) : SearchProvider {
    override val id = "shortcuts"
    override val tier = SearchTier.INSTANT

    override suspend fun search(query: ParsedQuery): List<Candidate> {
        if (query.text.length < 2) return emptyList()
        val shortcuts = index.shortcuts
        if (shortcuts.isEmpty()) return emptyList()
        val out = ArrayList<Candidate>()
        for (s in shortcuts) {
            val lex = TextMatcher.score(query.raw, s.label, listOf("${s.appLabel} ${s.label}")) * 0.97f
            if (lex < ResultRanker.LEXICAL_MIN) continue
            out.add(
                Candidate(
                    id = "shortcut:${s.packageName}/${s.id}",
                    type = ResultType.SHORTCUT,
                    title = s.label,
                    subtitle = s.appLabel,
                    action = SearchAction.LaunchShortcut(s.packageName, s.id),
                    lexicalOverride = lex
                )
            )
        }
        return out
    }
}

class SettingsProvider : SearchProvider {
    override val id = "settings"
    override val tier = SearchTier.INSTANT

    override suspend fun search(query: ParsedQuery): List<Candidate> {
        if (query.text.length < 2) return emptyList()
        val out = ArrayList<Candidate>()
        for (e in SettingsDictionary.entries) {
            val lex = TextMatcher.score(query.raw, e.title, e.synonyms)
            if (lex < ResultRanker.LEXICAL_MIN) continue
            out.add(
                Candidate(
                    id = "setting:${e.id}",
                    type = ResultType.SETTING,
                    title = e.title,
                    subtitle = "Settings",
                    action = SearchAction.StartIntent(SettingsDictionary.intentFor(e)),
                    lexicalOverride = lex
                )
            )
        }
        return out
    }
}

/** Calculator, unit conversion, currency, links and phone numbers. Each answer is pinned to the top. */
class InstantAnswerProvider : SearchProvider {
    override val id = "instant"
    override val tier = SearchTier.INSTANT

    override suspend fun search(query: ParsedQuery): List<Candidate> {
        val raw = query.raw
        if (raw.isEmpty() || raw.startsWith("!")) return emptyList()
        val out = ArrayList<Candidate>(2)

        val answer = MathEvaluator.evaluate(raw) ?: UnitConverter.convert(raw) ?: CurrencyRates.convert(raw)
        if (answer != null) {
            out.add(
                Candidate(
                    id = "instant:${answer.badge}",
                    type = ResultType.INSTANT,
                    title = answer.value,
                    subtitle = answer.expression,
                    action = SearchAction.Copy(answer.value),
                    lexicalOverride = 1f,
                    pinned = true,
                    badge = answer.badge
                )
            )
        }
        PatternDetectors.asUrl(raw)?.let { url ->
            out.add(
                Candidate(
                    id = "instant:url",
                    type = ResultType.INSTANT,
                    title = url.removePrefix("https://").removePrefix("http://"),
                    subtitle = "Open in browser",
                    action = SearchAction.WebUrl(url),
                    lexicalOverride = 1f,
                    pinned = true,
                    badge = "url"
                )
            )
        }
        PatternDetectors.asPhone(raw)?.let { number ->
            out.add(
                Candidate(
                    id = "instant:phone",
                    type = ResultType.INSTANT,
                    title = number,
                    subtitle = "Call",
                    action = SearchAction.Dial(number),
                    lexicalOverride = 1f,
                    pinned = true,
                    badge = "phone"
                )
            )
        }
        return out
    }
}

/** "!yt cats" opens YouTube search; "!" or "!y" lists the matching shortcuts. */
class BangProvider : SearchProvider {
    override val id = "bangs"
    override val tier = SearchTier.INSTANT

    override suspend fun search(query: ParsedQuery): List<Candidate> {
        val raw = query.raw
        if (!raw.startsWith("!")) return emptyList()
        val parsed = Bangs.parse(raw)
        if (parsed != null) {
            val (bang, rest) = parsed
            val url = Bangs.url(bang, rest)
            return listOf(
                Candidate(
                    id = "bang:${bang.name}",
                    type = ResultType.BANG,
                    title = if (rest.isEmpty()) "Open ${bang.name}" else "Search ${bang.name} for “$rest”",
                    subtitle = "!" + raw.drop(1).substringBefore(' ').lowercase(),
                    action = SearchAction.WebUrl(url),
                    lexicalOverride = 1f,
                    pinned = true,
                    badge = "bang"
                )
            )
        }
        // partial: list bangs that start with what was typed
        val typed = raw.drop(1).lowercase()
        if (typed.contains(' ')) return emptyList()
        return Bangs.all.entries
            .filter { it.key.startsWith(typed) }
            .sortedBy { it.key.length }
            .take(5)
            .map { (key, bang) ->
                Candidate(
                    id = "bang:$key",
                    type = ResultType.BANG,
                    title = bang.name,
                    subtitle = "Type !$key and a search",
                    action = SearchAction.WebUrl(Bangs.url(bang, "")),
                    lexicalOverride = 0.9f
                )
            }
    }
}

// =============================================================================================
// Tier 2: database, vectors and network. Debounced, run in the background, merged in as they land.
// =============================================================================================

/** Contacts, files, screenshots and calendar events from the Room full-text index (plus typo-tolerant contact names). */
class IndexedContentProvider(
    private val items: ItemDao,
    private val prefs: SearchPrefs
) : SearchProvider {
    override val id = "indexed"
    override val tier = SearchTier.ASYNC
    override val debounceMs = 70L

    @Volatile private var contactCache: List<IndexedItem>? = null

    /** called by the indexer when contacts changed */
    fun invalidate() { contactCache = null }

    override suspend fun search(query: ParsedQuery): List<Candidate> {
        if (query.isEmpty || query.raw.startsWith("!")) return emptyList()
        val out = LinkedHashMap<String, Candidate>()

        // 1. contacts: scored in memory, so "jhon" still finds "John"
        if (prefs.contacts && query.text.length >= 2) {
            val contacts = contactCache ?: items.byType("contact").also { contactCache = it }
            for (c in contacts) {
                val lex = TextMatcher.score(query.raw, c.title, c.aliases.split('|').filter { it.isNotBlank() })
                if (lex < ResultRanker.LEXICAL_MIN) continue
                out[c.itemKey] = toCandidate(c, lex)
            }
        }

        // 2. full-text search over names, notes, document text, OCR text
        val match = ftsMatch(query)
        if (match != null) {
            val hits = try { items.search(match, 40) } catch (_: Exception) { emptyList() }
            for (h in hits) {
                if (!allowed(h)) continue
                val titleScore = TextMatcher.score(query.raw, h.title, h.aliases.split('|').filter { it.isNotBlank() })
                val lex = maxOf(titleScore, 0.5f)
                val prev = out[h.itemKey]
                if (prev == null || (prev.lexicalOverride ?: 0f) < lex) out[h.itemKey] = toCandidate(h, lex)
            }
        }
        return out.values.filter { allowed(it.type) }
    }

    private fun allowed(i: IndexedItem) = when (i.type) {
        "contact" -> prefs.contacts
        "event" -> prefs.calendar
        "photo" -> prefs.photos
        else -> prefs.files
    }

    private fun allowed(t: ResultType) = when (t) {
        ResultType.CONTACT -> prefs.contacts
        ResultType.EVENT -> prefs.calendar
        ResultType.PHOTO -> prefs.photos
        else -> prefs.files
    }

    private fun ftsMatch(query: ParsedQuery): String? {
        val parts = query.tokens.map { t -> t.filter { it.isLetterOrDigit() } }.filter { it.isNotEmpty() }.take(6)
        if (parts.isEmpty()) return null
        if (parts.size == 1 && parts[0].length < 2) return null
        return parts.joinToString(" ") { "$it*" }
    }

    companion object {
        private fun photoSubtitle(i: IndexedItem): String =
            i.body.split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(3).joinToString(" \u00B7 ").ifBlank { "Photo" }

        fun toCandidate(i: IndexedItem, lex: Float, semantic: Float = 0f): Candidate {
            val type = when (i.type) {
                "contact" -> ResultType.CONTACT
                "event" -> ResultType.EVENT
                "photo" -> ResultType.PHOTO
                "screenshot" -> ResultType.SCREENSHOT
                else -> ResultType.FILE
            }
            val action = SearchAction.OpenUri(i.uri, i.mime.ifBlank { null })
            return Candidate(
                id = i.itemKey,
                type = type,
                title = i.title,
                subtitle = if (i.type == "photo") photoSubtitle(i) else i.subtitle,
                action = action,
                aliases = i.aliases.split('|').filter { it.isNotBlank() },
                lexicalOverride = if (lex > 0f) lex else null,
                semantic = semantic,
                extra = i.extra.ifBlank { null }
            )
        }
    }
}

/** Meaning-based search: embeds the query and finds the nearest vectors. Only for longer / natural-language queries. */
class SemanticProvider(
    private val indexer: SemanticIndexer,
    private val items: ItemDao,
    private val appIndex: AppIndex,
    private val prefs: SearchPrefs
) : SearchProvider {
    override val id = "semantic"
    override val tier = SearchTier.ASYNC
    override val debounceMs = 160L

    override suspend fun search(query: ParsedQuery): List<Candidate> {
        if (!prefs.semantic || !indexer.ready) return emptyList()
        if (query.raw.startsWith("!")) return emptyList()
        // single short words are handled well by keyword matching
        if (query.tokens.size < 2 && query.text.length < 5) return emptyList()
        val hits = indexer.similar(query.raw, 24)
        if (hits.isEmpty()) return emptyList()

        val out = ArrayList<Candidate>(hits.size)
        val scoreByKey = hits.toMap()
        val apps = appIndex.apps.associateBy { "app:${it.appKey}" }
        val otherKeys = ArrayList<String>()
        for ((key, score) in hits) {
            val app = apps[key]
            if (app != null) {
                out.add(
                    Candidate(
                        id = key, type = ResultType.APP, title = app.label, subtitle = app.category,
                        action = SearchAction.LaunchApp(app.appKey), semantic = score
                    )
                )
            } else if (!key.startsWith("app:")) {
                otherKeys.add(key)
            }
        }
        if (otherKeys.isNotEmpty()) {
            for (item in items.byKeys(otherKeys)) {
                val ok = when (item.type) {
                    "contact" -> prefs.contacts
                    "event" -> prefs.calendar
                    "photo" -> prefs.photos
                    else -> prefs.files
                }
                if (!ok) continue
                out.add(IndexedContentProvider.toCandidate(item, 0f, scoreByKey[item.itemKey] ?: 0f))
            }
        }
        return out
    }
}

/** Optional live suggestions (sends the typed text to Google, so it is off unless the user turns it on). */
class WebSuggestionProvider(private val prefs: SearchPrefs) : SearchProvider {
    override val id = "web"
    override val tier = SearchTier.ASYNC
    override val debounceMs = 380L

    @Volatile private var lastQuery = ""
    @Volatile private var lastResult: List<String> = emptyList()

    override suspend fun search(query: ParsedQuery): List<Candidate> {
        if (!prefs.webSuggestions) return emptyList()
        val raw = query.raw
        if (raw.length < 3 || raw.startsWith("!")) return emptyList()
        if (MathEvaluator.evaluate(raw) != null) return emptyList()
        val suggestions = if (raw == lastQuery) lastResult else fetch(raw).also { lastQuery = raw; lastResult = it }
        return suggestions.take(5).mapIndexed { i, s ->
            Candidate(
                id = "web:$s",
                type = ResultType.WEB,
                title = s,
                subtitle = "Search the web",
                action = SearchAction.WebUrl("https://www.google.com/search?q=" + URLEncoder.encode(s, "UTF-8")),
                lexicalOverride = 0.6f - i * 0.02f
            )
        }
    }

    private suspend fun fetch(q: String): List<String> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://suggestqueries.google.com/complete/search?client=firefox&q=" + URLEncoder.encode(q, "UTF-8"))
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 2000
                readTimeout = 2000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) return@withContext emptyList()
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONArray(text).optJSONArray(1) ?: return@withContext emptyList()
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() && !it.equals(q, true) }
        } catch (_: Exception) {
            emptyList()
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }
}

/**
 * Photos by what is in them and when they were taken: "dog", "beach photos", "pictures from last week", "pizza november".
 * Words the labeler wrote are matched by full-text search; one-word queries also try related words ("puppy" finds "dog").
 */
class PhotoProvider(private val items: ItemDao, private val prefs: SearchPrefs) : SearchProvider {
    override val id = "photos"
    override val tier = SearchTier.ASYNC
    override val debounceMs = 90L

    private val fillers = setOf(
        "photo", "photos", "picture", "pictures", "pic", "pics", "image", "images", "of", "from", "in", "the", "a", "an",
        "my", "with", "taken", "at", "on", "during", "show", "me", "find", "all", "pictures", "snaps", "shots"
    )
    private val intentWords = setOf("photo", "photos", "picture", "pictures", "pic", "pics", "image", "images", "selfie", "selfies")

    override suspend fun search(query: ParsedQuery): List<Candidate> {
        if (!prefs.photos || query.isEmpty || query.raw.startsWith("!")) return emptyList()
        val time = TimeQuery.parse(query.tokens)
        val intent = query.tokens.any { it in intentWords }
        val terms = query.tokens.filter { it !in fillers && (time == null || it !in time.words) }
        val from = time?.fromSec ?: 0L
        val to = time?.toSec ?: Long.MAX_VALUE / 4

        val found: List<IndexedItem> = if (terms.isEmpty()) {
            if (time == null && !intent) return emptyList()
            items.photosBetween(from, to, 60)
        } else {
            val match = matchFor(terms) ?: return emptyList()
            try { items.searchPhotos(match, from, to, 60) } catch (_: Exception) { emptyList() }
        }
        return found.mapIndexed { i, p ->
            IndexedContentProvider.toCandidate(p, (0.74f - i * 0.004f).coerceAtLeast(0.5f))
        }
    }

    private fun matchFor(terms: List<String>): String? {
        val clean = terms.map { t -> t.filter { it.isLetterOrDigit() } }.filter { it.length >= 2 }.take(5)
        if (clean.isEmpty()) return null
        if (clean.size == 1) {
            val w = clean[0]
            val related = SemanticLexicon.related(w).filter { r -> r.all { it.isLetter() } && r.length >= 3 }.take(4)
            return (listOf(w) + related).joinToString(" OR ") { "$it*" }
        }
        return clean.joinToString(" ") { "$it*" }
    }
}
