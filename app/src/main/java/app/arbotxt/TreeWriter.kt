package app.arbotxt

import java.io.File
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

    private var bytes = 0L

    private lateinit var out: Writer

    private val format = Format()
    private var longestLine = 0
    private var longestPath = 0

    private var folderBytes = LongArray(1024)
    private var folderFolders = LongArray(1024)
    private var folderFiles = LongArray(1024)
    private var folderCount = 0

    private val order = compareBy<Entry> { !it.isDir }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }

    fun scan(draft: File) {
        draft.bufferedWriter(bufferSize = BUFFER).use {
            out = it
            scanRoot()
        }
    }

    private fun scanRoot() {
        val root = newFolder()
        val name = source.rootName.clean()
        val pathWidth = format.width(name)
        line("$name/", 0, name, pathWidth, 0L, FOLDER)
        val entries = list(source.rootRef)
        if (entries == null) {
            denied++
            out.write("[accès refusé]\n")
            return
        }
        if (entries.isNotEmpty()) out.write("│\n")
        val last = entries.size - 1
        entries.forEachIndexed { i, entry ->
            node(entry, "", i == last, 1, pathWidth)
            if (i != last) out.write("│\n")
        }
        closeFolder(root, 0L, 0L, 0L)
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

    private fun node(entry: Entry, prefix: String, isLast: Boolean, depth: Int, parentWidth: Int) {
        if (isCancelled()) throw ScanCancelled()
        val branch = if (isLast) "└── " else "├── "
        val name = entry.name.clean()
        val pathWidth = parentWidth + 1 + format.width(name)
        if (!entry.isDir) {
            files++
            bytes += entry.size.coerceAtLeast(0L)
            line("$prefix$branch$name", depth, name, pathWidth, entry.date, entry.size)
            tick()
            return
        }
        folders++
        val folder = newFolder()
        val entries = list(entry.ref)
        val suffix = if (entries == null) {
            denied++
            " [accès refusé]"
        } else {
            ""
        }
        line("$prefix$branch$name/$suffix", depth, name, pathWidth, entry.date, FOLDER)
        tick()
        if (entries == null) return
        val bytesBefore = bytes
        val foldersBefore = folders
        val filesBefore = files
        val childPrefix = prefix + if (isLast) "    " else "│   "
        val last = entries.size - 1
        entries.forEachIndexed { i, child -> node(child, childPrefix, i == last, depth + 1, pathWidth) }
        closeFolder(folder, bytesBefore, foldersBefore, filesBefore)
    }

    private fun newFolder(): Int {
        if (folderCount == folderBytes.size) {
            folderBytes = folderBytes.copyOf(folderCount * 2)
            folderFolders = folderFolders.copyOf(folderCount * 2)
            folderFiles = folderFiles.copyOf(folderCount * 2)
        }
        folderBytes[folderCount] = UNKNOWN_SIZE
        return folderCount++
    }

    private fun closeFolder(folder: Int, bytesBefore: Long, foldersBefore: Long, filesBefore: Long) {
        folderBytes[folder] = bytes - bytesBefore
        folderFolders[folder] = folders - foldersBefore
        folderFiles[folder] = files - filesBefore
    }

    private fun line(text: String, depth: Int, name: String, pathWidth: Int, date: Long, size: Long) {
        longestLine = maxOf(longestLine, format.width(text))
        longestPath = maxOf(longestPath, pathWidth)
        out.write("$text$MARK$depth$MARK$name$MARK$date$MARK$size\n")
    }

    fun layout(draft: File, target: File, columns: List<Column>, isCancelled: () -> Boolean) {
        val foldersWidth = format.number(folders).length
        val filesWidth = format.number(files).length
        val widths = columns.map {
            when (it) {
                Column.DATE -> Format.DATE_WIDTH
                Column.SIZE -> Format.SIZE_WIDTH
                Column.BYTES -> format.number(bytes).length + 2
                Column.SHARE -> Format.PERCENT_WIDTH
                Column.TYPE -> Format.TYPE_WIDTH
                Column.CONTENT -> foldersWidth + filesWidth + CONTENT_WORDS
                Column.PATH -> longestPath
            }
        }
        val spaces = " ".repeat(maxOf(longestLine, widths.maxOrNull() ?: 0))
        val path = ArrayList<String>()
        val row = StringBuilder()
        var folder = 0
        var count = 0
        target.bufferedWriter(bufferSize = BUFFER).use { result ->
            draft.forEachLine { raw ->
                if (++count % 1000 == 0 && isCancelled()) throw ScanCancelled()
                val parts = raw.split(MARK)
                if (parts.size < 5) {
                    result.write("$raw\n")
                    return@forEachLine
                }
                val text = parts[0]
                val depth = parts[1].toInt()
                val name = parts[2]
                val isDir = parts[4].toLong() == FOLDER
                val index = if (isDir) folder++ else -1
                val size = if (isDir) folderBytes[index] else parts[4].toLong()
                while (path.size > depth) path.removeAt(path.lastIndex)
                path.add(name)

                row.setLength(0)
                row.append(text)
                if (columns.isNotEmpty()) row.append(spaces, 0, longestLine - format.width(text))
                columns.forEachIndexed { i, column ->
                    val value = when (column) {
                        Column.DATE -> format.date(parts[3].toLong())
                        Column.SIZE -> format.size(size)
                        Column.BYTES -> if (size < 0) "" else "${format.number(size)} o"
                        Column.SHARE -> format.percent(size, bytes)
                        Column.TYPE -> format.type(name, isDir)
                        Column.CONTENT -> if (isDir && size >= 0) {
                            content(index, foldersWidth, filesWidth)
                        } else {
                            ""
                        }
                        Column.PATH -> path.joinToString("/")
                    }
                    val padding = (widths[i] - format.width(value)).coerceAtLeast(0)
                    row.append(GAP)
                    if (column in RIGHT_ALIGNED) row.append(spaces, 0, padding)
                    row.append(value)
                    if (column !in RIGHT_ALIGNED) row.append(spaces, 0, padding)
                }
                var end = row.length
                if (columns.isNotEmpty()) {
                    while (end > text.length && (row[end - 1] == ' ' || row[end - 1] == '\t')) end--
                }
                result.append(row, 0, end)
                result.write("\n")
            }
        }
    }

    private fun content(index: Int, foldersWidth: Int, filesWidth: Int): String {
        val dirs = folderFolders[index]
        val docs = folderFiles[index]
        val dirsWord = (if (dirs > 1) "dossiers" else "dossier").padEnd(8)
        val docsWord = (if (docs > 1) "fichiers" else "fichier").padEnd(8)
        return format.number(dirs).padStart(foldersWidth) + " $dirsWord  " +
            format.number(docs).padStart(filesWidth) + " $docsWord"
    }

    private fun tick() {
        val total = folders + files
        if (total % 200 == 0L) onProgress(total)
    }

    private fun String.clean(): String =
        if (any { it < ' ' }) map { if (it < ' ') ' ' else it }.joinToString("") else this

    private companion object {
        const val BUFFER = 64 * 1024
        const val FOLDER = -2L
        const val MARK = '\u0000'
        const val GAP = "\t\t"
        const val CONTENT_WORDS = 20
        val RIGHT_ALIGNED = setOf(Column.SIZE, Column.BYTES, Column.SHARE)
    }
}
