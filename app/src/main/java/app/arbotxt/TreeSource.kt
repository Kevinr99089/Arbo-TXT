package app.arbotxt

class Entry(val name: String, val isDir: Boolean, val ref: Any)

interface TreeSource {
    val rootName: String
    val rootRef: Any

    fun children(ref: Any): List<Entry>?
}
