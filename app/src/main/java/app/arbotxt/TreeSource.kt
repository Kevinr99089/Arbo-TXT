package app.arbotxt

class Entry(
    val name: String,
    val isDir: Boolean,
    val ref: Any,
    val date: Long,
    val size: Long,
)

interface TreeSource {
    val rootName: String
    val rootRef: Any

    fun children(ref: Any): List<Entry>?
}
