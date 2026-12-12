package app.psiboard.ui

/** What the UI can ask the input method service to do. */
interface KeyOutput {
    fun text(s: String)
    fun space()
    fun backspace()
    fun enter()
    fun pickKeyboard()
    fun openSettings()
}
