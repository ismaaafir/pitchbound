package online.vibeskill.pitchbound.core.json

/**
 * Minimal, dependency-free JSON reader/writer. The core module has no third-party
 * dependencies so its rules and save format can be tested on any JVM.
 *
 * Values: Map<String, Any?> (insertion ordered), List<Any?>, String, Long, Double, Boolean, null.
 */
object Json {
    fun parse(text: String): Any? {
        val p = Parser(text)
        p.skipWs()
        val v = p.value()
        p.skipWs()
        if (!p.atEnd()) throw JsonException("Trailing content at ${p.pos}")
        return v
    }

    fun parseObject(text: String): Map<String, Any?> =
        parse(text) as? Map<String, Any?> ?: throw JsonException("Expected JSON object")

    fun write(value: Any?): String = StringBuilder().also { writeTo(it, value) }.toString()

    private fun writeTo(sb: StringBuilder, v: Any?) {
        when (v) {
            null -> sb.append("null")
            is String -> writeString(sb, v)
            is Boolean -> sb.append(v)
            is Int, is Long, is Short, is Byte -> sb.append(v.toString())
            is Double -> {
                if (v.isNaN() || v.isInfinite()) throw JsonException("Non-finite number")
                if (v == Math.rint(v) && kotlin.math.abs(v) < 1e15) sb.append(v.toLong()).append(".0") else sb.append(v.toString())
            }
            is Float -> writeTo(sb, v.toDouble())
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, value) in v) {
                    if (!first) sb.append(',')
                    first = false
                    writeString(sb, k.toString())
                    sb.append(':')
                    writeTo(sb, value)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                for (item in v) {
                    if (!first) sb.append(',')
                    first = false
                    writeTo(sb, item)
                }
                sb.append(']')
            }
            else -> throw JsonException("Unsupported type ${v::class}")
        }
    }

    private fun writeString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c < ' ') sb.append(String.format("\\u%04x", c.code)) else sb.append(c)
            }
        }
        sb.append('"')
    }

    private class Parser(val s: String) {
        var pos = 0
        fun atEnd() = pos >= s.length
        fun skipWs() { while (pos < s.length && s[pos].isWhitespace()) pos++ }

        fun value(): Any? {
            if (atEnd()) throw JsonException("Unexpected end")
            return when (val c = s[pos]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> str()
                't' -> lit("true", true)
                'f' -> lit("false", false)
                'n' -> lit("null", null)
                else -> if (c == '-' || c.isDigit()) num() else throw JsonException("Unexpected '$c' at $pos")
            }
        }

        private fun lit(word: String, v: Any?): Any? {
            if (!s.startsWith(word, pos)) throw JsonException("Bad literal at $pos")
            pos += word.length
            return v
        }

        private fun obj(): Map<String, Any?> {
            pos++
            val m = LinkedHashMap<String, Any?>()
            skipWs()
            if (s.getOrNull(pos) == '}') { pos++; return m }
            while (true) {
                skipWs()
                if (s.getOrNull(pos) != '"') throw JsonException("Expected key at $pos")
                val k = str()
                skipWs()
                if (s.getOrNull(pos) != ':') throw JsonException("Expected ':' at $pos")
                pos++
                skipWs()
                m[k] = value()
                skipWs()
                when (s.getOrNull(pos)) {
                    ',' -> pos++
                    '}' -> { pos++; return m }
                    else -> throw JsonException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun arr(): List<Any?> {
            pos++
            val l = ArrayList<Any?>()
            skipWs()
            if (s.getOrNull(pos) == ']') { pos++; return l }
            while (true) {
                skipWs()
                l.add(value())
                skipWs()
                when (s.getOrNull(pos)) {
                    ',' -> pos++
                    ']' -> { pos++; return l }
                    else -> throw JsonException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun str(): String {
            pos++
            val sb = StringBuilder()
            while (true) {
                if (atEnd()) throw JsonException("Unterminated string")
                val c = s[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (atEnd()) throw JsonException("Bad escape")
                        when (val e = s[pos++]) {
                            '"' -> sb.append('"'); '\\' -> sb.append('\\'); '/' -> sb.append('/')
                            'b' -> sb.append('\b'); 'f' -> sb.append('\u000C'); 'n' -> sb.append('\n')
                            'r' -> sb.append('\r'); 't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > s.length) throw JsonException("Bad unicode escape")
                                sb.append(s.substring(pos, pos + 4).toInt(16).toChar()); pos += 4
                            }
                            else -> throw JsonException("Bad escape '$e'")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun num(): Any {
            val start = pos
            if (s[pos] == '-') pos++
            while (pos < s.length && s[pos].isDigit()) pos++
            var isDouble = false
            if (pos < s.length && s[pos] == '.') { isDouble = true; pos++; while (pos < s.length && s[pos].isDigit()) pos++ }
            if (pos < s.length && (s[pos] == 'e' || s[pos] == 'E')) {
                isDouble = true; pos++
                if (pos < s.length && (s[pos] == '+' || s[pos] == '-')) pos++
                while (pos < s.length && s[pos].isDigit()) pos++
            }
            val t = s.substring(start, pos)
            return if (isDouble) t.toDouble() else t.toLong()
        }
    }
}

class JsonException(msg: String) : RuntimeException(msg)

// ---- typed accessors -------------------------------------------------------

@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.obj(k: String): Map<String, Any?> = this[k] as? Map<String, Any?> ?: throw JsonException("Missing object '$k'")
@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.objOrNull(k: String): Map<String, Any?>? = this[k] as? Map<String, Any?>
@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.list(k: String): List<Any?> = this[k] as? List<Any?> ?: throw JsonException("Missing list '$k'")
@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.listOrEmpty(k: String): List<Any?> = this[k] as? List<Any?> ?: emptyList()
@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.objList(k: String): List<Map<String, Any?>> = listOrEmpty(k).map { it as Map<String, Any?> }
fun Map<String, Any?>.str(k: String): String = this[k] as? String ?: throw JsonException("Missing string '$k'")
fun Map<String, Any?>.strOrNull(k: String): String? = this[k] as? String
fun Map<String, Any?>.int(k: String): Int = (this[k] as? Number)?.toInt() ?: throw JsonException("Missing number '$k'")
fun Map<String, Any?>.intOr(k: String, d: Int): Int = (this[k] as? Number)?.toInt() ?: d
fun Map<String, Any?>.intOrNull(k: String): Int? = (this[k] as? Number)?.toInt()
fun Map<String, Any?>.long(k: String): Long = (this[k] as? Number)?.toLong() ?: throw JsonException("Missing number '$k'")
fun Map<String, Any?>.dbl(k: String): Double = (this[k] as? Number)?.toDouble() ?: throw JsonException("Missing number '$k'")
fun Map<String, Any?>.dblOr(k: String, d: Double): Double = (this[k] as? Number)?.toDouble() ?: d
fun Map<String, Any?>.dblOrNull(k: String): Double? = (this[k] as? Number)?.toDouble()
fun Map<String, Any?>.bool(k: String): Boolean = this[k] as? Boolean ?: throw JsonException("Missing bool '$k'")
fun Map<String, Any?>.boolOr(k: String, d: Boolean): Boolean = this[k] as? Boolean ?: d
fun Map<String, Any?>.strList(k: String): List<String> = listOrEmpty(k).map { it as String }
