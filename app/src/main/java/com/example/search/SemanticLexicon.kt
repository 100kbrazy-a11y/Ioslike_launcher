package com.example.search

/**
 * Concept groups: words that mean about the same thing. They give the built-in embedder a sense of meaning when no neural
 * model is available, and they describe apps ("app to edit videos") that have no description of their own.
 */
object SemanticLexicon {
    private val groups: List<List<String>> = listOf(
        listOf("photo", "photos", "picture", "pictures", "image", "images", "pic", "pics", "gallery", "camera", "snapshot", "screenshot", "screenshots"),
        listOf("video", "videos", "movie", "movies", "film", "clip", "clips", "editor", "edit", "editing", "capcut", "reel", "footage"),
        listOf("music", "song", "songs", "audio", "playlist", "album", "listen", "podcast", "radio", "spotify", "player", "tune"),
        listOf("wifi", "internet", "network", "wireless", "connection", "online", "router", "hotspot", "web"),
        listOf("password", "passcode", "login", "credentials", "secret", "pin", "security", "lock", "authenticator", "vault"),
        listOf("flight", "plane", "airline", "boarding", "ticket", "trip", "travel", "airport", "booking", "reservation", "hotel", "confirmation"),
        listOf("map", "maps", "navigation", "directions", "gps", "route", "location", "drive", "navigate", "traffic", "place"),
        listOf("message", "messages", "chat", "text", "sms", "messenger", "whatsapp", "telegram", "signal", "dm", "conversation"),
        listOf("mail", "email", "gmail", "inbox", "outlook", "letter", "message"),
        listOf("call", "phone", "dial", "contact", "contacts", "number", "voicemail", "dialer"),
        listOf("calendar", "event", "events", "schedule", "meeting", "appointment", "agenda", "reminder", "date", "planner"),
        listOf("note", "notes", "memo", "notepad", "write", "writing", "journal", "keep", "docs", "document", "documents", "text"),
        listOf("pdf", "document", "documents", "file", "files", "paper", "report", "invoice", "receipt", "scan", "scanner", "form"),
        listOf("money", "bank", "banking", "pay", "payment", "wallet", "card", "finance", "budget", "invest", "stock", "crypto", "cash", "paypal", "venmo"),
        listOf("shop", "shopping", "buy", "store", "order", "amazon", "cart", "deal", "market", "purchase"),
        listOf("food", "restaurant", "eat", "delivery", "recipe", "cook", "cooking", "meal", "dinner", "lunch", "takeout", "doordash", "ubereats"),
        listOf("game", "games", "gaming", "play", "puzzle", "arcade", "fun", "level", "multiplayer"),
        listOf("browser", "chrome", "firefox", "safari", "brave", "surf", "website", "websites", "web"),
        listOf("social", "feed", "follow", "instagram", "facebook", "twitter", "tiktok", "snapchat", "reddit", "post", "share"),
        listOf("health", "fitness", "workout", "exercise", "run", "running", "steps", "gym", "yoga", "sleep", "heart", "calories", "diet"),
        listOf("weather", "forecast", "rain", "temperature", "climate", "sun", "storm", "snow"),
        listOf("clock", "alarm", "timer", "stopwatch", "time", "wake", "countdown"),
        listOf("calculator", "calculate", "math", "convert", "converter", "numbers", "sum"),
        listOf("news", "headlines", "article", "articles", "magazine", "read", "reading", "blog"),
        listOf("book", "books", "ebook", "kindle", "library", "novel", "audiobook"),
        listOf("learn", "learning", "study", "course", "lesson", "education", "language", "duolingo", "school", "class", "tutorial"),
        listOf("draw", "drawing", "sketch", "paint", "design", "art", "canvas", "illustration", "creative"),
        listOf("vpn", "proxy", "private", "tunnel", "anonymous"),
        listOf("setting", "settings", "preferences", "options", "configure", "configuration", "customize"),
        listOf("backup", "cloud", "sync", "drive", "dropbox", "storage", "upload", "onedrive"),
        listOf("taxi", "ride", "uber", "lyft", "cab", "transport", "bus", "train", "metro", "transit"),
        listOf("tv", "stream", "streaming", "netflix", "watch", "show", "series", "episode", "disney", "hulu", "youtube", "cinema"),
        listOf("code", "coding", "developer", "programming", "terminal", "git", "github", "script", "ide"),
        listOf("translate", "translation", "dictionary", "language", "interpreter"),
        listOf("battery", "charge", "charging", "power", "energy")
    )

    private val wordToGroups: Map<String, List<Int>> by lazy {
        val m = HashMap<String, MutableList<Int>>()
        groups.forEachIndexed { i, g -> g.forEach { w -> m.getOrPut(w) { ArrayList() }.add(i) } }
        m
    }

