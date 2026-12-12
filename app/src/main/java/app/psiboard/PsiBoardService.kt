package app.psiboard

import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.psiboard.data.Store
import app.psiboard.data.SymbolRepository
import app.psiboard.settings.SettingsActivity
import app.psiboard.ui.KeyOutput
import app.psiboard.ui.KeyboardRoot

/**
 * The input method. Compose inside an InputMethodService needs us to act as the
 * Lifecycle / SavedState / ViewModelStore owner for the window's decor view.
 */
class PsiBoardService : InputMethodService(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var repo: SymbolRepository

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        Store.init(this)
        repo = SymbolRepository.get(this)
    }

    override fun onCreateInputView(): View {
        window.window?.decorView?.let { d ->
            d.setViewTreeLifecycleOwner(this)
            d.setViewTreeViewModelStoreOwner(this)
            d.setViewTreeSavedStateRegistryOwner(this)
        }
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        return ComposeView(this).apply { setContent { KeyboardRoot(repo, output) } }
    }

    override fun onEvaluateFullscreenMode() = false

    override fun onDestroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        store.clear()
        super.onDestroy()
    }

    // ---------------------------------------------------------------------------------------
    private val output = object : KeyOutput {

        override fun text(s: String) {
            currentInputConnection?.commitText(s, 1)
        }

        override fun space() {
            val ic = currentInputConnection ?: return
            if (Store.expandOnSpace) expandShortcut()
            ic.commitText(" ", 1)
        }

        override fun backspace() {
            val ic = currentInputConnection ?: return
            if (ic.getSelectedText(0).isNullOrEmpty()) {
                // Code-point aware: 𝔸 and other astral symbols are two UTF-16 units.
                ic.deleteSurroundingTextInCodePoints(1, 0)
            } else {
                ic.commitText("", 1)
            }
        }

        override fun enter() {
            val ic = currentInputConnection ?: return
            val info = currentInputEditorInfo
            val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
            val noEnterAction = ((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
            if (!noEnterAction && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                ic.performEditorAction(action)
            } else {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        }

        override fun pickKeyboard() {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }

        override fun openSettings() {
            startActivity(Intent(this@PsiBoardService, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private val commandAtEnd = Regex("""\\[A-Za-z]+\*?$""")

    /** `\alpha` + space → α (user shortcuts take priority over built-in LaTeX names). */
    private fun expandShortcut() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(40, 0)?.toString() ?: return
        val cmd = commandAtEnd.find(before)?.value ?: return
        val replacement = Store.shortcuts[cmd] ?: repo.latexToChar[cmd] ?: return
        ic.beginBatchEdit()
        ic.deleteSurroundingText(cmd.length, 0)
        ic.commitText(replacement, 1)
        ic.endBatchEdit()
        Store.addRecent(replacement)
    }
}
