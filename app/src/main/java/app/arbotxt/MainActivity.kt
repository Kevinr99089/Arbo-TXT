package app.arbotxt

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.IOException
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var preview: TextView
    private lateinit var hiddenBox: CheckBox
    private lateinit var btnInternal: Button
    private lateinit var btnExternal: Button
    private lateinit var btnFolder: Button
    private lateinit var btnColumns: Button
    private lateinit var btnCancel: Button
    private lateinit var btnSave: Button
    private lateinit var btnCopy: Button
    private lateinit var resultFile: File
    private lateinit var choices: List<ColumnChoice>

    private var shownPreviewVersion = -1
    private val numbers = NumberFormat.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        resultFile = File(filesDir, "arbo.txt")
        choices = ColumnSettings.load(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(32), dp(16), dp(16))
        }
        root.addView(TextView(this).apply {
            text = "Arbo TXT"
            textSize = 26f
            setTypeface(typeface, Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "Liste tous les dossiers et fichiers dans un .txt, en arborescence, avec les infos de ton choix. " +
                "Lecture seule : rien n'est jamais modifié sur les disques scannés."
            textSize = 13f
            setPadding(0, dp(4), 0, dp(12))
        })

        btnInternal = button("Stockage interne (tout)") { onScanInternal() }
        btnExternal = button("Disque externe (OTG, SD, USB)") { onScanExternal() }
        btnFolder = button("Choisir un dossier") { pickFolder() }
        root.addView(btnInternal)
        root.addView(btnExternal)
        root.addView(btnFolder)

        hiddenBox = CheckBox(this).apply {
            text = "Inclure les fichiers cachés (commençant par un point)"
        }
        root.addView(hiddenBox)

        btnColumns = button("") { chooseColumns() }
        root.addView(btnColumns)
        showColumns()

        status = TextView(this).apply { setPadding(0, dp(8), 0, dp(8)) }
        root.addView(status)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnCancel = button("Annuler") { ScanState.cancelled = true }
        btnCopy = button("Copier tout") { copyAll() }
        btnSave = button("Enregistrer .txt") { saveFile() }
        val cell = { LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        actions.addView(btnCancel, cell())
        actions.addView(btnCopy, cell())
        actions.addView(btnSave, cell())
        root.addView(actions)

        preview = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            textSize = 11f
            setTextIsSelectable(true)
            setHorizontallyScrolling(true)
            setBackgroundColor(Color.parseColor("#22888888"))
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val horizontal = HorizontalScrollView(this).apply { addView(preview) }
        val vertical = ScrollView(this).apply { addView(horizontal) }
        root.addView(vertical, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        ScanState.listener = { runOnUiThread { render() } }
        render()
    }

    override fun onPause() {
        ScanState.listener = null
        super.onPause()
    }

    private fun render() {
        val running = ScanState.running
        status.text = ScanState.status
        if (shownPreviewVersion != ScanState.previewVersion) {
            shownPreviewVersion = ScanState.previewVersion
            preview.text = ScanState.preview
        }
        btnInternal.isEnabled = !running
        btnExternal.isEnabled = !running
        btnFolder.isEnabled = !running
        hiddenBox.isEnabled = !running
        btnColumns.isEnabled = !running
        btnCancel.visibility = if (running) View.VISIBLE else View.GONE
        val ready = ScanState.hasResult && !running
        btnSave.visibility = if (ready) View.VISIBLE else View.GONE
        btnCopy.visibility = if (ready) View.VISIBLE else View.GONE
        if (running) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun showColumns() {
        val names = ColumnSettings.shown(choices).joinToString(", ") { it.short }
        btnColumns.text = "Infos affichées : ${names.ifEmpty { "aucune" }}"
    }

    private fun chooseColumns() {
        ColumnsDialog(this, choices) { chosen ->
            val changed = ColumnSettings.shown(chosen) != ColumnSettings.shown(choices)
            choices = chosen
            ColumnSettings.save(this, chosen)
            showColumns()
            if (changed) ScanRunner.changeColumns(this, ColumnSettings.shown(chosen), resultFile)
        }.show()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun button(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()

    private fun askAllFilesAccess() {
        AlertDialog.Builder(this)
            .setTitle("Autorisation nécessaire")
            .setMessage(
                "Pour lister le stockage interne, Android demande l'accès à tous les fichiers. " +
                    "Active-le sur l'écran suivant, puis reviens ici."
            )
            .setPositiveButton("Ouvrir les réglages") { _, _ -> openAllFilesSettings() }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun openAllFilesSettings() {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName"),
                )
            )
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }

    private fun onScanInternal() {
        if (!hasAllFilesAccess()) {
            askAllFilesAccess()
            return
        }
        startScan(FileSource(Environment.getExternalStorageDirectory(), "Stockage interne"))
    }

    private fun onScanExternal() {
        val manager = getSystemService(STORAGE_SERVICE) as StorageManager
        val volumes = manager.storageVolumes.filter {
            !it.isPrimary && it.directory != null &&
                (it.state == Environment.MEDIA_MOUNTED || it.state == Environment.MEDIA_MOUNTED_READ_ONLY)
        }
        if (volumes.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Aucun disque externe détecté")
                .setMessage(
                    "Android n'a monté aucun disque externe. Branche-le en OTG et vérifie qu'il apparaît " +
                        "dans « Mes fichiers ». S'il n'y est pas, ton téléphone ne prend peut-être pas " +
                        "en charge son format : l'appli ne peut lire que ce qu'Android a déjà monté. " +
                        "Tu peux aussi essayer « Choisir un dossier »."
                )
                .setPositiveButton("OK", null)
                .show()
            return
        }
        val labels = volumes.map { it.getDescription(this) ?: "Disque externe" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Quel disque scanner ?")
            .setItems(labels) { _, i -> scanVolume(volumes[i], labels[i]) }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun scanVolume(volume: StorageVolume, label: String) {
        val dir = volume.directory ?: return
        if (hasAllFilesAccess() && dir.canRead() && dir.listFiles() != null) {
            startScan(FileSource(dir, label))
        } else {
            Toast.makeText(
                this,
                "Accès direct refusé : autorise le disque sur l'écran suivant",
                Toast.LENGTH_LONG,
            ).show()
            startActivityForResult(volume.createOpenDocumentTreeIntent(), REQ_TREE)
        }
    }

    private fun pickFolder() {
        if (ScanState.running) return
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), REQ_TREE)
    }

    private fun saveFile() {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, "arborescence_$stamp.txt")
        }
        startActivityForResult(intent, REQ_SAVE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQ_TREE -> startScan(SafSource.create(contentResolver, uri))
            REQ_SAVE -> copyResultTo(uri)
        }
    }

    private fun copyAll() {
        Thread {
            val size = resultFile.length()
            val message = if (size > MAX_CLIPBOARD_BYTES) {
                "Trop gros pour le presse-papiers Android (${numbers.format(size / 1024)} Ko). " +
                    "Utilise « Enregistrer .txt », qui n'a aucune limite."
            } else {
                try {
                    val text = resultFile.readText()
                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("arborescence", text))
                    "Tout le texte est copié"
                } catch (_: Throwable) {
                    "Copie impossible, utilise « Enregistrer .txt »"
                }
            }
            runOnUiThread { Toast.makeText(this, message, Toast.LENGTH_LONG).show() }
        }.start()
    }

    private fun copyResultTo(uri: Uri) {
        Thread {
            val ok = try {
                val stream = contentResolver.openOutputStream(uri, "wt") ?: throw IOException()
                stream.use { out -> resultFile.inputStream().use { it.copyTo(out) } }
                true
            } catch (_: Exception) {
                false
            }
            runOnUiThread {
                val message = if (ok) "Fichier enregistré" else "Échec de l'enregistrement"
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun startScan(source: TreeSource) {
        if (ScanState.running) return
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
        }
        ScanRunner.start(this, source, hiddenBox.isChecked, ColumnSettings.shown(choices), resultFile)
    }

    private companion object {
        const val REQ_TREE = 1
        const val REQ_SAVE = 2
        const val REQ_NOTIF = 3
        const val MAX_CLIPBOARD_BYTES = 400_000L
    }
}
