package app.arbotxt

import android.app.Activity
import android.app.AlertDialog
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class ColumnsDialog(
    private val activity: Activity,
    initial: List<ColumnChoice>,
    private val onDone: (List<ColumnChoice>) -> Unit,
) {
    private val choices = initial.toMutableList()
    private val rows = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

    fun show() {
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(12), 0)
        }
        content.addView(TextView(activity).apply {
            text = "Coche ce que tu veux voir, puis change l'ordre avec ▲ et ▼. " +
                "Tout en haut : juste après le nom. Tout en bas : le plus à droite."
            textSize = 13f
            setPadding(0, 0, 0, dp(8))
        })
        content.addView(rows)
        fill()
        val dialog = AlertDialog.Builder(activity)
            .setTitle("Informations à afficher")
            .setView(ScrollView(activity).apply { addView(content) })
            .setPositiveButton("Valider") { _, _ -> onDone(choices.toList()) }
            .setNegativeButton("Annuler", null)
            .setNeutralButton("Par défaut", null)
            .show()
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            choices.clear()
            choices.addAll(ColumnSettings.defaults)
            fill()
        }
    }

    private fun fill() {
        rows.removeAllViews()
        choices.forEachIndexed { i, choice ->
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(
                CheckBox(activity).apply {
                    text = choice.column.label
                    isChecked = choice.shown
                    setOnCheckedChangeListener { _, checked -> choices[i] = choices[i].copy(shown = checked) }
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
            )
            row.addView(arrow("▲", "Monter ${choice.column.label}", i > 0) { move(i, i - 1) })
            row.addView(arrow("▼", "Descendre ${choice.column.label}", i < choices.lastIndex) { move(i, i + 1) })
            rows.addView(row)
        }
    }

    private fun arrow(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit): Button =
        Button(activity).apply {
            text = symbol
            contentDescription = description
            isEnabled = enabled
            minWidth = 0
            minimumWidth = 0
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            setOnClickListener { onClick() }
        }

    private fun move(from: Int, to: Int) {
        choices.add(to, choices.removeAt(from))
        fill()
    }

    private fun dp(v: Int): Int = (v * activity.resources.displayMetrics.density).toInt()
}
