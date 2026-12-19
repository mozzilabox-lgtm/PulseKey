package com.pulsekey
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import org.json.JSONObject
import java.io.File

class SettingsActivity:Activity(){
 private val prefs by lazy{getSharedPreferences("pulsekey",Context.MODE_PRIVATE)}
 private val bg=Color.rgb(13,9,25); private val panel=Color.rgb(31,22,52); private val panel2=Color.rgb(48,32,78)
 private val accent=Color.rgb(151,105,255); private val pale=Color.rgb(239,229,255); private val muted=Color.rgb(174,157,202)
 private lateinit var page:LinearLayout
 private var previewShell:LinearLayout?=null
 private var previewSpace:TextView?=null
 private val previewKeys=mutableListOf<TextView>()
 private fun d(v:Int)=(v*resources.displayMetrics.density).toInt()
 private fun notifyKeyboard(){sendBroadcast(Intent("com.pulsekey.SETTINGS_CHANGED").setPackage(packageName))}
 private fun refreshPreview(){
  val hue=prefs.getInt("accentHue",265).coerceIn(0,360);val h=hue.toFloat()
  val accentColor=Color.HSVToColor(floatArrayOf(h,0.48f,1f));val surface=Color.HSVToColor(floatArrayOf(h,0.30f,0.20f));val key=Color.HSVToColor(floatArrayOf(h,0.22f,0.34f))
  previewShell?.background=shape(surface,26);previewKeys.forEach{v->v.background=shape(if(v.tag=="accent")accentColor else key,12);val lp=v.layoutParams;if(lp!=null){lp.height=d((prefs.getInt("height",58)-20).coerceAtLeast(30));v.layoutParams=lp}}
  previewSpace?.background=shape(accentColor,14)
 }
 private fun shape(c:Int,r:Int=22,stroke:Int=0)=GradientDrawable().apply{setColor(c);cornerRadius=d(r).toFloat();if(stroke!=0)setStroke(d(1),stroke)}
 private fun t(s:String,z:Float=15f,c:Int=pale,b:Boolean=false)=TextView(this).apply{text=s;textSize=z;setTextColor(c);if(b)setTypeface(typeface,Typeface.BOLD);setPadding(0,d(2),0,d(2))}
 private fun heading(s:String){page.addView(t(s,16f,pale,true).apply{setPadding(d(13),d(18),0,d(9))})}
 private fun top(s:String,back:Boolean){val r=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(0,d(22),0,d(18))}
  if(back)r.addView(t("‹",38f,pale,true).apply{gravity=Gravity.CENTER;background=shape(panel2,50);layoutParams=LinearLayout.LayoutParams(d(54),d(54)).apply{marginEnd=d(12)};setOnClickListener{home()}})
  r.addView(t(s,25f,pale,true));page.addView(r)}
 private fun test(){val e=EditText(this).apply{hint="▦   Проверьте клавиатуру здесь...";setHintTextColor(muted);setTextColor(pale);textSize=16f;setPadding(d(18),d(16),d(18),d(16));background=shape(bg,40,muted);isSingleLine=true}
  page.addView(e,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=d(8)})}
 private fun card(icon:String,title:String,desc:String,click:()->Unit){
  val r=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(d(15),d(16),d(15),d(16));background=shape(panel);setOnClickListener{click()}}
  r.addView(t(icon,23f,bg,true).apply{gravity=Gravity.CENTER;background=shape(accent,50);layoutParams=LinearLayout.LayoutParams(d(54),d(54)).apply{marginEnd=d(15)}})
  val col=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
  col.addView(t(title,17f,pale,true));col.addView(t(desc,13f,muted).apply{setPadding(0,d(4),0,0)})
  r.addView(col);r.addView(t("›",30f,muted));page.addView(r,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=d(3)})
 }
 private fun switchRow(title:String,desc:String,key:String,default:Boolean=true){
  val r=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(d(14),d(12),d(14),d(12));background=shape(panel)}
  val col=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
  col.addView(t(title,16f,pale,true));col.addView(t(desc,12f,muted))
  r.addView(col);r.addView(Switch(this).apply{isChecked=prefs.getBoolean(key,default);thumbTintList=android.content.res.ColorStateList.valueOf(pale);trackTintList=android.content.res.ColorStateList.valueOf(accent);setOnCheckedChangeListener{_,v->prefs.edit().putBoolean(key,v).apply();notifyKeyboard()}})
  page.addView(r,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=d(4)})
 }
 private fun slider(title:String,key:String,min:Int,max:Int,def:Int,suffix:String){
  val label=t("$title: ${prefs.getInt(key,def)}$suffix",14f,pale,true).apply{setPadding(d(8),d(12),0,d(2))}
  page.addView(label)
  page.addView(SeekBar(this).apply{this.max=max-min;progress=(prefs.getInt(key,def)-min).coerceIn(0,max-min);progressTintList=android.content.res.ColorStateList.valueOf(accent);thumbTintList=android.content.res.ColorStateList.valueOf(pale)
   setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
    override fun onProgressChanged(s:SeekBar?,v:Int,user:Boolean){label.text="$title: ${v+min}$suffix";if(user){prefs.edit().putInt(key,v+min).apply();notifyKeyboard();if(key=="accentHue"||key=="height")refreshPreview()}}
    override fun onStartTrackingTouch(s:SeekBar?){}
    override fun onStopTrackingTouch(s:SeekBar?){}
   })})
 }
 private fun choices(title:String,key:String,values:List<Pair<String,String>>,fallback:String){
  page.addView(t(title,15f,pale,true).apply{setPadding(d(8),d(14),0,d(6))})
  val wrap=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
  val current=prefs.getString(key,fallback)
  values.chunked(2).forEach{pair->
   val line=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
   pair.forEach{(label,value)->val b=Button(this).apply{text=label;textSize=12f;isAllCaps=false;setTextColor(if(current==value)bg else pale);background=shape(if(current==value)accent else panel2,16);setOnClickListener{prefs.edit().putString(key,value).apply();notifyKeyboard();when(key){"theme","effects"->themePage();"keyAnimationStyle"->themePage();else->soundPage()}}}
    line.addView(b,LinearLayout.LayoutParams(0,d(44),1f).apply{marginEnd=d(5);bottomMargin=d(5)})}
   if(pair.size==1)line.addView(Space(this),LinearLayout.LayoutParams(0,d(44),1f))
   wrap.addView(line)
  }
  page.addView(wrap)
 }
 private fun home(){page.removeAllViews();top("Expressive Keyboard",false);test()
  card("▣","Буфер обмена и GIF","История, закреплённые фрагменты и GIF"){Toast.makeText(this,"Буфер обмена доступен на панели клавиатуры",Toast.LENGTH_LONG).show()}
  heading("Отклик и расширения")
  card("▥","Вибрация и звук","Сила, длительность и характер отклика"){soundPage()}
  card("✿","Плагины и моды","Импорт скриптов, свои панели и кнопки"){modules()}
  heading("Оформление и функции")
  card("◈","Тема и оформление","Темы, цвет, высота и эффекты клавиш"){themePage()}
  card("⌨","Функции кнопок","Автозамена, подсказки, пунктуация и регистр"){buttonPage()}
  heading("Прочее")
  card("☁","Резервная копия","Экспорт и импорт настроек, выученные слова"){backupPage()}
  card("ⓘ","О приложении","Версия, возможности и лицензии"){page.removeAllViews();top("О приложении",true);page.addView(t("PulseKey · Expressive Keyboard\nНастройки клавиатуры и локальные функции.",15f,muted))}
 }
 private fun themePreview(){
  previewKeys.clear()
  val hue=prefs.getInt("accentHue",265).coerceIn(0,360)
  val accent=Color.HSVToColor(floatArrayOf(hue.toFloat(),0.48f,1f))
  val surface=Color.HSVToColor(floatArrayOf(hue.toFloat(),0.30f,0.20f))
  val shell=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(d(12),d(14),d(12),d(12));background=shape(surface,26)}
  shell.addView(t("ПРЕДПРОСМОТР · PULSEKEY",11f,muted,true))
  shell.addView(t("Привет! Как дела?  ✦",17f,pale,true).apply{setPadding(d(4),d(10),0,d(12))})
  listOf("й ц у к е н г ш щ з х","ф ы в а п р о л д ж э","⇧ я ч с м и т ь б ю ⌫").forEach{row->
   val line=LinearLayout(this).apply{gravity=Gravity.CENTER;orientation=LinearLayout.HORIZONTAL}
   row.split(" ").forEach{key->
    val keyView=TextView(this).apply{text=key;textSize=if(key.length>1)11f else 15f;gravity=Gravity.CENTER;setTextColor(pale);tag=if(key=="⇧"||key=="⌫")"accent" else "key";background=shape(if(tag=="accent")accent else Color.HSVToColor(floatArrayOf(hue.toFloat(),0.22f,0.34f)),12);elevation=d(2).toFloat()};previewKeys.add(keyView)
    line.addView(keyView,LinearLayout.LayoutParams(0,d(38),1f).apply{marginStart=d(2);marginEnd=d(2)})
   }
   shell.addView(line,LinearLayout.LayoutParams(-1,-2).apply{topMargin=d(5)})
  }
  val space=TextView(this).apply{text="☺        ,        Русский        ↵";gravity=Gravity.CENTER;textSize=12f;setTextColor(pale);background=shape(accent,14);setPadding(0,d(10),0,d(10))};previewShell=shell;previewSpace=space
  shell.addView(space,LinearLayout.LayoutParams(-1,-2).apply{topMargin=d(7)})
  page.addView(shell,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=d(12);topMargin=d(6)});refreshPreview()
 }
 private fun themePage(){page.removeAllViews();top("Тема и оформление",true)
  choices("Цветовая тема","theme",listOf("Material" to "material","Iron-Tech" to "iron","Thunder" to "thunder","Mecha" to "trans","Hellfire" to "doom","Obsidian" to "obsidian","Midnight" to "midnight","Graphite" to "graphite","Abyss" to "abyss"),"material")
  themePreview()
  slider("Оттенок акцента","accentHue",0,360,265,"°")
  slider("Высота клавиш","height",40,64,58," px")
  switchRow("Анимация клавиш","Включить анимацию нажатия","keyAnimation",true)
  choices("Эффект нажатия","effects",listOf("Авто" to "auto","Без эффекта" to "none","Случайный" to "rnd","Рябь" to "ripple","Неон" to "neon","Искры" to "spark","Звёзды" to "stars","Пузыри" to "bubble","Конфетти" to "confetti","Пиксели" to "pixel","Сердца" to "heart","Снег" to "snow","Сакура" to "sakura","Ноты" to "notes","Глитч" to "glitch"),"auto")
  switchRow("Звук клавиш","Звуковой отклик при печати","sound",true)
  switchRow("Вибрация клавиш","Тактильный отклик при печати","vibration",true)
  choices("Стиль анимации клавиш","keyAnimationStyle",listOf("Авто" to "auto","Сжатие" to "press","Пружина" to "jelly","Всплытие" to "pop","Свечение" to "glow","Наклон" to "tilt","Вращение" to "spin","Встряска" to "shake","Без анимации" to "none"),"auto")
 }
 private fun soundPage(){page.removeAllViews();top("Вибрация и звук",true)
  switchRow("Звук клавиш","Звуковой отклик при печати","sound",true)
  slider("Громкость звука","soundVolume",0,100,80,"%")
  switchRow("Вибрация клавиш","Тактильный отклик при печати","vibration",true)
  slider("Сила вибрации","vibrationStrength",1,255,140," / 255")
  slider("Длительность вибрации","vibrationDuration",5,80,18," мс")
 }
 private fun buttonPage(){page.removeAllViews();top("Функции кнопок",true)
  switchRow("Автозамена","Исправлять опечатки при пробеле","autocorrect",true)
  switchRow("Проверка орфографии","Подбирать правильное написание","spellcheck",true)
  switchRow("Подсказки слов","Показывать варианты над клавиатурой","suggestions",true)
  switchRow("Мгновенное исправление","Исправлять очевидные опечатки сразу","instantCorrection",true)
  switchRow("Автопунктуация","Добавлять знаки препинания","punctuation",true)
  switchRow("Автозаглавные","Заглавная буква в начале предложения","autoCapitalization",true)
  switchRow("История буфера","Сохранять скопированный текст","clipboardHistory",true)
 }
 private fun modules(){page.removeAllViews();top("Плагины и моды",true);test()
  card("▣","Импорт из файла",".js, .zip или .json"){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="*/*"};startActivityForResult(i,41)}
  card("‹ ›","Сохранить пример мода (.js)","Шаблон пользовательского скрипта"){saveExample(false)}
  card("▤","Импорт из буфера обмена","Сохранить скопированный скрипт"){val cm=getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager;val v=cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString();if(v.isNullOrBlank())Toast.makeText(this,"Буфер обмена пуст",0).show() else try{val dir=File(filesDir,"plugins");dir.mkdirs();File(dir,"clipboard-${System.currentTimeMillis()}.js").writeText(v);Toast.makeText(this,"Скрипт сохранён в хранилище приложения. Исполнитель модов пока не подключён.",Toast.LENGTH_LONG).show()}catch(e:Exception){Toast.makeText(this,"Не удалось сохранить скрипт",0).show()}}
  card("⬇","Сохранить пример плагина","Шаблон JSON-плагина"){saveExample(true)}
  heading("Состояние расширений")
  page.addView(t("Импортированные JS-файлы сохраняются локально. Без безопасного исполнителя они не запускаются и не влияют на клавиатуру. Переключатели отключённых модов убраны, чтобы не создавать видимость работающих функций.",13f,muted))
 }
 private fun backupPage(){page.removeAllViews();top("Резервная копия",true)
  card("⬆","Экспорт настроек","Сохранить настройки в JSON"){exportBackup()}
  card("⬇","Импорт настроек","Загрузить настройки из JSON"){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="application/json"};startActivityForResult(i,43)}
  card("↺","Сбросить настройки","Вернуть параметры по умолчанию"){prefs.edit().clear().apply();notifyKeyboard();Toast.makeText(this,"Настройки сброшены.",Toast.LENGTH_LONG).show()}
 }
 private var exportText=""
 private fun exportBackup(){exportText=JSONObject(prefs.all).toString(2);val i=Intent(Intent.ACTION_CREATE_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="application/json";putExtra(Intent.EXTRA_TITLE,"pulsekey-settings.json")};startActivityForResult(i,42)}
 private fun saveExample(plugin:Boolean){exportText=if(plugin)"""{"name":"Мой плагин","version":"1.0.0","description":"Пример плагина PulseKey"}""" else """// PulseKey мод — пример скрипта
export default { name:"Мой мод", version:"1.0.0" };
"""
  val i=Intent(Intent.ACTION_CREATE_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type=if(plugin)"application/json" else "text/javascript";putExtra(Intent.EXTRA_TITLE,if(plugin)"pulsekey-plugin-example.json" else "pulsekey-mod-example.js")};startActivityForResult(i,42)
 }
 override fun onActivityResult(req:Int,res:Int,data:Intent?){super.onActivityResult(req,res,data);if(res!=RESULT_OK||data?.data==null)return
  try{
   if(req==42){contentResolver.openOutputStream(data.data!!)?.bufferedWriter()?.use{it.write(exportText)};Toast.makeText(this,"Файл сохранён",0).show()}
   else if(req==41){val name=File(data.data!!.lastPathSegment?: "import-${System.currentTimeMillis()}").name;val dir=File(filesDir,"plugins");dir.mkdirs();val target=File(dir,name);contentResolver.openInputStream(data.data!!)?.use{input->target.outputStream().use{input.copyTo(it)}};Toast.makeText(this,"Файл сохранён: ${target.name}. Автоматическое исполнение модов не включено.",Toast.LENGTH_LONG).show()}
   else if(req==43){val raw=contentResolver.openInputStream(data.data!!)?.bufferedReader()?.use{it.readText()}?:throw IllegalStateException();val obj=JSONObject(raw);val edit=prefs.edit();val keys=obj.keys();while(keys.hasNext()){val k=keys.next();when(val v=obj.get(k)){is Boolean->edit.putBoolean(k,v);is Int->edit.putInt(k,v);is Long->edit.putLong(k,v);is Double->edit.putFloat(k,v.toFloat());is String->edit.putString(k,v)}};edit.apply();notifyKeyboard();Toast.makeText(this,"Настройки импортированы.",Toast.LENGTH_LONG).show()}
  }catch(e:Exception){Toast.makeText(this,"Не удалось импортировать файл: ${e.message}",Toast.LENGTH_LONG).show()}
 }
 override fun onCreate(saved:Bundle?){super.onCreate(saved);window.statusBarColor=bg;window.navigationBarColor=bg;window.decorView.setBackgroundColor(bg)
  val scroll=ScrollView(this);page=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(d(16),0,d(16),d(12))}
  scroll.addView(page);setContentView(scroll);home()
 }
}