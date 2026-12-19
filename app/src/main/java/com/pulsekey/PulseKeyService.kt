package com.pulsekey

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import org.json.JSONObject
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.nl.languageid.LanguageIdentification
import java.util.concurrent.Callable
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

class PulseKeyService : InputMethodService() {

    private val main = Handler(Looper.getMainLooper())
    private var web: WebView? = null
    private var box: FrameLayout? = null
    private var heightDp = 350
    @Volatile private var pageLoaded = false
    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: android.content.Intent?) {
            if (pageLoaded) main.post { js("window.PK&&PK.refreshSettings();window.PK&&PK.ready&&PK.ready()") }
        }
    }

    // Time of the last edit made by the keyboard itself; the field's own reports are ignored right after it.
    @Volatile private var lastOwnEdit = 0L
    @Volatile private var imeOptions = 0

    private val push = Runnable { pushState() }

    private fun prefs() = getSharedPreferences("pulsekey", Context.MODE_PRIVATE)

    private fun px(dp: Int) = (dp * resources.displayMetrics.density).toInt()

    // Bridge calls arrive on a WebView thread; field access must happen on the main thread.
    private fun <T> onMain(default: T, block: () -> T): T {
        if (Looper.myLooper() == Looper.getMainLooper()) return block()
        val task = FutureTask<T>(Callable<T> { block() })
        main.post(task)
        return try {
            task.get(500, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            default
        }
    }

    private fun schedulePush(delayMs: Long) {
        main.removeCallbacks(push)
        main.postDelayed(push, delayMs)
    }

    private fun ownEdit() {
        lastOwnEdit = SystemClock.uptimeMillis()
    }

    private fun js(code: String) {
        web?.evaluateJavascript(code, null)
    }

    // Tells the page what the current field looks like so it can mirror the text before the cursor.
    private fun pushState() {
        val ic = currentInputConnection
        val before = ic?.getTextBeforeCursor(120, 0)?.toString() ?: ""
        val type = currentInputEditorInfo?.inputType ?: 0
        val cls = type and InputType.TYPE_MASK_CLASS
        val variation = type and InputType.TYPE_MASK_VARIATION
        val isText = cls == InputType.TYPE_CLASS_TEXT
        val secret = isText && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI
            )
        val noSuggestions = isText && (type and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        val numeric = cls == InputType.TYPE_CLASS_NUMBER ||
            cls == InputType.TYPE_CLASS_PHONE ||
            cls == InputType.TYPE_CLASS_DATETIME
        val state = JSONObject()
            .put("plain", !isText || secret || noSuggestions)
            .put("num", numeric)
            .put("text", before)
        js("window.PK&&PK.start($state)")
    }

    inner class Bridge {
        @JavascriptInterface
        fun translate(text: String, targetName: String) {
            val value = text.take(5000)
            if (value.isBlank()) {
                main.post { js("window.PK&&PK.translationStatus('Сначала введи текст')") }
                return
            }
            val targetTag = when (targetName) {
                "Русский" -> "ru"
                "Английский" -> "en"
                "Испанский" -> "es"
                "Немецкий" -> "de"
                "Французский" -> "fr"
                "Китайский" -> "zh"
                "Японский" -> "ja"
                "Турецкий" -> "tr"
                "Украинский" -> "uk"
                "Итальянский" -> "it"
                "Португальский" -> "pt"
                "Польский" -> "pl"
                "Корейский" -> "ko"
                "Арабский" -> "ar"
                "Хинди" -> "hi"
                else -> "auto"
            }
            main.post { js("window.PK&&PK.translationStatus('Определяю язык…')") }
            val identifier = LanguageIdentification.getClient()
            identifier.identifyLanguage(value)
                .addOnSuccessListener { detected ->
                    val sourceTag = if (detected == "und") {
                        if (Regex("[а-яё]", RegexOption.IGNORE_CASE).containsMatchIn(value)) "ru" else "en"
                    } else detected
                    val finalTargetTag = if (targetTag == "auto") {
                        if (sourceTag == "ru") "en" else "ru"
                    } else targetTag
                    val source = TranslateLanguage.fromLanguageTag(sourceTag)
                    val target = TranslateLanguage.fromLanguageTag(finalTargetTag)
                    if (source == null || target == null) {
                        main.post { js("window.PK&&PK.translationStatus('Язык не поддерживается')") }
                        identifier.close()
                        return@addOnSuccessListener
                    }
                    if (source == target) {
                        main.post { js("window.PK&&PK.translationResult(" + JSONObject.quote(value) + ")") }
                        identifier.close()
                        return@addOnSuccessListener
                    }
                    main.post { js("window.PK&&PK.translationStatus('Подготавливаю языковую модель…')") }
                    val translator = Translation.getClient(
                        TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build()
                    )
                    translator.downloadModelIfNeeded(DownloadConditions.Builder().requireWifi().build())
                        .addOnSuccessListener {
                            main.post { js("window.PK&&PK.translationStatus('Перевожу на устройстве…')") }
                            translator.translate(value)
                                .addOnSuccessListener { result ->
                                    main.post { js("window.PK&&PK.translationResult(" + JSONObject.quote(result) + ")") }
                                    translator.close()
                                    identifier.close()
                                }
                                .addOnFailureListener {
                                    main.post { js("window.PK&&PK.translationStatus('Не удалось перевести этот текст')") }
                                    translator.close()
                                    identifier.close()
                                }
                        }
                        .addOnFailureListener {
                            main.post { js("window.PK&&PK.translationStatus('Для первого перевода подключись к Wi-Fi: языковая модель скачивается один раз. После загрузки перевод работает офлайн.')") }
                            translator.close()
                            identifier.close()
                        }
                }
                .addOnFailureListener {
                    main.post { js("window.PK&&PK.translationStatus('Не удалось определить язык текста')") }
                    identifier.close()
                }
        }

        @JavascriptInterface
        fun getSettings(): String = onMain("{}") {
            val p = prefs()
            JSONObject().put("theme", p.getString("theme", "material"))
                .put("height", p.getInt("height", 58))
                .put("quality", p.getString("quality", "auto"))
                .put("effects", p.getString("effects", "auto"))
                .put("spellcheck", p.getBoolean("spellcheck", true))
                .put("autocorrect", p.getBoolean("autocorrect", true))
                .put("suggestions", p.getBoolean("suggestions", true))
                .put("instantCorrection", p.getBoolean("instantCorrection", true))
                .put("keyAnimation", p.getBoolean("keyAnimation", true))
                .put("keyAnimationStyle", p.getString("keyAnimationStyle", "auto"))
                .put("sound", p.getBoolean("sound", true))
                .put("vibration", p.getBoolean("vibration", true))
                .put("clipboardHistory", p.getBoolean("clipboardHistory", true))
                .put("punctuation", p.getBoolean("punctuation", true))
                .put("autoCapitalization", p.getBoolean("autoCapitalization", true))
                .put("translatorTarget", p.getString("translatorTarget", "Английский"))
                .put("accentHue", p.getInt("accentHue", 265))
                .put("soundVolume", p.getInt("soundVolume", 80))
                .put("vibrationStrength", p.getInt("vibrationStrength", 140))
                .put("vibrationDuration", p.getInt("vibrationDuration", 18)).toString()
        }
        @JavascriptInterface
        fun saveSettings(json: String) {
            try {
                val o = JSONObject(json)
                prefs().edit().putString("theme", o.optString("theme", "material"))
                    .putInt("height", o.optInt("height", 58).coerceIn(40, 64))
                    .putString("quality", o.optString("quality", "auto"))
                    .putString("effects", o.optString("effects", "auto"))
                    .putBoolean("spellcheck", o.optBoolean("spellcheck", true))
                    .putBoolean("autocorrect", o.optBoolean("autocorrect", true))
                    .putBoolean("suggestions", o.optBoolean("suggestions", true))
                    .putBoolean("instantCorrection", o.optBoolean("instantCorrection", true))
                    .putBoolean("keyAnimation", o.optBoolean("keyAnimation", true))
                    .putString("keyAnimationStyle", o.optString("keyAnimationStyle", "auto"))
                    .putBoolean("sound", o.optBoolean("sound", true))
                    .putBoolean("vibration", o.optBoolean("vibration", true))
                    .putBoolean("clipboardHistory", o.optBoolean("clipboardHistory", true))
                    .putBoolean("punctuation", o.optBoolean("punctuation", true))
                    .putBoolean("autoCapitalization", o.optBoolean("autoCapitalization", true))
                    .putString("translatorTarget", o.optString("translatorTarget", "Английский"))
                    .putInt("accentHue", o.optInt("accentHue", 265).coerceIn(0, 360))
                    .putInt("soundVolume", o.optInt("soundVolume", 80).coerceIn(0, 100))
                    .putInt("vibrationStrength", o.optInt("vibrationStrength", 140).coerceIn(1, 255))
                    .putInt("vibrationDuration", o.optInt("vibrationDuration", 18).coerceIn(5, 80)).apply()
            } catch (_: Exception) { }
        }
        @JavascriptInterface
        fun ready() {
            main.post { pushState() }
        }

        @JavascriptInterface
        fun commit(text: String) {
            main.post {
                ownEdit()
                val ic = currentInputConnection ?: return@post
                if (text == "\n") sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER) else ic.commitText(text, 1)
            }
        }

        @JavascriptInterface
        fun deleteBefore(count: Int) {
            main.post {
                ownEdit()
                currentInputConnection?.deleteSurroundingText(count, 0)
            }
        }

        // True when Enter should run the field's action (search, send, go...) instead of adding a new line.
        @JavascriptInterface
        fun enterAction(): Boolean {
            val opts = imeOptions
            val action = opts and EditorInfo.IME_MASK_ACTION
            val perform = (opts and EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0 &&
                action != EditorInfo.IME_ACTION_NONE &&
                action != EditorInfo.IME_ACTION_UNSPECIFIED
            if (perform) main.post { currentInputConnection?.performEditorAction(action) }
            return perform
        }

        @JavascriptInterface
        fun moveCursor(direction: Int) {
            main.post {
                sendDownUpKeyEvents(if (direction < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT)
            }
        }

        @JavascriptInterface
        fun vibrate(csv: String) {
            try {
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
                val raw = csv.split(',').mapNotNull { it.trim().toLongOrNull() }.filter { it >= 0L }
                if (raw.isEmpty()) return
                val strength = prefs().getInt("vibrationStrength", 140).coerceIn(1, 255)
                val scale = prefs().getInt("vibrationDuration", 18).coerceIn(5, 80) / 18f
                val timings = raw.map { if (it == 0L) 0L else (it * scale).toLong().coerceAtLeast(1L) }.toLongArray()
                if (timings.size == 1) {
                    vibrator.vibrate(VibrationEffect.createOneShot(timings[0].coerceAtLeast(5L), strength))
                } else {
                    val amplitudes = IntArray(timings.size) { i -> if (timings[i] == 0L) 0 else strength }
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                }
            } catch (_: Exception) {
                // Haptics are optional and may be disabled by the system.
            }
        }
        @JavascriptInterface
        fun setHeight(dp: Int) {
            main.post { applyHeight(dp.coerceIn(120, 700)) }
        }

        // Selected text of the field, or all of its text when nothing is selected.
        @JavascriptInterface
        fun getText(): String = onMain("") {
            val ic = currentInputConnection ?: return@onMain ""
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                selected.toString()
            } else {
                val before = ic.getTextBeforeCursor(5000, 0) ?: ""
                val after = ic.getTextAfterCursor(5000, 0) ?: ""
                before.toString() + after.toString()
            }
        }

        @JavascriptInterface
        fun copy(text: String) {
            main.post {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("PulseKey", text))
            }
        }

        @JavascriptInterface
        fun clipText(): String = onMain("") {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = cm.primaryClip
            if (clip != null && clip.itemCount > 0) {
                clip.getItemAt(0).coerceToText(this@PulseKeyService)?.toString() ?: ""
            } else {
                ""
            }
        }

        @JavascriptInterface
        fun selectAll() {
            main.post {
                currentInputConnection?.performContextMenuAction(android.R.id.selectAll)
                schedulePush(150)
            }
        }

        @JavascriptInterface
        fun cut() {
            main.post {
                val ic = currentInputConnection ?: return@post
                if (ic.getSelectedText(0).isNullOrEmpty()) ic.performContextMenuAction(android.R.id.selectAll)
                ic.commitText("", 1)
                schedulePush(150)
            }
        }
    }

    private fun applyHeight(dp: Int) {
        if (dp == heightDp) return
        heightDp = dp
        prefs().edit().putInt("h", dp).apply()
        val wv = web ?: return
        val lp = wv.layoutParams
        lp.height = px(dp)
        wv.layoutParams = lp
    }

    // The page is created as soon as the keyboard service starts so it is ready when the keyboard opens.
    @SuppressLint("SetJavaScriptEnabled")
    private fun buildWeb() {
        heightDp = prefs().getInt("h", 350)
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val wv = WebView(this)
        wv.setBackgroundColor(if (night) 0xFF17141C.toInt() else 0xFFF4F1FA.toInt())
        wv.overScrollMode = View.OVER_SCROLL_NEVER
        wv.isVerticalScrollBarEnabled = false
        wv.isHorizontalScrollBarEnabled = false
        wv.isLongClickable = false
        wv.isHapticFeedbackEnabled = false
        wv.setOnLongClickListener { true }
        val s = wv.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        // The bundled offline dictionary is loaded with fetch() from android_asset.
        s.allowFileAccess = true
        @Suppress("DEPRECATION") s.allowFileAccessFromFileURLs = true
        s.mediaPlaybackRequiresUserGesture = false
        s.textZoom = 100
        s.setSupportZoom(false)
        s.builtInZoomControls = false
        wv.addJavascriptInterface(Bridge(), "Android")
        wv.webChromeClient = WebChromeClient()
        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                pageLoaded = true
                js("window.PK&&PK.refreshSettings();window.PK&&PK.ready&&PK.ready()")
            }
        }
        wv.loadUrl("file:///android_asset/index.html")

        val b = FrameLayout(this)
        b.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        b.addView(wv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, px(heightDp)))
        web = wv
        box = b
    }

    override fun onCreate() {
        super.onCreate()
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(settingsReceiver, IntentFilter("com.pulsekey.SETTINGS_CHANGED"), Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(settingsReceiver, IntentFilter("com.pulsekey.SETTINGS_CHANGED"))
        buildWeb()
    }

    override fun onCreateInputView(): View {
        val b = box ?: run {
            buildWeb()
            box!!
        }
        (b.parent as? ViewGroup)?.removeView(b)
        return b
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        imeOptions = info?.imeOptions ?: 0
        if (pageLoaded) js("window.PK&&PK.refreshSettings()")
        pushState()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        // The user moved the cursor or the app changed the text: read it again.
        if (SystemClock.uptimeMillis() - lastOwnEdit > 350) schedulePush(60)
    }

    override fun onWindowShown() {
        super.onWindowShown()
        js("window.PK&&PK.vis(true)")
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        js("window.PK&&PK.vis(false)")
    }

    // Never take over the whole screen (no extracted full-screen text view in landscape or when the app asks).
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onComputeInsets(outInsets: android.inputmethodservice.InputMethodService.Insets) {
        super.onComputeInsets(outInsets)
        if (!isFullscreenMode) {
            outInsets.contentTopInsets = outInsets.visibleTopInsets
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(settingsReceiver) } catch (_: Exception) { }
        main.removeCallbacksAndMessages(null)
        web?.destroy()
        web = null
        box = null
        super.onDestroy()
    }
}
