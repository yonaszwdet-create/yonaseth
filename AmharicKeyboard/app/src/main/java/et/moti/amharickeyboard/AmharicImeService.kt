package et.moti.amharickeyboard

import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager

class AmharicImeService : InputMethodService(), KeyListener {

    private val engine = FidelEngine()
    private var english = false
    private var keyboard: KeyboardView? = null

    override fun onCreateInputView(): View {
        val v = KeyboardView(this, this)
        keyboard = v
        return v
    }

    /** No full-screen editor in landscape: the keyboard stays short and the app stays visible. */
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        engine.reset()
        keyboard?.refreshFont()
        keyboard?.configureFor(fieldKind(info))
        UpdateChecker.checkDaily(this)
    }

    /** Offer emoji for the English word before the cursor, after any typing, deleting or cursor move. */
    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (!english) return
        val before = currentInputConnection?.getTextBeforeCursor(24, 0)?.toString().orEmpty()
        keyboard?.showSuggestions(before.takeLastWhile { it.isLetter() })
    }

    override fun onFinishInput() {
        super.onFinishInput()
        engine.reset()
    }

    /** Password, email and URL fields open in English. Number fields open the digits and symbols. */
    private fun fieldKind(info: EditorInfo?): Int {
        val t = info?.inputType ?: return KeyboardView.FIELD_TEXT
        return when (t and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_PHONE,
            InputType.TYPE_CLASS_DATETIME -> KeyboardView.FIELD_NUMERIC
            InputType.TYPE_CLASS_TEXT -> when (t and InputType.TYPE_MASK_VARIATION) {
                InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_URI -> KeyboardView.FIELD_ENGLISH
                else -> KeyboardView.FIELD_TEXT
            }
            else -> KeyboardView.FIELD_TEXT
        }
    }

    private fun commitEdit(ic: InputConnection, edit: Edit) {
        ic.beginBatchEdit()
        if (edit.deleteBefore > 0) ic.deleteSurroundingText(edit.deleteBefore, 0)
        if (edit.insert.isNotEmpty()) ic.commitText(edit.insert, 1)
        ic.endBatchEdit()
    }

    /** If the cursor moved or the text changed, the open syllable is gone: start fresh. */
    private fun syncEngine(ic: InputConnection) {
        (engine.pendingChar ?: engine.lastChar)?.let { expected ->
            val before = ic.getTextBeforeCursor(expected.length, 0)?.toString()
            if (before != expected) engine.reset()
        }
    }

    override fun onChar(c: Char) {
        val ic = currentInputConnection ?: return
        if (english) {
            engine.reset()
            ic.commitText(c.toString(), 1)
            return
        }
        syncEngine(ic)
       commitEdit(ic, engine.input(c))
    }

    override fun onText(s: String) {
        engine.reset()
        currentInputConnection?.commitText(s, 1)
    }

    override fun onBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            engine.reset()
            ic.commitText("", 1)
            return
        }
        if (!english) {
            syncEngine(ic)
            val edit = engine.backspace()
            if (edit != null) {
               commitEdit(ic, edit)
                return
            }
        }
        engine.reset()
        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
    }

    override fun onSpace() {
        engine.reset()
        currentInputConnection?.commitText(" ", 1)
    }

    override fun onEnter() {
        engine.reset()
        val ic = currentInputConnection ?: return
        val options = currentInputEditorInfo?.imeOptions ?: 0
        val action = options and EditorInfo.IME_MASK_ACTION
        if (action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED &&
            options and EditorInfo.IME_FLAG_NO_ENTER_ACTION == 0
        ) {
            ic.performEditorAction(action)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    override fun onShift(on: Boolean) { /* shift state lives in the view */ }

    override fun onEnglish(on: Boolean) {
        english = on
        engine.reset()
    }

    /** Long press EN: next keyboard. Long press space: the keyboard picker. */
    @Suppress("DEPRECATION")
    override fun onSwitchKeyboard(picker: Boolean) {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        if (picker || !switchToNextInputMethod(false)) imm.showInputMethodPicker()
    }
}