    /** All words that share a concept with [word] (excluding itself). */
    fun related(word: String): List<String> {
        val ids = wordToGroups[word] ?: return emptyList()
        val out = LinkedHashSet<String>()
        for (i in ids) out.addAll(groups[i])
        out.remove(word)
        return out.toList()
    }

    fun conceptIds(word: String): List<Int> = wordToGroups[word] ?: emptyList()

    /** Keyword rules for apps: if the label or package contains the key, the app is described with these words. */
    private val appRules: List<Pair<Regex, String>> = listOf(
        Regex("camera|cam\\b") to "camera photo picture video",
        Regex("photo|gallery|picture|image") to "photo picture image gallery album",
        Regex("video|movie|film|capcut|vlc|reel|clip|editor") to "video movie film edit editor clip",
        Regex("music|spotify|song|audio|podcast|radio|player|deezer|tidal") to "music song audio playlist listen",
        Regex("map|waze|navi|gps|transit") to "map navigation directions gps route",
        Regex("mail|gmail|outlook|proton") to "email mail inbox message",
        Regex("messag|chat|whatsapp|telegram|signal|messenger|sms|discord|slack") to "chat message text conversation",
        Regex("phone|dialer|contact|call") to "phone call dial contact number",
        Regex("calendar|agenda|planner") to "calendar schedule event meeting appointment reminder",
        Regex("note|keep|memo|notion|evernote|journal|docs|write") to "note notes memo write document journal",
        Regex("pdf|scan|office|word|excel|sheet|slides|reader") to "pdf document file scan paper report",
        Regex("bank|pay|wallet|finance|money|card|cash|venmo|paypal|revolut|invest|stock|crypto|coin") to "money bank payment wallet finance budget",
        Regex("shop|amazon|ebay|store|market|temu|etsy|aliexpress") to "shop shopping buy store order",
        Regex("food|eat|deliver|recipe|cook|restaurant|doordash|ubereats|grub|pizza") to "food restaurant delivery eat recipe cook",
        Regex("game|puzzle|chess|craft|clash|arcade|play") to "game play gaming puzzle fun",
        Regex("chrome|firefox|browser|brave|opera|edge|duck") to "browser web internet website surf",
        Regex("insta|facebook|twitter|tiktok|snap|reddit|social|threads|mastodon|linkedin|pinterest") to "social feed post follow share",
        Regex("fit|health|run|strava|workout|gym|yoga|sleep|step|heart|diet|calor") to "health fitness workout exercise running sleep",
        Regex("weather|forecast|rain|storm") to "weather forecast rain temperature",
        Regex("clock|alarm|timer|stopwatch") to "clock alarm timer stopwatch time",
        Regex("calc") to "calculator math numbers calculate",
        Regex("news|read|magazine|flipboard|feed") to "news headlines articles reading",
        Regex("book|kindle|audible|library|novel|wattpad") to "book ebook reading library audiobook",
        Regex("learn|duolingo|course|study|school|class|edu|khan|quiz") to "learn study course lesson language education",
        Regex("draw|sketch|paint|canvas|design|art|figma|procreate|illustr") to "draw sketch paint design art creative",
        Regex("vpn|proton|nord|express|tunnel|proxy") to "vpn private secure network proxy",
        Regex("setting|config|tweak") to "settings preferences options configure",
        Regex("drive|dropbox|cloud|sync|backup|onedrive|mega|storage") to "cloud storage backup sync files drive upload",
        Regex("uber|lyft|taxi|cab|ride|bolt|grab|transit|train|bus|metro|flight|airline|air|booking|hotel|trip|travel|expedia|airbnb") to "travel trip flight hotel booking ride transport",
        Regex("netflix|tv|stream|hulu|disney|prime|youtube|twitch|plex|cinema|movie|watch") to "tv watch stream show series video movie",
        Regex("code|termux|github|git|dev|ide|terminal|script|python") to "code developer programming terminal git",
        Regex("translat|dictionary|lingo") to "translate translation dictionary language",
        Regex("password|auth|vault|bitwarden|keepass|1password|lastpass|2fa|otp") to "password security login authenticator vault pin",
        Regex("file|manager|explorer|files") to "files folders documents storage manager",
        Regex("launcher|home") to "home screen launcher wallpaper"
    )

    /** Words that describe what an app does, derived from its label, package and category. */
    fun describeApp(label: String, packageName: String, category: String): String {
        val hay = (label + " " + packageName).lowercase()
        val sb = StringBuilder(category.lowercase())
        for ((rx, words) in appRules) {
            if (rx.containsMatchIn(hay)) sb.append(' ').append(words)
        }
        return sb.toString()
    }
}
