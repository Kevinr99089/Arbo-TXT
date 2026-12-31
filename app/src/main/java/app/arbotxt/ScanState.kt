package app.arbotxt

object ScanState {
    @Volatile
    var running = false

    @Volatile
    var cancelled = false

    @Volatile
    var hasResult = false

    @Volatile
    var status = "Prêt."

    @Volatile
    var preview = ""

    @Volatile
    var previewVersion = 0

    @Volatile
    var listener: (() -> Unit)? = null

    fun notifyChanged() {
        listener?.invoke()
    }
}
