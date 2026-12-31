package app.arbotxt

import java.io.File
import java.nio.file.Files

class FileSource(private val root: File, label: String? = null) : TreeSource {
    override val rootName: String = label ?: root.name.ifEmpty { root.path }
    override val rootRef: Any = root

    override fun children(ref: Any): List<Entry>? {
        val list = (ref as File).listFiles() ?: return null
        return list.map { Entry(it.name, it.isDirectory && !Files.isSymbolicLink(it.toPath()), it) }
    }
}
