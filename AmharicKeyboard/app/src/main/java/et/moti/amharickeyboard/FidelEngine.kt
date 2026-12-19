package et.moti.amharickeyboard

/** Replace [deleteBefore] chars before the cursor, then insert [insert]. */
data class Edit(val deleteBefore: Int, val insert: String)

/**
 * Phonetic Latin -> Ge'ez (fidel) composer. Pure Kotlin, no Android classes.
 *
 * Follows the same method as the Microsoft Amharic IME and the Keyman (GFF)
 * Amharic keyboard: a consonant shows its 6th-order form (s -> ስ), and the
 * vowel that follows picks the order (s,e -> ሰ). "selam" gives ሰላም.
 *
 * Vowels: e=1st (ä), u=2nd, i=3rd, a=4th, ie or E=5th, o=7th, none=6th.
 * Digraphs: sh ch ts zh ny kh, and ss=ሠ hh=ኀ.
 * Labialized: consonant + u + a, so mua=ሟ, gua=ጓ, qua=ቋ.
 * Apostrophe ends the current syllable.
 * A vowel with no consonant before it gives the standalone letter:
 * a=አ e=እ u=ኡ i=ኢ o=ኦ ie=ኤ A=ኣ.
 */
class FidelEngine {

    private class Syl(val key: String, val order: Int, val ch: String)

    /** Roman key whose 6th-order form is on screen, or null. */
    var pendingKey: String? = null
        private set

    /** Last composed syllable still open for "ie" and labialized follow-ups. */
    private var last: Syl? = null

    /** The character currently on screen for [pendingKey], or null. */
    val pendingChar: String?
        get() = pendingKey?.let { sixth(it) }

    /** The character on screen for the last syllable, or null. */
    val lastChar: String?
        get() = last?.ch

    fun reset() {
        pendingKey = null
        last = null
    }

    /**
     * Backspace inside a syllable: ሰ -> ስ -> nothing, and a lone vowel is deleted.
     * Returns null when there is nothing to step back, so the editor deletes normally.
     */
    fun backspace(): Edit? {
        if (pendingKey != null) {
            pendingKey = null
            return Edit(1, "")
        }
        val l = last
        if (l != null) {
            last = null
            if (l.key.isNotEmpty()) {
                pendingKey = l.key
                return Edit(1, sixth(l.key))
            }
            return Edit(1, "")
        }
        return null
    }

    fun input(c: Char): Edit {
        if (c in VOWEL_ORDER) return vowel(c)
        if (c == '\'') {
            val had = pendingKey != null
            reset()
            return if (had) Edit(0, "") else Edit(0, "'")
        }
        if (c.isLetter() && c.code < 128) return consonant(c)
        reset()
        return Edit(0, c.toString())
    }

    private fun vowel(v: Char): Edit {
        val order = VOWEL_ORDER.getValue(v)
        val key = pendingKey
        if (key != null) {
            pendingKey = null
            val ch = String(Character.toChars(BASES.getValue(key) + order))
            last = Syl(key, order, ch)
            return Edit(1, ch)
        }
        val prev = last
        if (prev != null) {
            // "ie" gives the 5th order: bi + e -> ቤ, and a lone i + e -> ኤ.
            if (v == 'e' && prev.order == 2) {
                val ch = if (prev.key.isEmpty()) "\u12A4"
                else String(Character.toChars(BASES.getValue(prev.key) + 4))
                last = Syl(prev.key, 4, ch)
                return Edit(1, ch)
            }
            // Labialized: mu + a -> ሟ.
            if (prev.order == 1 && prev.key.isNotEmpty()) {
                val lab = labialized(prev.key, v)
                if (lab != null) {
                    last = null
                    return Edit(1, lab)
                }
            }
        }
        val ch = STANDALONE.getValue(v).toString()
        last = Syl("", order, ch)
        return Edit(0, ch)
    }

    private fun labialized(key: String, v: Char): String? {
        val special = LAB_ROWS[key]
        if (special != null) {
            val off = when (v) {
                'e' -> 0
                'i' -> 2
                'a', 'A' -> 3
                'E' -> 4
                else -> return null
            }
            return String(Character.toChars(special + off))
        }
        if ((v == 'a' || v == 'A') && key !in NO_LAB) {
            val cp = BASES.getValue(key) + 7
            if (Character.getType(cp) != Character.UNASSIGNED.toInt()) {
                return String(Character.toChars(cp))
            }
        }
        return null
    }

    private fun consonant(c: Char): Edit {
        last = null
        val prev = pendingKey
        if (prev != null && prev.length == 1) {
            val di = prev + c.lowercaseChar()
            if (di in BASES) {
                pendingKey = di
                return Edit(1, sixth(di))
            }
        }
        val key = when {
            c.toString() in BASES -> c.toString()
            c.lowercaseChar().toString() in BASES -> c.lowercaseChar().toString()
            else -> null
        }
        if (key == null) {
            pendingKey = null
            return Edit(0, c.toString())
        }
        pendingKey = key
        return Edit(0, sixth(key))
    }

    private fun sixth(key: String): String =
        String(Character.toChars(BASES.getValue(key) + 5))

    companion object {
        /** Order offsets inside one Ethiopic row. */
        val VOWEL_ORDER: Map<Char, Int> = mapOf(
            'e' to 0, 'u' to 1, 'i' to 2, 'a' to 3, 'E' to 4, 'o' to 6, 'A' to 3
        )

        val STANDALONE: Map<Char, Char> = mapOf(
            'a' to '\u12A0', 'u' to '\u12A1', 'i' to '\u12A2', 'A' to '\u12A3',
            'E' to '\u12A4', 'e' to '\u12A5', 'o' to '\u12A6'
        )

        /** First-order code point of each consonant row (U+1200 block). */
        val BASES: Map<String, Int> = mapOf(
            "h" to 0x1200, "l" to 0x1208, "H" to 0x1210, "m" to 0x1218,
            "ss" to 0x1220, "r" to 0x1228, "s" to 0x1230, "sh" to 0x1238,
            "q" to 0x1240, "b" to 0x1260, "v" to 0x1268, "t" to 0x1270,
            "ch" to 0x1278, "c" to 0x1278, "hh" to 0x1280, "n" to 0x1290,
            "ny" to 0x1298, "k" to 0x12A8, "kh" to 0x12B8, "w" to 0x12C8,
            "z" to 0x12D8, "zh" to 0x12E0, "y" to 0x12E8, "d" to 0x12F0,
            "j" to 0x1300, "g" to 0x1308, "T" to 0x1320, "C" to 0x1328,
            "P" to 0x1330, "S" to 0x1338, "ts" to 0x1340, "f" to 0x1348,
            "p" to 0x1350
        )

        /** Rows holding the labialized ቈ ቊ ቋ ቌ forms of q, k, g, h. */
        private val LAB_ROWS: Map<String, Int> = mapOf(
            "q" to 0x1248, "k" to 0x12B0, "g" to 0x1310, "h" to 0x1288
        )

        /** Rows whose 8th cell is not a plain "wa" letter. */
        private val NO_LAB: Set<String> = setOf("h", "H", "hh", "w", "y", "ts", "kh")
    }
}
