package chat.stoat.internals

actual object Platform {
    actual fun needsShowClipboardNotification(): Boolean = true

    actual fun supportsMathRendering(): Boolean = false

    actual fun usesMouseAndKeyboard(): Boolean = false

    actual fun hidesKeyboardAsDrawerOpens(): Boolean = true
}
