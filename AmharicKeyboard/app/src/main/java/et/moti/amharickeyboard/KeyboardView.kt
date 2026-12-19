package et.moti.amharickeyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.ColorUtils

/** Callbacks from the keyboard to the IME service. */
interface KeyListener {
    fun onChar(c: Char)
    fun onText(s: String)
    fun onBackspace()
    fun onEnter()
    fun onSpace()
    fun onShift(on: Boolean)
    fun onEnglish(on: Boolean)
    /** [picker] true opens the keyboard picker, false switches to the next keyboard. */
    fun onSwitchKeyboard(picker: Boolean)
}

/**
 * Keyboard drawn in code.
 * - Phonetic Amharic QWERTY with the Ge'ez hint on each key
 * - English mode: plain Latin letters
 * - Number row: Arabic digits or Ge'ez numerals
 * - Fidel grid: every Ge'ez letter, tap to type
 */
class KeyboardView(context: Context, private val listener: KeyListener) : LinearLayout(context) {

    private val dark = (context.resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    private val bg = if (dark) Color.parseColor("#1B1D21") else Color.parseColor("#E4E6EA")
    private val keyBg = if (dark) Color.parseColor("#33373D") else Color.WHITE
    private val fnBg = if (dark) Color.parseColor("#262A2F") else Color.parseColor("#C9CDD3")
    private val fg = if (dark) Color.parseColor("#ECEEF1") else Color.parseColor("#1A1C20")
    private val hint = if (dark) Color.parseColor("#E0A458") else Color.parseColor("#8A5A12")
    private val activeBg = Color.parseColor("#2F6FEB")

    private val landscape = context.resources.configuration.orientation ==
        Configuration.ORIENTATION_LANDSCAPE
    private val rowDp = if (landscape) 40 else 62
    private val numRowDp = if (landscape) 34 else 52
    private val gridRowDp = if (landscape) 40 else 54
    private val bottomRowDp = if (landscape) 38 else 52
    private val letterSp = if (landscape) 19f else 24f
    private val cellSp = if (landscape) 18f else 24f
    private val fnSp = if (landscape) 18f else 22f

    private val handler = Handler(Looper.getMainLooper())
    private var preview: PopupWindow? = null
    private var userEnglish = false
    private var fontId = KeyFonts.selected(context)
    private var keyFont: Typeface? = KeyFonts.typeface(context, fontId)
    private val prefs by lazy { context.getSharedPreferences("emoji", Context.MODE_PRIVATE) }
    private val emojiPaint = Paint()
    private val glyphCache = HashMap<String, Boolean>()
    private val emojiTabs = listOf("\uD83D\uDD58") + EmojiData.categories.map { it.first }
    private val emojiCols = if (landscape) 12 else 8
    private val emojiRowDp = if (landscape) 36 else 46
    private val emojiTabDp = if (landscape) 30 else 40
    private val tabViews = mutableListOf<TextView>()
    private var searchMode = false
    private val query = StringBuilder()
    private val stripDp = if (landscape) 32 else 42
    private var shift = false
    private var english = false
    private var geezDigits = false
    private var panel = 0 // 0 letters, 1 fidel grid, 2 symbols, 3 emoji

    private val letterKeys = mutableListOf<Pair<TextView, Char>>()
    private val digitKeys = mutableListOf<Pair<TextView, Int>>()
    private lateinit var shiftKey: TextView
    private lateinit var modeKey: TextView
    private lateinit var gridKey: TextView
    private lateinit var numKey: TextView
    private lateinit var spaceKey: TextView
    private lateinit var letterPanel: LinearLayout
    private lateinit var gridPanel: ScrollView
    private lateinit var symPanel: ScrollView
    private lateinit var symKey: TextView
    private lateinit var emojiPanel: LinearLayout
    private lateinit var emojiGrid: LinearLayout
    private lateinit var emojiKey: TextView
    private lateinit var strip: LinearLayout
    private lateinit var stripLead: TextView
    private lateinit var stripResults: LinearLayout

    private val arabic = "1234567890"
    private val geez = "\u1369\u136A\u136B\u136C\u136D\u136E\u136F\u1370\u1371\u1372"

    init {
        orientation = VERTICAL
        setBackgroundColor(bg)
        val pad = dp(4)
        setPadding(pad, pad, pad, pad + dp(2))
        // On phones with an on-screen navigation bar, keep the bottom row clear of it.
        setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(pad, pad, pad, pad + dp(2) + insets.systemWindowInsetBottom)
            insets
        }

        addView(buildStrip())
        addNumberRow()

        val content = FrameLayout(context)
        content.layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(rowDp * 3))
        letterPanel = LinearLayout(context).apply { orientation = VERTICAL }
        letterPanel.addView(letterRow("qwertyuiop"))
        letterPanel.addView(letterRow("asdfghjkl", sideInset = 0.5f))
        val row3 = newRow(rowDp)
        shiftKey = fnKey("\u21E7", 1.5f) { setShift(!shift) }
        row3.addView(shiftKey)
        "zxcvbnm".forEach { row3.addView(letterKey(it)) }
        row3.addView(repeatKey("\u232B", 1.5f) { backspaceKey() })
        letterPanel.addView(row3)
        gridPanel = buildGrid()
        gridPanel.visibility = View.GONE
        symPanel = buildSymbols()
        symPanel.visibility = View.GONE
        content.addView(letterPanel)
        content.addView(gridPanel)
        emojiPanel = buildEmoji()
        emojiPanel.visibility = View.GONE
        content.addView(symPanel)
        content.addView(emojiPanel)
        addView(content)

