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

class SettingsActivity:Activity(){
 private val prefs by lazy{getSharedPreferences("pulsekey",Context.MODE_PRIVATE)}
 private val bg=Color.rgb(0,28,27); private val panel=Color.rgb(0,58,53); private val panel2=Color.rgb(0,75,68)
 private val mint=Color.rgb(0,225,201); private val pale=Color.rgb(196,250,242); private val muted=Color.rgb(132,183,176)
 private lateinit var page:LinearLayout
 private fun d(v:Int)=(v*resources.displayMetrics.density).toInt()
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
  r.addView(t(icon,23f,bg,true).apply{gravity=Gravity.CENTER;background=shape(mint,50);layoutParams=LinearLayout.LayoutParams(d(54),d(54)).apply{marginEnd=d(15)}})
  val col=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
  col.addView(t(title,17f,pale,true));col.addView(t(desc,13f,muted).apply{setPadding(0,d(4),0,0)})
  r.addView(col);r.addView(t("›",30f,muted));page.addView(r,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=d(3)})
 }
 private fun toggle(title:String,desc:String,key:String,icon:String){
  val r=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(d(15),d(13),d(15),d(13));background=shape(panel)}
  r.addView(t(icon,24f,bg,true).apply{gravity=Gravity.CENTER;background=shape(mint,18);layoutParams=LinearLayout.LayoutParams(d(58),d(58)).apply{marginEnd=d(14)}})
  val col=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
  col.addView(t(title,16f,pale,true));col.addView(t(desc,12f,muted))
  r.addView(col);r.addView(Switch(this).apply{isChecked=prefs.getBoolean(key,true);thumbTintList=android.content.res.ColorStateList.valueOf(pale);trackTintList=android.content.res.ColorStateList.valueOf(mint);setOnCheckedChangeListener{_,v->prefs.edit().putBoolean(key,v).apply()}})
  page.addView(r,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=d(3)})
 }
 private fun home(){page.removeAllViews();top("Expressive Keyboard",false);test()
  card("▣","Буфер обмена и GIF","История, сколько хранить,\nскриншоты в буфере, GIF"){Toast.makeText(this,"Буфер обмена",0).show()}
  heading("Отклик и расширения")
  card("▥","Вибрация и звук","Сила, длительность и\nхарактер отклика"){Toast.makeText(this,"Вибрация и звук",0).show()}
  card("✿","Плагины и моды","Скрипты, свои панели и\nкнопки, рисование поверх клавиатуры"){modules()}
  heading("Прочее")
  card("☁","Резервная копия","Экспорт и импорт настроек,\nсброс, выученные слова"){Toast.makeText(this,"Резервная копия",0).show()}
  card("ⓘ","О приложении","Версия, возможности и\nлицензии"){Toast.makeText(this,"PulseKey",0).show()}
 }
 private var exportText=""
 private fun saveExample(plugin:Boolean){
  exportText=if(plugin)"""{
 "name":"Мой плагин","version":"1.0.0","description":"Пример плагина PulseKey"
}""" else """// PulseKey мод — пример скрипта
export default { name:"Мой мод", version:"1.0.0" };
"""
  val i=Intent(Intent.ACTION_CREATE_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type=if(plugin)"application/json" else "text/javascript";putExtra(Intent.EXTRA_TITLE,if(plugin)"pulsekey-plugin-example.json" else "pulsekey-mod-example.js")}
  startActivityForResult(i,42)
 }
 private fun modules(){page.removeAllViews();top("Плагины и моды",true);test()
  card("▣","Импорт из файла",".js (мод), .zip (мод с картинками)\nили .json"){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="*/*"};startActivityForResult(i,41)}
  card("‹ ›","Сохранить пример мода (.js)","Своя панель, кнопка, реакция\nна слова и хранилище"){saveExample(false)}
  card("▤","Импорт из буфера обмена","Скопируйте JSON-мод, нажмите сюда\n— код мода и нажмите"){val cm=getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager;val v=cm.primaryClip?.getItemAt(0)?.coerceToText(this);Toast.makeText(this,if(v==null)"Буфер обмена пуст" else "Код получен. Загрузчик модов ещё не подключён.",1).show()}
  card("⬇","Сохранить пример плагина","Шаблон со всеми\nвозможностями формата"){saveExample(true)}
  heading("Мои плагины")
  toggle("ai  🌐","v2.0.2 · мод (скрипт)","mod_ai","✣")
  toggle("Питомец (Белый свет)","v2.0 · @fredgg · мод (скрипт)","mod_pet","❀")
  toggle("Оформление: Снег (Mi…","v2.0 · fredgg · мод (скрипт)","mod_snow","✣")
 }
 override fun onActivityResult(req:Int,res:Int,data:Intent?){super.onActivityResult(req,res,data);if(res!=RESULT_OK||data?.data==null)return
  if(req==42)try{contentResolver.openOutputStream(data.data!!)?.bufferedWriter()?.use{it.write(exportText)};Toast.makeText(this,"Пример сохранён",0).show()}catch(e:Exception){Toast.makeText(this,"Ошибка сохранения",0).show()}
  else if(req==41)Toast.makeText(this,"Файл выбран. Исполнение модов пока не подключено.",1).show()
 }
 override fun onCreate(saved:Bundle?){super.onCreate(saved);window.statusBarColor=bg;window.navigationBarColor=bg;window.decorView.setBackgroundColor(bg)
  val scroll=ScrollView(this);page=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(d(16),0,d(16),d(12))}
  scroll.addView(page);setContentView(scroll);home()
 }
}