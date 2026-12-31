package app.arbotxt

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document

class SafSource private constructor(
    private val resolver: ContentResolver,
    private val treeUri: Uri,
    override val rootName: String,
) : TreeSource {
    override val rootRef: Any = DocumentsContract.getTreeDocumentId(treeUri)

    override fun children(ref: Any): List<Entry>? {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, ref as String)
        val columns = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE,
        )
        val result = ArrayList<Entry>()
        try {
            val cursor = resolver.query(uri, columns, null, null, null) ?: return null
            cursor.use {
                while (it.moveToNext()) {
                    val id = it.getString(0)
                    val name = it.getString(1) ?: id
                    val mime = it.getString(2)
                    result.add(Entry(name, mime == Document.MIME_TYPE_DIR, id))
                }
            }
        } catch (_: Exception) {
            return null
        }
        return result
    }

    companion object {
        fun create(resolver: ContentResolver, treeUri: Uri): SafSource {
            val name = try {
                val uri = DocumentsContract.buildDocumentUriUsingTree(
                    treeUri,
                    DocumentsContract.getTreeDocumentId(treeUri),
                )
                resolver.query(uri, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst()) it.getString(0) else null
                }
            } catch (_: Exception) {
                null
            }
            return SafSource(resolver, treeUri, name ?: "Dossier")
        }
    }
}
