package et.moti.amharickeyboard

import android.content.Context
import android.graphics.Typeface

/** Every Amharic font in one list: text fonts and display fonts, all bundled in the app (SIL Open Font License). */
object KeyFonts {
    /** Name, file in assets/fonts, and group. The position in this list is the saved choice, so only add at the end. */
    private val all = listOf(
        Triple("Phone default", null, "Text fonts"),
        Triple("Noto Sans Ethiopic", "NotoSansEthiopic-Regular.ttf", "Text fonts"),
        Triple("Noto Sans Ethiopic Bold", "NotoSansEthiopic-Bold.ttf", "Text fonts"),
        Triple("Noto Serif Ethiopic", "NotoSerifEthiopic-Regular.ttf", "Text fonts"),
        Triple("Noto Serif Ethiopic Bold", "NotoSerifEthiopic-Bold.ttf", "Text fonts"),
        Triple("Abyssinica SIL", "AbyssinicaSIL-Regular.ttf", "Text fonts"),
        Triple("Jiret", "EthiopiaJiret.ttf", "Display fonts"),
        Triple("Zelan", "EthiopicZelan.ttf", "Display fonts"),
        Triple("Hiwua", "EthiopicHiwua.ttf", "Display fonts"),
        Triple("Fantuwua", "EthiopicFantuwua.ttf", "Display fonts"),
        Triple("Yebse", "EthiopicYebse.ttf", "Display fonts"),
        Triple("WashRa SemiBold", "EthiopicWashRaSemiBold.ttf", "Display fonts"),
        Triple("WashRa Bold", "EthiopicWashRaBold.ttf", "Display fonts"),
        Triple("Wookianos", "EthiopicWookianos.ttf", "Display fonts"),
        Triple("Tint", "EthiopicTint.ttf", "Display fonts"),
        Triple("Yigezu Bisrat Gothic", "EthiopicYigezuBisratGothic.ttf", "Display fonts"),
        Triple("Yigezu Bisrat Goffer", "EthiopicYigezuBisratGoffer.ttf", "Display fonts")
    )
    val names: List<String> = all.map { it.first }
    val groups: List<String> = all.map { it.third }
    private val files: List<String?> = all.map { it.second }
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