        addView(buildBottomRow())
    }

    // ---------- number row ----------

    private fun addNumberRow() {
        val row = newRow(numRowDp)
        numKey = fnKey("\u1369", 1.3f) { geezDigits = !geezDigits; refreshDigits() }
        row.addView(numKey)
        for (i in 0 until 10) {
            val k = baseKey(1f, fnBg)
            k.textSize = if (landscape) 16f else 20f
            k.text = arabic[i].toString()
            k.setOnClickListener {
                listener.onText((if (geezDigits) geez[i] else arabic[i]).toString())
            }
            digitKeys += k to i
            row.addView(k)
        }
        addView(row)
    }

    private fun refreshDigits() {
        digitKeys.forEach { (k, i) -> k.text = (if (geezDigits) geez[i] else arabic[i]).toString() }
        numKey.text = if (geezDigits) "1" else "\u1369"
    }

    // ---------- letters ----------

    private fun letterRow(letters: String, sideInset: Float = 0f): LinearLayout {
        val row = newRow(rowDp)
        if (sideInset > 0) row.addView(spacer(sideInset))
        letters.forEach { row.addView(letterKey(it)) }
        if (sideInset > 0) row.addView(spacer(sideInset))
        return row
    }

    private fun letterKey(c: Char): TextView {
        val k = baseKey(1f, keyBg)
        k.textSize = letterSp
        render(k, c)
        k.setOnClickListener {
            if (searchMode) {
                query.append(c.lowercaseChar())
                updateSearch()
            } else {
                listener.onChar(if (shift) c.uppercaseChar() else c)
                if (shift) setShift(false)
            }
        }
        k.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    showPreview(v as TextView)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dismissPreview()
            }
            false
        }
        letterKeys += k to c
        return k
    }

    /** Latin letter, plus the Ge'ez letter it types in small amber text (Amharic mode only). */
    private fun render(k: TextView, c: Char) {
        val shown = if (shift) c.uppercaseChar() else c
        val sb = SpannableStringBuilder(shown.toString())
        if (!english && !searchMode) {
            val fidel = FidelEngine.BASES[shown.toString()]?.let { String(Character.toChars(it + 5)) }
                ?: FidelEngine.STANDALONE[shown]?.toString()
                ?: FidelEngine.BASES[c.toString()]?.let { String(Character.toChars(it + 5)) }
                ?: ""
            if (fidel.isNotEmpty()) {
                val start = sb.length
                sb.append("\n").append(fidel)
                sb.setSpan(RelativeSizeSpan(0.6f), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(ForegroundColorSpan(hint), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        k.text = sb
    }

    fun setShift(on: Boolean) {
        shift = on
        shiftKey.background = keyShape(if (on) activeBg else fnBg)
        shiftKey.setTextColor(if (on) Color.WHITE else fg)
        letterKeys.forEach { (k, c) -> render(k, c) }
        listener.onShift(on)
    }

    /** Called when a text field opens. Password, email and URL fields get English; number fields get digits. */
    fun configureFor(kind: Int) {
        setShift(false)
        when (kind) {
            FIELD_ENGLISH -> { showPanel(0); setEnglish(true) }
            FIELD_NUMERIC -> { showPanel(2); geezDigits = false; refreshDigits(); setEnglish(true) }
            else -> { showPanel(0); setEnglish(userEnglish) }
        }
    }

    private fun setEnglish(on: Boolean) {
        english = on
        modeKey.text = if (on) "\u12A0" else "EN"
        spaceKey.text = if (on) "English" else "\u12A0\u121B\u122D\u129B"
        letterKeys.forEach { (k, c) -> render(k, c) }
        updateStrip()
        listener.onEnglish(on)
    }

    // ---------- fidel grid ----------

    private fun buildGrid(): ScrollView {
        val scroll = ScrollView(context)
        scroll.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        val col = LinearLayout(context).apply { orientation = VERTICAL }

        // Row label: the Latin key that types this row's consonant.
        val labels = HashMap<Int, String>()
        for ((key, base) in FidelEngine.BASES) {
            val old = labels[base]
            if (old == null || key.length > old.length) labels[base] = key
        }

        // Vowel row first, then every consonant row in the Ethiopic block.
        val vowels = "\u12A0\u12A1\u12A2\u12A3\u12A4\u12A5\u12A6"
        col.addView(gridRow("", vowels.map { it.toString() }))
        var base = 0x1200
        while (base <= 0x1358) {
            val cells = (0 until 7).map { o ->
                val cp = base + o
                if (Character.getType(cp) == Character.UNASSIGNED.toInt()) "" else String(Character.toChars(cp))
            }
            if (cells.count { it.isNotEmpty() } >= 5 && base != 0x12A0) {
                col.addView(gridRow(labels[base] ?: "", cells))
            }
            base += 8
        }
        // Ge'ez punctuation.
        col.addView(gridRow("", listOf("\u1361", "\u1362", "\u1363", "\u1364", "\u1365", "\u1366", "\u1367")))
        scroll.addView(col)
        return scroll
    }

    private fun gridRow(label: String, cells: List<String>): LinearLayout {
        val row = newRow(gridRowDp)
        val lab = TextView(context).apply {
            gravity = Gravity.CENTER
            text = label
            textSize = 13f
            setTextColor(this@KeyboardView.hint)
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 0.6f)
        }
        row.addView(lab)
        cells.forEach { ch ->
            val k = baseKey(1f, if (ch.isEmpty()) bg else keyBg)
            k.textSize = cellSp
            k.text = ch
            if (ch.isNotEmpty()) k.setOnClickListener { listener.onText(ch) }
            row.addView(k)
        }
        return row
    }

    /** Picks up a font chosen in the app. Called each time a text field opens. */
    fun refreshFont() {
        val id = KeyFonts.selected(context)
        if (id == fontId) return
        fontId = id
        keyFont = KeyFonts.typeface(context, id)
        applyFont(this)
    }

    private fun applyFont(v: View) {
        if (v is TextView) v.typeface = keyFont
        if (v is ViewGroup) for (i in 0 until v.childCount) applyFont(v.getChildAt(i))
    }

    private fun showPanel(which: Int) {
        if (searchMode && which != 0) {
            searchMode = false
            query.clear()
            letterKeys.forEach { (k, c) -> render(k, c) }
        }
        panel = which
        letterPanel.visibility = if (which == 0) View.VISIBLE else View.GONE
        gridPanel.visibility = if (which == 1) View.VISIBLE else View.GONE
        symPanel.visibility = if (which == 2) View.VISIBLE else View.GONE
        emojiPanel.visibility = if (which == 3) View.VISIBLE else View.GONE
        emojiKey.text = if (which == 3) "ABC" else "\uD83D\uDE00"
        gridKey.text = if (which == 1) "ABC" else "\u134A\u12F0\u120D"
        symKey.text = if (which == 2) "ABC" else "?123"
        updateStrip()
    }

    // ---------- symbols: English and Ge'ez punctuation, symbols, numerals ----------

    private fun buildSymbols(): ScrollView {
        val scroll = ScrollView(context)
        scroll.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        val col = LinearLayout(context).apply { orientation = VERTICAL }
        val rows = listOf(
            "@#$%&*-+()",
            "!\"':;/?_=\\",
            "~`|^{}[]<>",
            "\u00A3\u20AC\u00A5\u00B0\u2022\u221A\u03C0\u00F7\u00D7\u00B6",
            "\u00A9\u00AE\u2122\u00A7\u00A2\u2190\u2192\u2191\u2193\u2026",
            "\u1361\u1362\u1363\u1364\u1365\u1366\u1367\u1368\u1360\u00AB",
            "\u1369\u136A\u136B\u136C\u136D\u136E\u136F\u1370\u1371\u1372",
            "\u1373\u1374\u1375\u1376\u1377\u1378\u1379\u137A\u137B\u137C"
        )
        rows.forEach { chars ->
            val row = newRow(gridRowDp)
            chars.forEach { ch ->
                val k = baseKey(1f, keyBg)
                k.textSize = cellSp - 2f
                k.text = ch.toString()
                k.setOnClickListener { listener.onText(ch.toString()) }
                row.addView(k)
            }
            col.addView(row)
        }
        scroll.addView(col)
        return scroll
    }

    // ---------- emoji suggestions and search ----------

    private fun buildStrip(): LinearLayout {
        strip = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(stripDp))
        }
        stripLead = TextView(context).apply {
            textSize = 15f
            setTextColor(this@KeyboardView.hint)
            gravity = Gravity.CENTER
            setPadding(dp(10), 0, dp(10), 0)
            visibility = View.GONE
            setOnClickListener { showPanel(3) }
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT)
        }
        stripResults = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
            addView(stripResults)
        }
        strip.addView(stripLead)
        strip.addView(scroll)
        return strip
    }

    /** The strip shows in English mode and while searching, only above the letter keys. */
    private fun updateStrip() {
        val show = (english || searchMode) && panel == 0
        strip.visibility = if (show) View.VISIBLE else View.GONE
        stripLead.visibility = if (searchMode) View.VISIBLE else View.GONE
        if (!show) return
        if (searchMode) updateSearch() else if (stripResults.childCount > 0 && !english) fillResults(emptyList())
    }

    private fun enterSearch() {
        showPanel(0)
        searchMode = true
        query.clear()
        letterKeys.forEach { (k, c) -> render(k, c) }
        updateStrip()
    }

    private fun updateSearch() {
        stripLead.text = "\u2715  " + query.toString()
        if (query.isBlank()) fillResults(emptyList(), "Type a word, for example love")
        else fillResults(EmojiKeywords.search(query.toString()), "No emoji for that word")
    }

    private fun backspaceKey() {
        if (searchMode) {
            if (query.isNotEmpty()) query.deleteCharAt(query.length - 1)
            updateSearch()
        } else {
            listener.onBackspace()
        }
    }

    /** Called by the service with the English word before the cursor. */
    fun showSuggestions(word: String) {
        if (searchMode) return
        fillResults(if (word.length >= 3) EmojiKeywords.search(word) else emptyList())
    }

    private fun fillResults(list: List<String>, emptyText: String = "") {
        stripResults.removeAllViews()
        val shown = list.filter { hasGlyph(it) }
        if (shown.isEmpty()) {
            if (emptyText.isNotEmpty()) {
                stripResults.addView(TextView(context).apply {
                    text = emptyText
                    textSize = 14f
                    setTextColor(this@KeyboardView.hint)
                    setPadding(dp(6), 0, dp(6), 0)
                })
            }
            return
        }
        shown.forEach { emoji ->
            stripResults.addView(TextView(context).apply {
                text = emoji
                textSize = 24f
                gravity = Gravity.CENTER
                setPadding(dp(10), 0, dp(10), 0)
                layoutParams = LinearLayout.LayoutParams(
                    LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT)
                setOnClickListener {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    listener.onText(emoji)
                    addRecent(emoji)
                    if (!searchMode) fillResults(emptyList())
                }
            })
        }
    }

    // ---------- emoji ----------

    private fun hasGlyph(e: String): Boolean = glyphCache.getOrPut(e) {
        try { emojiPaint.hasGlyph(e) } catch (x: Exception) { true }
    }

    private fun buildEmoji(): LinearLayout {
        val panelView = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val tabsScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(emojiTabDp))
        }
        val tabs = LinearLayout(context).apply { orientation = HORIZONTAL }
        tabs.addView(TextView(context).apply {
            text = "\uD83D\uDD0D"
            textSize = 20f
            gravity = Gravity.CENTER
            contentDescription = "Search emoji by word"
            setPadding(dp(14), 0, dp(14), 0)
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT)
            setOnClickListener { enterSearch() }
        })
        emojiTabs.forEachIndexed { i, icon ->
            val t = TextView(context).apply {
                text = icon
                textSize = 20f
                gravity = Gravity.CENTER
                setPadding(dp(12), 0, dp(12), 0)
                layoutParams = LinearLayout.LayoutParams(
                    LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT)
                setOnClickListener { selectEmojiTab(i) }
            }
            tabViews += t
            tabs.addView(t)
        }
        tabsScroll.addView(tabs)
        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        emojiGrid = LinearLayout(context).apply { orientation = VERTICAL }
        scroll.addView(emojiGrid)
        panelView.addView(tabsScroll)
        panelView.addView(scroll)
        selectEmojiTab(1)
        return panelView
    }

    private fun selectEmojiTab(i: Int) {
        tabViews.forEachIndexed { j, t -> t.background = if (j == i) roundRect(keyBg) else null }
        emojiGrid.removeAllViews()
        val source = if (i == 0) loadRecent() else EmojiData.categories[i - 1].second
        val list = source.filter { hasGlyph(it) }
        if (list.isEmpty()) {
            emojiGrid.addView(TextView(context).apply {
                text = "Emoji you use appear here"
                setTextColor(this@KeyboardView.hint)
                gravity = Gravity.CENTER
                setPadding(0, dp(24), 0, 0)
            })
            return
        }
        list.chunked(emojiCols).forEach { chunk ->
            val row = newRow(emojiRowDp)
            chunk.forEach { emoji ->
                val k = baseKey(1f, bg)
                k.textSize = if (landscape) 20f else 26f
                k.text = emoji
                k.setOnClickListener {
                    listener.onText(emoji)
                    addRecent(emoji)
                }
                row.addView(k)
            }
            repeat(emojiCols - chunk.size) { row.addView(spacer(1f)) }
            emojiGrid.addView(row)
        }
    }

    private fun loadRecent(): List<String> = try {
        (prefs.getString("recent", "") ?: "").split(" ").filter { it.isNotEmpty() }
    } catch (e: Exception) {
        emptyList()
    }

    private fun addRecent(emoji: String) {
        try {
            val list = (listOf(emoji) + loadRecent().filter { it != emoji }).take(32)
            prefs.edit().putString("recent", list.joinToString(" ")).apply()
        } catch (e: Exception) {
            // Storage unavailable: recents are optional.
        }
    }

    // ---------- bottom row ----------

    private fun buildBottomRow(): LinearLayout {
        val row = newRow(bottomRowDp)
        modeKey = fnKey("EN", 1.1f) { userEnglish = !english; setEnglish(userEnglish) }
        modeKey.contentDescription = "English or Amharic. Long press to change keyboard."
        modeKey.setOnLongClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            listener.onSwitchKeyboard(false)
            true
        }
        gridKey = fnKey("\u134A\u12F0\u120D", 1.4f) { showPanel(if (panel == 1) 0 else 1) }
        gridKey.contentDescription = "All Ge'ez letters"
        symKey = fnKey("?123", 1.3f) { showPanel(if (panel == 2) 0 else 2) }
        symKey.contentDescription = "Symbols and numbers"
        emojiKey = fnKey("\uD83D\uDE00", 1f) { showPanel(if (panel == 3) 0 else 3) }
        emojiKey.textSize = 20f
        emojiKey.contentDescription = "Emoji"
        spaceKey = fnKey("\u12A0\u121B\u122D\u129B", 2.2f) {
            if (searchMode) { query.append(' '); updateSearch() } else listener.onSpace()
        }
        spaceKey.contentDescription = "Space. Long press to pick a keyboard."
        spaceKey.setOnLongClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            listener.onSwitchKeyboard(true)
            true
        }
        row.addView(modeKey)
        row.addView(gridKey)
        row.addView(symKey)
        row.addView(emojiKey)
        row.addView(fnKey("'", 0.8f) { listener.onChar('\'') })
        row.addView(spaceKey)
        row.addView(fnKey("\u1362", 0.9f) { listener.onText("\u1362") })
        row.addView(repeatKey("\u232B", 1.1f) { backspaceKey() }
            .also { it.contentDescription = "Delete" })
        row.addView(fnKey("\u21B5", 1.1f) { if (searchMode) showPanel(3) else listener.onEnter() }
            .also { it.contentDescription = "Enter" })
        return row
    }

    // ---------- shared pieces ----------

    private fun newRow(heightDp: Int) = LinearLayout(context).apply {
        orientation = HORIZONTAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(heightDp))
    }

    private fun spacer(w: Float) = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(0, 1, w)
    }

    private fun roundRect(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(6).toFloat()
    }

    /** Key background that lights up while pressed. */
    private fun keyShape(color: Int) = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed),
            roundRect(ColorUtils.blendARGB(color, activeBg, 0.4f)))
        addState(intArrayOf(), roundRect(color))
    }

    private fun baseKey(weight: Float, fill: Int): TextView = TextView(context).apply {
        gravity = Gravity.CENTER
        setTextColor(fg)
        typeface = keyFont
        background = keyShape(fill)
        layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, weight).apply {
            setMargins(dp(2), dp(3), dp(2), dp(3))
        }
        setOnTouchListener { v, e ->
            if (e.action == MotionEvent.ACTION_DOWN) {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            false
        }
    }

    /** Popup above the pressed letter key, so the finger does not hide it. */
    private fun showPreview(anchor: TextView) {
        dismissPreview()
        val tv = TextView(context).apply {
            gravity = Gravity.CENTER
            setTextColor(fg)
            textSize = 30f
            text = anchor.text
            background = roundRect(keyBg)
        }
        val w = anchor.width + dp(16)
        val h = (anchor.height * 1.25f).toInt()
        val pw = PopupWindow(tv, w, h, false)
        pw.isTouchable = false
        pw.isClippingEnabled = false
        pw.elevation = dp(6).toFloat()
        try {
            pw.showAsDropDown(anchor, -dp(8), -(anchor.height + h + dp(2)))
            preview = pw
        } catch (e: Exception) {
            // Window not ready yet: skip the preview.
        }
    }

    private fun dismissPreview() {
        try { preview?.dismiss() } catch (e: Exception) { /* already gone */ }
        preview = null
    }

    override fun onDetachedFromWindow() {
        dismissPreview()
        handler.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }

    private fun fnKey(label: String, weight: Float, action: () -> Unit): TextView =
        baseKey(weight, fnBg).apply {
            text = label
            textSize = if (label.length > 1) 15f else fnSp
            setOnClickListener { action() }
        }

    /** Key that repeats while held (backspace). */
    private fun repeatKey(label: String, weight: Float, action: () -> Unit): TextView =
        fnKey(label, weight, action).apply {
            val repeat = object : Runnable {
                override fun run() { action(); handler.postDelayed(this, 60) }
            }
            setOnClickListener(null)
            setOnTouchListener { v, e ->
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        action()
                        handler.postDelayed(repeat, 400)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        handler.removeCallbacks(repeat)
                    }
                }
                true
            }
        }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        const val FIELD_TEXT = 0
        const val FIELD_ENGLISH = 1
        const val FIELD_NUMERIC = 2
    }
}
