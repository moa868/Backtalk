package off.kys.backtalk.util

/**
 * Deterministically scrambles message text into symbols, letters, and emojis for shoulder-surf
 * privacy ("Privacy Scramble" / 背后注意 mode).
 */
object PrivacyScrambler {
    private val symbols = listOf(
        "§", "¤", "¥", "∆", "Ω", "∑", "≈", "≠", "∞", "✦",
        "◈", "❖", "⌘", "⌬", "※", "♯", "¶", "†", "‡", "░",
        "▒", "▓", "╬", "Ψ", "Φ", "λ", "ξ", "¿", "¡", "‽",
        "⊗", "⊕", "⊘", "⊙", "⋆", "◊", "◌", "●", "▲", "▼"
    )

    private val letters = listOf(
        "a", "b", "c", "d", "e", "f", "g", "h", "j", "k",
        "m", "n", "p", "q", "r", "s", "t", "u", "v", "w",
        "x", "y", "z", "A", "B", "D", "E", "F", "G", "H",
        "K", "M", "N", "P", "Q", "R", "S", "T", "W", "X",
        "Y", "Z", "α", "β", "γ", "δ", "ε", "ζ", "η", "θ",
        "κ", "μ", "π", "ρ", "σ", "τ", "φ", "χ", "ψ", "ω",
        "Ж", "Д", "Ф", "Я", "Æ", "Ø", "Þ", "ß"
    )

    private val emojis = listOf(
        "🌀", "🎭", "🔮", "🧩", "🎲", "🛸", "🌙", "✨", "⚡", "🔥",
        "💧", "🍀", "🌵", "🍄", "🦋", "🐙", "🦊", "🦉", "🪐", "☄️",
        "🗝️", "🔒", "📎", "🎈", "🎵", "⚙️", "💎", "🧭", "🪶", "🫧"
    )

    fun scramble(text: String, seed: Long): String {
        if (text.isEmpty()) return text
        val result = StringBuilder(text.length * 2)
        var state = seed xor (text.length.toLong() * -0x61c8864680b583ebL)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            when {
                cp == '\n'.code || cp == '\r'.code || cp == '\t'.code -> {
                    result.appendCodePoint(cp)
                }
                Character.isWhitespace(cp) -> {
                    result.append(' ')
                }
                else -> {
                    state = nextState(state, i)
                    val bucket = ((state ushr 48) and 0x7FFF).toInt() % 10
                    val pick = ((state ushr 16) and 0x7FFFFFFF).toInt()
                    val token = when {
                        bucket < 4 -> symbols[pick % symbols.size]
                        bucket < 8 -> letters[pick % letters.size]
                        else -> emojis[pick % emojis.size]
                    }
                    result.append(token)
                }
            }
            i += charCount
        }
        return result.toString()
    }

    private fun nextState(state: Long, index: Int): Long {
        var z = state + -0x61c8864680b583ebL + index.toLong()
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }
}
