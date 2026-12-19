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
    private fun surface()=Color.rgb(35,36,45)
    private fun muted()=Color.rgb(180,181,194)
    private fun label(value:String,size:Float=15f,bold:Boolean=false)=TextView(this).apply {
        text=value;textSize=size;setTextColor(if(bold) Color.WHITE else muted())
        if(bold)setTypeface(typeface,Typeface.BOLD)
        setPadding(dp(2),dp(5),dp(2),dp(5))
    }
    private fun card(parent:LinearLayout,heading:String,sub:String?=null):LinearLayout {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(dp(17),dp(14),dp(17),dp(16))
            background=GradientDrawable().apply { setColor(surface());cornerRadius=dp(24).toFloat();setStroke(dp(1),Color.rgb(57,58,70)) } }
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
        val names=listOf("Обзор","Ввод","Инструменты","Система")
        titleView.text=names[index]
        page.animate().cancel();page.alpha=0f;page.translationY=dp(12).toFloat()
        page.removeAllViews()
        when(index){
            0->overview()
            1->typing()
            2->tools()
            else->system()
        }
        page.animate().alpha(1f).translationY(0f).setDuration(240).setInterpolator(DecelerateInterpolator()).start()
        val nav=findViewById<LinearLayout>(9001)
        for(i in 0 until nav.childCount){
            val b=nav.getChildAt(i) as TextView
            b.setTextColor(if(i==index)accent() else muted())
            b.background=if(i==index)GradientDrawable().apply{setColor(Color.rgb(54,48,70));cornerRadius=dp(18).toFloat()} else null
        }
    }
    private fun overview(){
        val hero=card(page,"PulseKey","Твоя клавиатура. Твои правила.")
        hero.addView(label("MATERIAL YOU  •  PERSONAL SPACE",11f,true).apply{setTextColor(accent())})
        hero.addView(label("Настрой внешний вид, цвет и ощущения от каждого нажатия."))
        val p=card(page,"Оформление","Выбери тему и настрой собственную палитру")
        spinner(p,"Тема клавиатуры",themeNames,themes.indexOf(prefs.getString("theme","material")).coerceAtLeast(0)){i->prefs.edit().putString("theme",themes[i]).apply()}
        caption(p,"ЦВЕТ И РАЗМЕР")
        slider(p,"Оттенок Material You","accentHue",0,360,265)
        slider(p,"Высота клавиш","height",40,64,58)
        val quick=card(page,"Быстрые настройки")
        toggle(quick,"Звук клавиш","sound")
        toggle(quick,"Вибрация","vibration")
    }
    private fun typing(){
        val p=card(page,"Умный ввод","Настрой помощь при наборе текста")
        toggle(p,"Автокоррекция слов","autocorrect")
        toggle(p,"Орфографические подсказки","spellcheck")
        toggle(p,"Подсказки слов","suggestions")
        toggle(p,"Мгновенное исправление опечаток","instantCorrection")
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
    private fun system(){
        val p=card(page,"Производительность","Баланс скорости и визуальных эффектов")
        spinner(p,"Качество анимации",listOf("Авто","Эконом","Баланс","Максимум"),listOf("auto","0","1","2").indexOf(prefs.getString("quality","auto")).coerceAtLeast(0)){i->prefs.edit().putString("quality",listOf("auto","0","1","2")[i]).apply()}
        spinner(p,"Эффект нажатия",listOf("По теме","Волна","Искры","Молния","Без эффектов"),listOf("auto","ring","spark","bolt","none").indexOf(prefs.getString("effects","auto")).coerceAtLeast(0)){i->prefs.edit().putString("effects",listOf("auto","ring","spark","bolt","none")[i]).apply()}
        val about=card(page,"PulseKey","Версия 1.0")
        about.addView(label("Material You • локальные настройки • быстрые анимации"))
        val reset=Button(this).apply{text="Сбросить настройки";setTextColor(Color.WHITE);backgroundTintList=android.content.res.ColorStateList.valueOf(accent());setOnClickListener{prefs.edit().clear().apply();accentHue=265;showTab(0);Toast.makeText(this@SettingsActivity,"Настройки сброшены",Toast.LENGTH_SHORT).show()}}
        about.addView(reset)
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        accentHue=prefs.getInt("accentHue",265).coerceIn(0,360)
        window.statusBarColor=Color.rgb(20,20,27);window.navigationBarColor=Color.rgb(20,20,27)
        window.decorView.setBackgroundColor(Color.rgb(20,20,27))
        val shell=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(10),dp(16),dp(10))}
        val top=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(4),dp(8),dp(4),dp(16))}
        top.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(43,35,62),Color.rgb(24,25,34))).apply{cornerRadius=dp(26).toFloat();setStroke(dp(1),Color.rgb(72,61,95))};top.setPadding(dp(17),dp(14),dp(17),dp(15))\n        top.addView(label("PULSEKEY  •  EXPRESSIVE",11f,true).apply{setTextColor(accent())})
        titleView=label("Обзор",30f,true).apply{setTextColor(Color.WHITE)}
        top.addView(titleView);top.addView(label("Настрой клавиатуру под себя",13f))
        shell.addView(top)
        val scroll=ScrollView(this).apply{clipToPadding=false;isFillViewport=false}
        page=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        scroll.addView(page)
        shell.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val nav=LinearLayout(this).apply{id=9001;orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;setPadding(dp(4),dp(8),dp(4),dp(4))}
        listOf("⌂\nОбзор","✎\nВвод","⇄\nИнструменты","⚙\nСистема").forEachIndexed{i,n->
            val b=TextView(this).apply{text=n;textSize=12f;gravity=Gravity.CENTER;setPadding(dp(4),dp(8),dp(4),dp(8));layoutParams=LinearLayout.LayoutParams(0,-2,1f);setOnClickListener{showTab(i)}}
            nav.addView(b)
        }
        shell.addView(nav);setContentView(shell);showTab(0)
    }
}
