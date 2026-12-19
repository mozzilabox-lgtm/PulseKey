package com.pulsekey

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView

class SettingsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("pulsekey", Context.MODE_PRIVATE) }
    private val themes = listOf("material", "obsidian", "midnight", "graphite", "abyss", "iron", "thunder", "trans", "doom", "code", "sakura", "ice")
    private val themeNames = listOf("Material You", "Obsidian", "Midnight", "Graphite", "Abyss", "Iron-Tech", "Thunder", "Mecha", "Hellfire", "Green Code", "Sakura", "Ice")
    private lateinit var root: LinearLayout
    private var accentHue = 265
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun color(h: Float, s: Float, v: Float): Int = Color.HSVToColor(floatArrayOf(h, s, v))
    private fun accent() = color(accentHue.toFloat(), .38f, .92f)
    private fun text(value: String, size: Float = 15f, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(Color.rgb(235, 239, 250))
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(2), dp(5), dp(2), dp(5))
        }
    private fun panel(title: String, subtitle: String? = null): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(13), dp(16), dp(15))
            background = GradientDrawable().apply {
                setColor(Color.rgb(29, 34, 51)); cornerRadius = dp(23).toFloat()
                setStroke(dp(1), Color.rgb(53, 61, 83))
            }
        }
        box.addView(text(title, 18f, true))
        if (subtitle != null) box.addView(text(subtitle, 12f).apply { setTextColor(0xFFADB8D0.toInt()) })
        val lp = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
        root.addView(box, lp)
        return box
    }
    private fun caption(parent: LinearLayout, value: String) {
        parent.addView(text(value, 13f, true).apply { setTextColor(accent()) })
    }
    private fun spinner(parent: LinearLayout, title: String, items: List<String>, selected: Int, save: (Int) -> Unit) {
        parent.addView(text(title, 14f))
        val s = Spinner(this)
        s.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
        s.setSelection(selected.coerceIn(items.indices))
        s.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) { save(position) }
        }
        parent.addView(s)
    }
    private fun toggle(parent: LinearLayout, title: String, key: String, fallback: Boolean = true) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, dp(5), 0, dp(5))
        }
        row.addView(text(title).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        val sw = Switch(this).apply {
            isChecked = prefs.getBoolean(key, fallback)
            thumbTintList = android.content.res.ColorStateList.valueOf(accent())
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
        }
        row.addView(sw)
        parent.addView(row)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentHue = prefs.getInt("accentHue", 265).coerceIn(0, 360)
        window.statusBarColor = Color.rgb(16, 19, 30)
        window.navigationBarColor = Color.rgb(16, 19, 30)
        window.decorView.setBackgroundColor(Color.rgb(16, 19, 30))
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(30))
        }
        scroll.addView(root); setContentView(scroll)

        root.addView(text("PulseKey", 30f, true))
        root.addView(text("Настройки клавиатуры", 14f).apply { setTextColor(0xFFADB8D0.toInt()) })
        root.addView(text("Персонализация в стиле Material You", 12f).apply {
            setTextColor(accent()); setPadding(0, dp(4), 0, dp(17))
        })

        val appearance = panel("Внешний вид", "Цвета, темы и размеры клавиатуры")
        caption(appearance, "ТЕМА")
        spinner(appearance, "Выбери оформление", themeNames, themes.indexOf(prefs.getString("theme", "material")).coerceAtLeast(0)) { i ->
            prefs.edit().putString("theme", themes[i]).apply()
        }
        caption(appearance, "АКЦЕНТНЫЙ ЦВЕТ")
        val hueText = text("Оттенок: $accentHue°")
        appearance.addView(hueText)
        appearance.addView(SeekBar(this).apply {
            max = 360; progress = accentHue
            progressTintList = android.content.res.ColorStateList.valueOf(accent())
            thumbTintList = android.content.res.ColorStateList.valueOf(accent())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
                    accentHue = value; hueText.text = "Оттенок: $value°"
                    hueText.setTextColor(accent())
                    progressTintList = android.content.res.ColorStateList.valueOf(accent())
                    thumbTintList = android.content.res.ColorStateList.valueOf(accent())
                    if (fromUser) prefs.edit().putInt("accentHue", value).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })
        caption(appearance, "ВЫСОТА КЛАВИШ")
        val h = prefs.getInt("height", 58).coerceIn(40, 64)
        val heightText = text("$h dp")
        appearance.addView(heightText)
        appearance.addView(SeekBar(this).apply {
            max = 24; progress = h - 40
            progressTintList = android.content.res.ColorStateList.valueOf(accent())
            thumbTintList = android.content.res.ColorStateList.valueOf(accent())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
                    val v = value + 40; heightText.text = "$v dp"
                    if (fromUser) prefs.edit().putInt("height", v).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })

        val typing = panel("Ввод и исправление", "Управляй тем, как клавиатура помогает печатать")
        toggle(typing, "Автокоррекция слов", "autocorrect", true)
        toggle(typing, "Орфографические подсказки", "spellcheck", true)
        toggle(typing, "Подсказки слов", "suggestions", true)
        toggle(typing, "Мгновенное исправление известных опечаток", "instantCorrection", true)
        toggle(typing, "Автоматическая пунктуация", "punctuation", true)
        toggle(typing, "Заглавная буква в начале предложения", "autoCapitalization", true)

        val translate = panel("Переводчик", "Языковая модель (около 30 МБ) загружается по Wi-Fi один раз, затем перевод работает на устройстве без сети")
        val translationLanguages = listOf("Английский", "Русский", "Авто", "Испанский", "Немецкий", "Французский", "Китайский", "Японский", "Турецкий", "Украинский", "Итальянский", "Португальский", "Польский", "Корейский", "Арабский", "Хинди")
        spinner(translate, "Язык перевода по умолчанию", translationLanguages, translationLanguages.indexOf(prefs.getString("translatorTarget", "Английский")).coerceAtLeast(0)) { i ->
            prefs.edit().putString("translatorTarget", translationLanguages[i]).apply()
        }
        translate.addView(text("Сейчас встроенный офлайн-словарь поддерживает русский и английский. Для полноценного перевода нужен отдельный языковой пакет.", 12f).apply {
            setTextColor(0xFFADB8D0.toInt()); setPadding(0, dp(10), 0, 0)
        })

        val performance = panel("Производительность", "Настрой эффекты под мощность телефона")
        spinner(performance, "Качество анимации", listOf("Авто", "Эконом", "Баланс", "Максимум"), listOf("auto", "0", "1", "2").indexOf(prefs.getString("quality", "auto")).coerceAtLeast(0)) { i ->
            prefs.edit().putString("quality", listOf("auto", "0", "1", "2")[i]).apply()
        }
        spinner(performance, "Эффект нажатия", listOf("По теме", "Волна", "Искры", "Молния", "Без эффектов"), listOf("auto", "ring", "spark", "bolt", "none").indexOf(prefs.getString("effects", "auto")).coerceAtLeast(0)) { i ->
            prefs.edit().putString("effects", listOf("auto", "ring", "spark", "bolt", "none")[i]).apply()
        }
        toggle(performance, "Звук клавиш", "sound", true)
        toggle(performance, "Вибрация", "vibration", true)

        val privacy = panel("Конфиденциальность", "Контроль над локальными данными")
        toggle(privacy, "Сохранять историю буфера", "clipboardHistory", true)
        privacy.addView(text("PulseKey не отправляет набираемый текст на сервер для автокоррекции. Не вводи пароли и конфиденциальные данные в тестовое поле клавиатуры.", 12f).apply {
            setTextColor(0xFFADB8D0.toInt()); setPadding(0, dp(8), 0, 0)
        })

        val about = panel("О приложении")
        about.addView(text("PulseKey · настройки клавиатуры\nИзменения применяются при следующем открытии клавиатуры.", 13f).apply {
            setTextColor(0xFFADB8D0.toInt())
        })
    }
}