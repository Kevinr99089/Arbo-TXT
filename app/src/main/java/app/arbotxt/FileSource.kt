package app.arbotxt

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.attribute.BasicFileAttributes

class FileSource(private val root: File, label: String? = null) : TreeSource {
    override val rootName: String = label ?: root.name.ifEmpty { root.path }
    override val rootRef: Any = root

    override fun children(ref: Any): List<Entry>? {
        val list = (ref as File).listFiles() ?: return null
        return list.map { file ->
            val info = try {
                Files.readAttributes(
                    file.toPath(),
                    BasicFileAttributes::class.java,
                    LinkOption.NOFOLLOW_LINKS,
                )
            } catch (_: Exception) {
                null
            }
            Entry(
                name = file.name,
                isDir = info?.isDirectory ?: false,
                ref = file,
                date = info?.lastModifiedTime()?.toMillis() ?: 0L,
                size = if (info?.isRegularFile == true) info.size() else UNKNOWN_SIZE,
            )
        }
    }
}
