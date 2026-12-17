package et.moti.amharickeyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/** Callbacks from the keyboard to the IME service. */
interface KeyListener {
    fun onChar(c: Char)
    fun onText(s: String)
    fun onBackspace()
    fun onEnter()
    fun onSpace()
    fun onShift(on: Boolean)
}

/** Phonetic QWERTY keyboard drawn in code. Each key shows its Ge'ez 6th-order hint. */
class KeyboardView(context: Context, private val listener: KeyListener) : LinearLayout(context) {

    private val dark = (context.resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    private val bg = if (dark) Color.parseColor("#1B1D21") else Color.parseColor("#E4E6EA")
    private val keyBg = if (dark) Color.parseColor("#33373D") else Color.WHITE
    private val fnBg = if (dark) Color.parseColor("#262A2F") else Color.parseColor("#C9CDD3")
    private val fg = if (dark) Color.parseColor("#ECEEF1") else Color.parseColor("#1A1C20")
    private val hint = if (dark) Color.parseColor("#E0A458") else Color.parseColor("#8A5A12")
    private val activeBg = Color.parseColor("#2F6FEB")

    private val handler = Handler(Looper.getMainLooper())
    private var shift = false
    private val letterKeys = mutableListOf<Pair<TextView, Char>>()
    private lateinit var shiftKey: TextView

    init {
        orientation = VERTICAL
        setBackgroundColor(bg)
        val pad = dp(4)
        setPadding(pad, pad, pad, pad + dp(2))

        addNumberRow()
        addRow("qwertyuiop")
        addRow("asdfghjkl", sideInset = 0.5f)

        val row3 = newRow()
        shiftKey = fnKey("⇧", 1.5f) { toggleShift() }
        row3.addView(shiftKey)
        "zxcvbnm".forEach { row3.addView(letterKey(it)) }
        row3.addView(repeatKey("⌫", 1.5f) { listener.onBackspace() })
        addView(row3)

        val row4 = newRow()
        row4.addView(fnKey("'", 1f) { listener.onChar('\'') })
        row4.addView(fnKey("፡", 1f) { listener.onText("፡") })
        row4.addView(fnKey("አማርኛ", 4f) { listener.onSpace() })
        row4.addView(fnKey("።", 1f) { listener.onText("።") })
        row4.addView(fnKey("፣", 1f) { listener.onText("፣") })
        row4.addView(fnKey("↵", 1.5f) { listener.onEnter() })
        addView(row4)
    }

    private fun addRow(letters: String, sideInset: Float = 0f) {
        val row = newRow()
        if (sideInset > 0) row.addView(spacer(sideInset))
        letters.forEach { row.addView(letterKey(it)) }
        if (sideInset > 0) row.addView(spacer(sideInset))
        addView(row)
    }

    private fun newRow(height: Int = 62) = LinearLayout(context).apply {
        orientation = HORIZONTAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(height))
    }

    private fun addNumberRow() {
        val row = newRow(52)
        "1234567890".forEach { d ->
            row.addView(baseKey(1f, fnBg).apply {
                text = d.toString()
                textSize = 20f
                setOnClickListener { listener.onText(d.toString()) }
            })
        }
        addView(row)
    }

    private fun spacer(w: Float) = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(0, 1, w)
    }

    private fun keyShape(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(6).toFloat()
    }

    private fun baseKey(weight: Float, fill: Int): TextView = TextView(context).apply {
        gravity = Gravity.CENTER
        setTextColor(fg)
        typeface = Typeface.DEFAULT
        background = keyShape(fill)
        layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, weight).apply {
            setMargins(dp(2), dp(3), dp(2), dp(3))
        }
    }

    private fun letterKey(c: Char): TextView {
        val k = baseKey(1f, keyBg)
        k.textSize = 24f
        render(k, c)
        k.setOnClickListener { listener.onChar(if (shift) c.uppercaseChar() else c) ; if (shift) setShift(false) }
        letterKeys += k to c
        return k
    }

    /** Key label: Latin letter plus the fidel it types (6th order) in a small amber hint. */
    private fun render(k: TextView, c: Char) {
        val shown = if (shift) c.uppercaseChar() else c
        val key = shown.toString()
        val fidel = FidelEngine.BASES[key]?.let { String(Character.toChars(it + 5)) }
            ?: FidelEngine.STANDALONE[shown]?.toString()
            ?: FidelEngine.BASES[c.toString()]?.let { String(Character.toChars(it + 5)) }
            ?: ""
        val sb = SpannableStringBuilder(shown.toString())
        if (fidel.isNotEmpty()) {
            val start = sb.length
            sb.append("\n").append(fidel)
            sb.setSpan(RelativeSizeSpan(0.6f), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(ForegroundColorSpan(hint), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        k.text = sb
    }

    private fun fnKey(label: String, weight: Float, action: () -> Unit): TextView =
        baseKey(weight, fnBg).apply {
            text = label
            textSize = if (label.length > 1) 18f else 24f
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

    private fun toggleShift() = setShift(!shift)

    fun setShift(on: Boolean) {
        shift = on
        shiftKey.background = keyShape(if (on) activeBg else fnBg)
        shiftKey.setTextColor(if (on) Color.WHITE else fg)
        letterKeys.forEach { (k, c) -> render(k, c) }
        listener.onShift(on)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
