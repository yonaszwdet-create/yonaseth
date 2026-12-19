package et.moti.amharickeyboard

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

/** Three steps: enable, select, try. */
class SetupActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        fun text(s: String, size: Float, bold: Boolean = false) = TextView(this).apply {
            text = s; textSize = size
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, pad / 2)
        }
        root.addView(text("Amharic Keyboard", 24f, true))
        root.addView(text("Type with English letters and get Ge'ez. For example: selam becomes ሰላም, and amarnya becomes አማርኛ.", 15f))

        root.addView(text("1. Enable the keyboard", 16f, true))
        root.addView(Button(this).apply {
            text = "Open keyboard settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        })
        root.addView(text("2. Switch to it", 16f, true))
        root.addView(Button(this).apply {
            text = "Choose keyboard"
            setOnClickListener {
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            }
        })
        root.addView(text("Tip: long press EN to switch to your other keyboard.", 14f))
        root.addView(text("3. Try it here", 16f, true))
        root.addView(EditText(this).apply {
            hint = "Type: selam"
            textSize = 20f
        })
        setContentView(root)
    }
}
