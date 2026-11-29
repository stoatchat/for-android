package chat.stoat.platform

/** Sends unexpected errors to crash reporting. */
interface ErrorReporter {
    fun capture(error: Throwable)
}
