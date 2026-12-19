package online.vibeskill.pitchbound.core.i18n

import online.vibeskill.pitchbound.core.json.Json

/**
 * Tiny translation layer. Keys are the English text itself, so a missing entry simply shows English.
 * Templates use {0}, {1}… for values; game-data tokens like {club} pass through untouched.
 * Tables live in /pitchbound/i18n/<lang>.json (flat object). Supported: tr, pt, es, id (0.3.0); fr, it, de, vi (1.0.0).
 */
object Tr {
    val supported = setOf("tr", "pt", "es", "id", "fr", "it", "de", "vi", "ru")
    var lang: String = "en"; private set
    private var table: Map<String, String> = emptyMap()

    fun load(language: String) {
        val l = language.lowercase().take(2).let { if (it == "in") "id" else it } // old Android code for Indonesian
        if (l !in supported) { lang = "en"; table = emptyMap(); return }
        val text = Tr::class.java.getResourceAsStream("/pitchbound/i18n/$l.json")?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        if (text == null) { lang = "en"; table = emptyMap(); return }
        table = Json.parseObject(text).filterKeys { !it.startsWith("_") }.mapValues { it.value as String }
        lang = l
    }

    fun t(s: String): String = table[s] ?: s
    fun f(template: String, vararg args: Any?): String {
        var r = t(template)
        args.forEachIndexed { i, v -> r = r.replace("{$i}", v.toString()) }
        return r
    }
}

fun t(s: String): String = Tr.t(s)
fun f(template: String, vararg args: Any?): String = Tr.f(template, *args)
