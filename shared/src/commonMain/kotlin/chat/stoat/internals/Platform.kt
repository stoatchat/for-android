package chat.stoat.internals

expect object Platform {
    /** Whether the app should confirm a copy itself, because the system doesn't show a notice. */
    fun needsShowClipboardNotification(): Boolean

    /** Whether RaTeX can render maths here. Where it can't, formulas show as their LaTeX source. */
    fun supportsMathRendering(): Boolean

    /**
     * Whether the app broadly uses mouse and keyboard conventions over touch. This should generally
     * be only true on the desktop platform and something like Googlebooks with no touchscreen.
     */
    fun usesMouseAndKeyboard(): Boolean

    /** Whether to hide the keyboard as soon as the channel drawer starts opening, not once it's open. */
    fun hidesKeyboardAsDrawerOpens(): Boolean
}
