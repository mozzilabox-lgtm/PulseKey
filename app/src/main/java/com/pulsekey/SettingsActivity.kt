package com.pulsekey

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView

class SettingsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("pulsekey", Context.MODE_PRIVATE) }
    private val themes = listOf("material", "iron", "thunder", "trans", "doom", "obsidian", "midnight", "graphite", "abyss", "green", "sakura", "ice")
    private val themeNames = listOf("Material You", "Iron-Tech", "Thunder", "Mecha", "Hellfire", "Obsidian", "Midnight", "Graphite", "Abyss", "Green Code", "Sakura", "Ice")
    private lateinit var root: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun label(text: String, size: Float = 16f): TextView = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(Color.WHITE)
        setPadding(dp(4), dp(12), dp(4), dp(8))
    }
    private fun section(text: String) { root.addView(label(text, 20f)) }
    private fun spinner(items: List<String>, selected: Int, onPick: (Int) -> Unit) {
        val s = Spinner(this)
        s.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
        s.setSelection(selected.coerceIn(items.indices))
        s.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) { onPick(position) }
        }
        root.addView(s)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(10, 13, 22)
        window.navigationBarColor = Color.rgb(10, 13, 22)
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(28))
            setBackgroundColor(Color.rgb(15, 19, 31))
        }
        scroll.addView(root); setContentView(scroll)
        root.addView(label("PulseKey", 28f))
        root.addView(label("Настройки клавиатуры", 14f).apply { setTextColor(0xFF9CAAC4.toInt()) })
        section("Внешний вид")
        root.addView(label("Тема"))
        val currentTheme = prefs.getString("theme", "material") ?: "material"
        spinner(themeNames, themes.indexOf(currentTheme).coerceAtLeast(0)) { i -> prefs.edit().putString("theme", themes[i]).apply() }
        root.addView(label("Высота клавиш"))
        val heightText = label("${prefs.getInt("height", 58)} dp")
        root.addView(heightText)
        root.addView(SeekBar(this).apply {
            max = 24; progress = prefs.getInt("height", 58) - 40
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val v = progress + 40; heightText.text = "$v dp"; prefs.edit().putInt("height", v).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })
        section("Производительность")
        root.addView(label("Качество анимации"))
        val qualities = listOf("Авто", "Эконом", "Баланс", "Максимум")
        val qualityValues = listOf("auto", "0", "1", "2")
        spinner(qualities, qualityValues.indexOf(prefs.getString("quality", "auto")).coerceAtLeast(0)) { i -> prefs.edit().putString("quality", qualityValues[i]).apply() }
        section("Эффекты")
        root.addView(label("Эффект нажатия"))
        val effects = listOf("По теме", "Волна", "Искры", "Молния", "Без эффектов")
        val effectValues = listOf("auto", "ring", "spark", "bolt", "none")
        spinner(effects, effectValues.indexOf(prefs.getString("effects", "auto")).coerceAtLeast(0)) { i -> prefs.edit().putString("effects", effectValues[i]).apply() }
        root.addView(label("Изменения применятся при следующем открытии клавиатуры.", 13f).apply {
            setTextColor(0xFF9CAAC4.toInt()); setPadding(0, dp(22), 0, dp(8))
        })
    }
}
