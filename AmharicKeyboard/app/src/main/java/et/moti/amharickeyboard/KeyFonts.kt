package et.moti.amharickeyboard

import android.content.Context
import android.graphics.Typeface

/** Every Amharic font in one list. Noto Ethiopic and Abyssinica SIL are bundled in the app (SIL Open Font License). */
object KeyFonts {
    val names = listOf(
        "Phone default",
        "Noto Sans Ethiopic",
        "Noto Sans Ethiopic Bold",
        "Noto Serif Ethiopic",
        "Noto Serif Ethiopic Bold",
        "Abyssinica SIL"
    )
    private val files = listOf(
        null,
        "NotoSansEthiopic-Regular.ttf",
        "NotoSansEthiopic-Bold.ttf",
        "NotoSerifEthiopic-Regular.ttf",
        "NotoSerifEthiopic-Bold.ttf",
        "AbyssinicaSIL-Regular.ttf"
    )
    private val cache = HashMap<Int, Typeface>()

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun selected(ctx: Context): Int = try {
        prefs(ctx).getInt("font", 0).coerceIn(0, files.size - 1)
    } catch (e: Exception) {
        0
    }

    fun select(ctx: Context, id: Int) {
        try { prefs(ctx).edit().putInt("font", id).apply() } catch (e: Exception) { /* optional */ }
    }

    /** The font for [id], or null for the phone's own font. */
    fun typeface(ctx: Context, id: Int): Typeface? {
        val file = files.getOrNull(id) ?: return null
        cache[id]?.let { return it }
        return try {
            Typeface.createFromAsset(ctx.assets, "fonts/$file").also { cache[id] = it }
        } catch (e: Exception) {
            null
        }
    }
}
