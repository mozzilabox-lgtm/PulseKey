package com.pulsekey

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.*

class SettingsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("pulsekey", Context.MODE_PRIVATE) }
    private val themes = listOf("material","obsidian","midnight","graphite","abyss","iron","thunder","trans","doom","code","sakura","ice")
    private val themeNames = listOf("Material You","Obsidian","Midnight","Graphite","Abyss","Iron-Tech","Thunder","Mecha","Hellfire","Green Code","Sakura","Ice")
    private lateinit var page: LinearLayout
    private lateinit var titleView: TextView
    private var accentHue = 265
    private var selectedTab = 0
    private val ink = Color.rgb(27, 28, 35)
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun accent()=Color.HSVToColor(floatArrayOf(accentHue.toFloat(),.55f,.82f))
    private fun surface()=Color.rgb(25,27,39)
    private fun muted()=Color.rgb(164,169,190)
    private fun label(value:String,size:Float=15f,bold:Boolean=false)=TextView(this).apply {
        text=value;textSize=size;setTextColor(if(bold) Color.WHITE else muted())
        if(bold)setTypeface(typeface,Typeface.BOLD)
        setPadding(dp(2),dp(5),dp(2),dp(5))
    }
    private fun card(parent:LinearLayout,heading:String,sub:String?=null):LinearLayout {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(dp(17),dp(14),dp(17),dp(16))
            background=GradientDrawable().apply { setColor(surface());cornerRadius=dp(24).toFloat();setStroke(dp(1),Color.rgb(55,58,78)) } }
        box.addView(label(heading,18f,true))
        if(sub!=null)box.addView(label(sub,12f))
        parent.addView(box,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(12)})
        return box
    }
    private fun caption(parent:LinearLayout,s:String){parent.addView(label(s.uppercase(),11f,true).apply{setTextColor(accent());setPadding(0,dp(13),0,dp(4))})}
    private fun spinner(parent:LinearLayout,title:String,items:List<String>,selected:Int,save:(Int)->Unit){
        parent.addView(label(title,14f))
        val s=Spinner(this).apply {
            adapter=ArrayAdapter(this@SettingsActivity,android.R.layout.simple_spinner_dropdown_item,items)
            setSelection(selected.coerceIn(items.indices))
            onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
                override fun onNothingSelected(p:AdapterView<*>?){}
                override fun onItemSelected(p:AdapterView<*>?,v:View?,i:Int,id:Long){save(i)}
            }
        }
        parent.addView(s)
    }
    private fun toggle(parent:LinearLayout,title:String,key:String,default:Boolean=true){
        val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(0,dp(5),0,dp(5))}
        row.addView(label(title).apply{layoutParams=LinearLayout.LayoutParams(0,-2,1f)})
        row.addView(Switch(this).apply{
            isChecked=prefs.getBoolean(key,default)
            thumbTintList=android.content.res.ColorStateList.valueOf(accent())
            setOnCheckedChangeListener{_,v->prefs.edit().putBoolean(key,v).apply()}
        })
        parent.addView(row)
    }
    private fun slider(parent:LinearLayout,title:String,key:String,min:Int,max:Int,default:Int){
        parent.addView(label("$title: ${prefs.getInt(key,default)}"))
        val t=parent.getChildAt(parent.childCount-1) as TextView
        parent.addView(SeekBar(this).apply{
            this.max=max-min;progress=(prefs.getInt(key,default)-min).coerceIn(0,max-min)
            progressTintList=android.content.res.ColorStateList.valueOf(accent())
            thumbTintList=android.content.res.ColorStateList.valueOf(accent())
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(b:SeekBar?,v:Int,user:Boolean){val n=v+min;t.text="$title: $n";if(user){prefs.edit().putInt(key,n).apply();if(key=="accentHue"){accentHue=n; t.setTextColor(accent()); titleView.setTextColor(Color.WHITE)}}}
                override fun onStartTrackingTouch(b:SeekBar?){}
                override fun onStopTrackingTouch(b:SeekBar?){}
            })
        })
    }
    private fun showTab(index:Int){
        selectedTab=index
        val names=listOf("Обзор","Ввод","Инструменты","Моды","Система")
        titleView.text=names[index]
        page.animate().cancel();page.alpha=0f;page.translationY=dp(12).toFloat()
        page.removeAllViews()
        when(index){
            0->overview()
            1->typing()
            2->tools()
            3->modulesPage()
            4->system()
        }
        page.animate().alpha(1f).translationY(0f).setDuration(240).setInterpolator(DecelerateInterpolator()).start()
        val nav=findViewById<LinearLayout>(9001)
        for(i in 0 until nav.childCount){
            val b=nav.getChildAt(i) as TextView
            b.setTextColor(if(i==index)accent() else muted())
            b.background=if(i==index)GradientDrawable().apply{setColor(Color.rgb(48,43,73));cornerRadius=dp(18).toFloat()} else null
        }
    }
    private fun themePicker(parent:LinearLayout) {
        val palettes = listOf(
            intArrayOf(0xFF0B3836.toInt(),0xFF071F25.toInt(),0xFF16D7C2.toInt()),
            intArrayOf(0xFF111820.toInt(),0xFF273342.toInt(),0xFF91A9C7.toInt()),
            intArrayOf(0xFF101A35.toInt(),0xFF071024.toInt(),0xFF719BFF.toInt()),
            intArrayOf(0xFF303840.toInt(),0xFF151B20.toInt(),0xFFB5C0C9.toInt()),
            intArrayOf(0xFF09283B.toInt(),0xFF041521.toInt(),0xFF4CCCF0.toInt()),
            intArrayOf(0xFF30210D.toInt(),0xFF171006.toInt(),0xFFE0B54D.toInt()),
            intArrayOf(0xFF071A3B.toInt(),0xFF050D20.toInt(),0xFF67C5FF.toInt()),
            intArrayOf(0xFF182A3A.toInt(),0xFF101820.toInt(),0xFF40D9E8.toInt()),
            intArrayOf(0xFF260B12.toInt(),0xFF100609.toInt(),0xFFFF633D.toInt()),
            intArrayOf(0xFF092713.toInt(),0xFF06140A.toInt(),0xFF6DFF8A.toInt()),
            intArrayOf(0xFF3B1A32.toInt(),0xFF210D1B.toInt(),0xFFFF8FC3.toInt()),
            intArrayOf(0xFFDAF1FF.toInt(),0xFFB5DDF4.toInt(),0xFF2688C8.toInt())
        )
        val grid=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        for(start in themes.indices step 2) {
            val line=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
            for(i in start until minOf(start+2,themes.size)) {
                val p=palettes[i]
                val tile=LinearLayout(this).apply {
                    orientation=LinearLayout.VERTICAL
                    setPadding(dp(10),dp(10),dp(10),dp(10))
                    background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(p[0],p[1])).apply {
                        cornerRadius=dp(18).toFloat()
                        setStroke(dp(if(prefs.getString("theme","material")==themes[i]) 2 else 1),
                            if(prefs.getString("theme","material")==themes[i]) p[2] else Color.rgb(55,83,87))
                    }
                    layoutParams=LinearLayout.LayoutParams(0,-2,1f).apply {
                        marginEnd=dp(7); bottomMargin=dp(8)
                    }
                    addView(TextView(this@SettingsActivity).apply {
                        text=themeNames[i];textSize=13f;setTypeface(typeface,Typeface.BOLD)
                        setTextColor(if(i==11) Color.rgb(14,42,55) else Color.WHITE)
                    })
                    val keys=LinearLayout(this@SettingsActivity).apply {
                        orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL
                        setPadding(0,dp(9),0,0)
                    }
                    listOf("Q","W","E","R").forEach { letter ->
                        keys.addView(TextView(this@SettingsActivity).apply {
                            text=letter;textSize=11f;gravity=Gravity.CENTER
                            setTextColor(if(i==11) Color.rgb(14,42,55) else Color.WHITE)
                            background=GradientDrawable().apply {
                                setColor(p[2]);cornerRadius=dp(6).toFloat()
                            }
                            setPadding(dp(7),dp(6),dp(7),dp(6))
                            layoutParams=LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=dp(3)}
                        })
                    }
                    addView(keys)
                    setOnClickListener {
                        prefs.edit().putString("theme",themes[i]).apply()
                        for(j in 0 until grid.childCount) {
                            val r=grid.getChildAt(j) as LinearLayout
                            for(k in 0 until r.childCount) {
                                val v=r.getChildAt(k)
                                val idx=j*2+k;val selected=idx==i
                                val pal=palettes[idx]
                                v.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(pal[0],pal[1])).apply {
                                    cornerRadius=dp(18).toFloat()
                                    setStroke(dp(if(selected)2 else 1),if(selected)pal[2] else Color.rgb(55,83,87))
                                }
                            }
                        }
                    }
                }
                line.addView(tile)
            }
            grid.addView(line)
        }
        parent.addView(grid)
    }
    private fun overview(){
        val hero=card(page,"PulseKey","Твоя клавиатура. Твои правила.")
        hero.addView(label("EXPRESSIVE  •  SMART TYPING",11f,true).apply{setTextColor(accent())})
        hero.addView(label("Неоновая бирюза, мягкие анимации и быстрый доступ к инструментам."))
        val p=card(page,"Визуальный редактор","Нажми на вариант — клавиатура применит тему")
        themePicker(p)
        caption(p,"ЦВЕТ И РАЗМЕР")
        slider(p,"Оттенок акцента","accentHue",0,360,175)
        slider(p,"Высота клавиш","height",40,64,58)
        val quick=card(page,"Быстрые настройки")
        toggle(quick,"Звук клавиш","sound")
        toggle(quick,"Вибрация","vibration")
        toggle(quick,"Анимация нажатий","keyAnimation")
    }
    private fun typing(){
        val p=card(page,"Умный ввод","Исправление опечаток и подсказки во время набора")
        toggle(p,"Автокоррекция слов","autocorrect")
        toggle(p,"Орфографические подсказки","spellcheck")
        toggle(p,"Подсказки слов","suggestions")
        toggle(p,"Мгновенное исправление опечаток","instantCorrection")
        p.addView(label("Словарь будет расширяться загружаемыми языковыми пакетами. Неизвестные слова можно сохранить как пользовательские."))
        toggle(p,"Автоматическая пунктуация","punctuation")
        toggle(p,"Заглавная буква в начале предложения","autoCapitalization")
        card(page,"Приватность ввода","Текст для исправления обрабатывается локально.")
            .addView(label("В полях пароля и конфиденциального ввода клавиатура отключает обычные подсказки."))
    }
    private fun tools(){
        val p=card(page,"Переводчик","Офлайн-перевод после загрузки языковой модели по Wi-Fi")
        val langs=listOf("Английский","Русский","Авто","Испанский","Немецкий","Французский","Китайский","Японский","Турецкий","Украинский","Итальянский","Португальский","Польский","Корейский","Арабский","Хинди")
        spinner(p,"Язык по умолчанию",langs,langs.indexOf(prefs.getString("translatorTarget","Английский")).coerceAtLeast(0)){i->prefs.edit().putString("translatorTarget",langs[i]).apply()}
        p.addView(label("Модель скачивается один раз; после загрузки перевод выполняется на устройстве."))
        val c=card(page,"Буфер обмена","Управление сохранением истории")
        toggle(c,"Сохранять историю буфера","clipboardHistory")
        c.addView(label("Закреплённые элементы можно хранить отдельно от обычной истории."))
    }
    private fun pluginItem(parent:LinearLayout, title:String, description:String, key:String, default:Boolean=true) {
        val box=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(13),dp(10),dp(13),dp(10))
            background=GradientDrawable().apply {
                setColor(Color.rgb(31,34,49)); cornerRadius=dp(17).toFloat()
                setStroke(dp(1),Color.rgb(57,60,82))
            }
        }
        val head=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        head.addView(label(title,15f,true).apply { layoutParams=LinearLayout.LayoutParams(0,-2,1f) })
        head.addView(Switch(this).apply {
            isChecked=prefs.getBoolean(key,default)
            thumbTintList=android.content.res.ColorStateList.valueOf(accent())
            setOnCheckedChangeListener { _, enabled -> prefs.edit().putBoolean(key,enabled).apply() }
        })
        box.addView(head)
        box.addView(label(description,12f))
        parent.addView(box,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(9) })
    }
    private fun modulesPage() {
        val intro=card(page,"Плагины и режимы","Встроенные модули PulseKey — включай только то, чем пользуешься")
        intro.addView(label("Модули уже входят в приложение. Переключатели управляют доступными функциями клавиатуры, а не загружают сторонние APK."))
        caption(page,"ВВОД И ПЕРСОНАЛИЗАЦИЯ")
        pluginItem(page,"Словарь и исправление","Локальный словарь, проверка орфографии и исправление опечаток","spellcheck")
        pluginItem(page,"Автокоррекция","Автоматическая замена частых опечаток","autocorrect")
        pluginItem(page,"Подсказки и продолжение фразы","Варианты слов и персональные сочетания","suggestions")
        caption(page,"ИНСТРУМЕНТЫ КЛАВИАТУРЫ")
        pluginItem(page,"Буфер обмена","История скопированного текста и закреплённые фрагменты","clipboardHistory")
        val translate=card(page,"Переводчик","Перевод выделенного или введённого текста на устройстве")
        translate.addView(label("Открывается кнопкой «Перевод» на панели клавиатуры."))
        pluginItem(page,"Анимация клавиш","Анимированные нажатия и визуальные эффекты","keyAnimation")
        pluginItem(page,"Звук клавиш","Звуковая обратная связь при нажатии","sound")
        pluginItem(page,"Вибрация","Тактильная обратная связь при нажатии","vibration")
        val note=card(page,"О совместимости","Настройки сохраняются на устройстве")
        note.addView(label("Если модуль выключен, соответствующая функция не должна отвлекать во время набора. Основные настройки доступны также во вкладках «Ввод» и «Инструменты»."))
    }
    private fun system(){
        val p=card(page,"Производительность","Баланс скорости и визуальных эффектов")
        spinner(p,"Качество анимации",listOf("Авто","Эконом","Баланс","Максимум"),listOf("auto","0","1","2").indexOf(prefs.getString("quality","auto")).coerceAtLeast(0)){i->prefs.edit().putString("quality",listOf("auto","0","1","2")[i]).apply()}
        spinner(p,"Эффект нажатия",listOf("По теме","Волна","Искры","Молния","Без эффектов"),listOf("auto","ring","spark","bolt","none").indexOf(prefs.getString("effects","auto")).coerceAtLeast(0)){i->prefs.edit().putString("effects",listOf("auto","ring","spark","bolt","none")[i]).apply()}
        val about=card(page,"PulseKey","Версия 1.0")
        about.addView(label("Material You • локальные настройки • быстрые анимации"))
        val reset=Button(this).apply{text="Сбросить настройки";setTextColor(Color.WHITE);backgroundTintList=android.content.res.ColorStateList.valueOf(accent());setOnClickListener{prefs.edit().clear().apply();accentHue=175;showTab(0);Toast.makeText(this@SettingsActivity,"Настройки сброшены",Toast.LENGTH_SHORT).show()}}
        about.addView(reset)
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        accentHue=prefs.getInt("accentHue",265).coerceIn(0,360)
        window.statusBarColor=Color.rgb(13,15,25);window.navigationBarColor=Color.rgb(13,15,25)
        window.decorView.setBackgroundColor(Color.rgb(13,15,25))
        val shell=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(10),dp(16),dp(10))}
        val top=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(4),dp(8),dp(4),dp(16))}
        top.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(58,43,105),Color.rgb(17,22,39))).apply{cornerRadius=dp(26).toFloat();setStroke(dp(1),Color.rgb(122,103,230))};top.setPadding(dp(17),dp(14),dp(17),dp(15))
        top.addView(label("PULSEKEY  •  EXPRESSIVE",11f,true).apply{setTextColor(accent())})
        titleView=label("Обзор",30f,true).apply{setTextColor(Color.WHITE)}
        top.addView(titleView);top.addView(label("Настрой клавиатуру под себя",13f))
        shell.addView(top)
        val scroll=ScrollView(this).apply{clipToPadding=false;isFillViewport=false}
        page=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        scroll.addView(page)
        shell.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val nav=LinearLayout(this).apply{id=9001;orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;setPadding(dp(4),dp(8),dp(4),dp(4))}
        listOf("⌂\nОбзор","✎\nВвод","⇄\nИнструменты","✧\nМоды","⚙\nСистема").forEachIndexed{i,n->
            val b=TextView(this).apply{text=n;textSize=12f;gravity=Gravity.CENTER;setPadding(dp(4),dp(8),dp(4),dp(8));layoutParams=LinearLayout.LayoutParams(0,-2,1f);setOnClickListener{showTab(i)}}
            nav.addView(b)
        }
        shell.addView(nav);setContentView(shell);showTab(0)
    }
}
