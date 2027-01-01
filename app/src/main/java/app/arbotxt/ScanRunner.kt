package app.arbotxt

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import java.io.File
import java.io.IOException
import java.text.NumberFormat

object ScanRunner {
    private const val STACK_BYTES = 64L * 1024 * 1024
    private const val PREVIEW_LINES = 300
    private const val UI_INTERVAL_MS = 300L
    private const val ALIGNING = "Alignement des colonnes…"

    @Volatile
    private var lastScan: TreeWriter? = null

    fun start(
        context: Context,
        source: TreeSource,
        includeHidden: Boolean,
        columns: List<Column>,
        target: File,
    ) {
        val app = context.applicationContext
        lastScan = null
        ScanState.cancelled = false
        ScanState.hasResult = false
        ScanState.status = "Scan en cours…"
        ScanState.preview = ""
        ScanState.previewVersion++
        ScanState.running = true
        ScanState.notifyChanged()
        try {
            app.startForegroundService(Intent(app, ScanService::class.java))
        } catch (_: Exception) {
        }
        Thread(null, { run(app, source, includeHidden, columns, target) }, "scan", STACK_BYTES).start()
    }

    fun changeColumns(context: Context, columns: List<Column>, target: File) {
        val scan = lastScan ?: return
        if (ScanState.running || !ScanState.hasResult) return
        val app = context.applicationContext
        val previousStatus = ScanState.status
        ScanState.cancelled = false
        ScanState.status = ALIGNING
        ScanState.running = true
        ScanState.notifyChanged()
        Thread {
            var status = previousStatus
            try {
                layout(scan, draft(app), target, columns)
                ScanState.preview = readPreview(target)
                ScanState.previewVersion++
            } catch (_: ScanCancelled) {
            } catch (_: Throwable) {
                status = "Impossible de changer les colonnes : relance le scan."
            }
            ScanState.status = status
            ScanState.running = false
            ScanState.notifyChanged()
        }.start()
    }

    private fun run(
        app: Context,
        source: TreeSource,
        includeHidden: Boolean,
        columns: List<Column>,
        target: File,
    ) {
        val numbers = NumberFormat.getInstance()
        var lastUpdate = 0L
        val writer = TreeWriter(
            source,
            includeHidden,
            isCancelled = { ScanState.cancelled },
            onProgress = { count ->
                val now = SystemClock.elapsedRealtime()
                if (now - lastUpdate >= UI_INTERVAL_MS) {
                    lastUpdate = now
                    ScanState.status = "Scan en cours… ${numbers.format(count)} éléments"
                    ScanState.notifyChanged()
                }
            },
        )
        val draft = draft(app)
        var status: String
        var preview = ""
        var success = false
        try {
            writer.scan(draft)
            ScanState.status = ALIGNING
            ScanState.notifyChanged()
            layout(writer, draft, target, columns)
            status = buildString {
                append("Terminé : ")
                append(numbers.format(writer.folders)).append(" dossiers, ")
                append(numbers.format(writer.files)).append(" fichiers")
                if (writer.denied > 0) {
                    append(", ").append(numbers.format(writer.denied)).append(" inaccessibles")
                }
            }
            if (writer.folders + writer.files == 0L && writer.denied > 0) {
                status = "Accès refusé à la racine. Essaie « Choisir un dossier » et autorise le disque."
            } else {
                preview = readPreview(target)
                success = true
            }
        } catch (_: ScanCancelled) {
            status = "Scan annulé."
        } catch (e: Throwable) {
            status = "Erreur : ${e.message ?: e.javaClass.simpleName}"
        }
        if (success) lastScan = writer else draft.delete()
        ScanState.status = status
        ScanState.preview = preview
        ScanState.previewVersion++
        ScanState.hasResult = success
        ScanState.running = false
        app.stopService(Intent(app, ScanService::class.java))
        ScanState.notifyChanged()
    }

    private fun draft(app: Context) = File(app.cacheDir, "arbo.tmp")

    private fun layout(scan: TreeWriter, draft: File, target: File, columns: List<Column>) {
        val fresh = File(target.path + ".new")
        try {
            scan.layout(draft, fresh, columns) { ScanState.cancelled }
            if (!fresh.renameTo(target)) throw IOException("Enregistrement impossible")
        } finally {
            fresh.delete()
        }
    }

    private fun readPreview(file: File): String {
        val lines = file.bufferedReader().useLines { it.take(PREVIEW_LINES + 1).toList() }
        val text = lines.take(PREVIEW_LINES).joinToString("\n")
        return if (lines.size > PREVIEW_LINES) {
            "$text\n…\n(aperçu limité, le fichier complet contient tout)"
        } else {
            text
        }
    }
}
