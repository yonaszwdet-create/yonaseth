package et.moti.amharickeyboard

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo

class AmharicImeService : InputMethodService(), KeyListener {

    private val engine = FidelEngine()
    private var english = false

    override fun onCreateInputView(): View = KeyboardView(this, this)

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        engine.reset()
    }

    override fun onFinishInput() {
        super.onFinishInput()
        engine.reset()
    }

    override fun onChar(c: Char) {
        val ic = currentInputConnection ?: return
        if (english) {
            engine.reset()
            ic.commitText(c.toString(), 1)
            return
        }
        // If the cursor moved or the text changed, the pending letter is gone: start fresh.
        (engine.pendingChar ?: engine.lastChar)?.let { expected ->
            val before = ic.getTextBeforeCursor(expected.length, 0)?.toString()
            if (before != expected) engine.reset()
        }
        val edit = engine.input(c)
        ic.beginBatchEdit()
        if (edit.deleteBefore > 0) ic.deleteSurroundingText(edit.deleteBefore, 0)
        if (edit.insert.isNotEmpty()) ic.commitText(edit.insert, 1)
        ic.endBatchEdit()
    }

    override fun onText(s: String) {
        engine.reset()
        currentInputConnection?.commitText(s, 1)
    }

    override fun onBackspace() {
        engine.reset()
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) ic.commitText("", 1)
        else ic.deleteSurroundingText(1, 0)
    }

    override fun onSpace() {
        engine.reset()
        currentInputConnection?.commitText(" ", 1)
    }

    override fun onEnter() {
        engine.reset()
        val ic = currentInputConnection ?: return
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
        if (action != null && action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED &&
            currentInputEditorInfo.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION == 0
        ) {
            ic.performEditorAction(action)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    override fun onShift(on: Boolean) { /* shift state lives in the view */ }

    override fun onEnglish(on: Boolean) {
        english = on
        engine.reset()
    }
}
