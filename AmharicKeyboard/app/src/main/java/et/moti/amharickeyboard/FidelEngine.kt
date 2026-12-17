package et.moti.amharickeyboard

/** Replace [deleteBefore] chars before the cursor, then insert [insert]. */
data class Edit(val deleteBefore: Int, val insert: String)

/**
 * Phonetic Latin -> Ge'ez (fidel) composer. Pure Kotlin, no Android classes.
 *
 * Typing a consonant shows its 6th-order form (s -> ስ). A following vowel
 * replaces it with the right order (s,e -> ሰ). Typing "selam" gives ሰላም.
 *
 * Vowels: e=1st (ä), u=2nd, i=3rd, a=4th, E=5th, o=7th.
 * Digraphs: sh ch ts zh ny kh. Apostrophe ends the current syllable.
 * A vowel with no consonant before it gives the standalone letter:
 * a=አ e=እ u=ኡ i=ኢ o=ኦ E=ኤ A=ኣ.
 */
class FidelEngine {

    /** Roman key whose 6th-order form is on screen, or null. */
    var pendingKey: String? = null
        private set

    /** The character currently on screen for [pendingKey], or null. */
    val pendingChar: String?
        get() = pendingKey?.let { sixth(it) }

    fun reset() { pendingKey = null }

    fun input(c: Char): Edit {
        if (c in VOWEL_ORDER) return vowel(c)
        if (c == '\'') {
            val had = pendingKey != null
            pendingKey = null
            return if (had) Edit(0, "") else Edit(0, "'")
        }
        if (c.isLetter() && c.code < 128) return consonant(c)
        pendingKey = null
        return Edit(0, c.toString())
    }

    private fun vowel(v: Char): Edit {
        val key = pendingKey
        pendingKey = null
        if (key != null) {
            val order = VOWEL_ORDER.getValue(v)
            return Edit(1, String(Character.toChars(BASES.getValue(key) + order)))
        }
        return Edit(0, STANDALONE.getValue(v).toString())
    }

    private fun consonant(c: Char): Edit {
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
            'a' to 'አ', 'u' to 'ኡ', 'i' to 'ኢ', 'A' to 'ኣ',
            'E' to 'ኤ', 'e' to 'እ', 'o' to 'ኦ'
        )

        /** First-order code point of each consonant row (U+1200 block). */
        val BASES: Map<String, Int> = mapOf(
            "h" to 0x1200, "l" to 0x1208, "H" to 0x1210, "m" to 0x1218,
            "r" to 0x1228, "s" to 0x1230, "sh" to 0x1238, "q" to 0x1240,
            "b" to 0x1260, "v" to 0x1268, "t" to 0x1270, "ch" to 0x1278, "c" to 0x1278,
            "n" to 0x1290, "ny" to 0x1298, "k" to 0x12A8, "kh" to 0x12B8,
            "w" to 0x12C8, "z" to 0x12D8, "zh" to 0x12E0, "y" to 0x12E8,
            "d" to 0x12F0, "j" to 0x1300, "g" to 0x1308, "T" to 0x1320,
            "C" to 0x1328, "P" to 0x1330, "S" to 0x1338, "ts" to 0x1340,
            "f" to 0x1348, "p" to 0x1350
        )
    }
}
