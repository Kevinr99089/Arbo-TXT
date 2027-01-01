package app.arbotxt

import android.content.Context

enum class Column(val label: String, val short: String) {
    DATE("Date de modification", "date"),
    SIZE("Poids", "poids"),
    BYTES("Poids exact (en octets)", "octets"),
    SHARE("Part du total (en %)", "%"),
    TYPE("Type (dossier, MP4, PDF…)", "type"),
    CONTENT("Contenu des dossiers", "contenu"),
    PATH("Chemin complet", "chemin"),
}

data class ColumnChoice(val column: Column, val shown: Boolean)

object ColumnSettings {
    private const val FILE = "settings"
    private const val KEY = "columns"

    val defaults: List<ColumnChoice> = Column.entries.map {
        ColumnChoice(it, it == Column.DATE || it == Column.SIZE)
    }

    fun load(context: Context): List<ColumnChoice> {
        val saved = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return defaults
        val known = saved.split(",").mapNotNull { item ->
            Column.entries.find { it.name == item.drop(1) }?.let { ColumnChoice(it, item.startsWith("+")) }
        }.distinctBy { it.column }
        val missing = Column.entries.filter { column -> known.none { it.column == column } }
        return known + missing.map { ColumnChoice(it, false) }
    }

    fun save(context: Context, choices: List<ColumnChoice>) {
        val text = choices.joinToString(",") { (if (it.shown) "+" else "-") + it.column.name }
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, text).apply()
    }

    fun shown(choices: List<ColumnChoice>): List<Column> = choices.filter { it.shown }.map { it.column }
}
