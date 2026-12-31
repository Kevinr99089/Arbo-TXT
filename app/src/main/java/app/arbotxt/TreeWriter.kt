package app.arbotxt

import java.io.Writer

class ScanCancelled : RuntimeException()

class TreeWriter(
    private val source: TreeSource,
    private val includeHidden: Boolean,
    private val isCancelled: () -> Boolean,
    private val onProgress: (Long) -> Unit,
) {
    var folders = 0L
        private set
    var files = 0L
        private set
    var denied = 0L
        private set

    private lateinit var out: Writer

    private val order = compareBy<Entry> { !it.isDir }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }

    fun write(writer: Writer) {
        out = writer
        out.write("${source.rootName}/\n")
        val entries = list(source.rootRef)
        if (entries == null) {
            denied++
            out.write("[accès refusé]\n")
            return
        }
        if (entries.isEmpty()) return
        out.write("│\n")
        val last = entries.size - 1
        entries.forEachIndexed { i, entry ->
            node(entry, "", i == last)
            if (i != last) out.write("│\n")
        }
        out.flush()
    }

    private fun list(ref: Any): List<Entry>? {
        val all = try {
            source.children(ref)
        } catch (_: Exception) {
            null
        } ?: return null
        val visible = if (includeHidden) all else all.filter { !it.name.startsWith(".") }
        return visible.sortedWith(order)
    }

    private fun node(entry: Entry, prefix: String, isLast: Boolean) {
        if (isCancelled()) throw ScanCancelled()
        val branch = if (isLast) "└── " else "├── "
        if (!entry.isDir) {
            files++
            out.write("$prefix$branch${entry.name}\n")
            tick()
            return
        }
        folders++
        val entries = list(entry.ref)
        val suffix = if (entries == null) {
            denied++
            " [accès refusé]"
        } else {
            ""
        }
        out.write("$prefix$branch${entry.name}/$suffix\n")
        tick()
        if (entries == null) return
        val childPrefix = prefix + if (isLast) "    " else "│   "
        val last = entries.size - 1
        entries.forEachIndexed { i, child -> node(child, childPrefix, i == last) }
    }

    private fun tick() {
        val total = folders + files
        if (total % 200 == 0L) onProgress(total)
    }
}
