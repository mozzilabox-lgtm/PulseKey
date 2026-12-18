package com.pulsekey

import android.annotation.SuppressLint
import android.inputmethodservice.InputMethodService
import android.widget.FrameLayout
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient

class PulseKeyService : InputMethodService() {

    private val main = Handler(Looper.getMainLooper())

    // Methods called from JavaScript (the page) on a background thread.
    inner class Bridge {
        @JavascriptInterface
        fun commit(text: String) {
            main.post {
                val ic = currentInputConnection ?: return@post
                if (text == "\n") {
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                } else {
                    ic.commitText(text, 1)
                }
            }
        }

        @JavascriptInterface
        fun deleteBefore(count: Int) {
            main.post { currentInputConnection?.deleteSurroundingText(count, 0) }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreateInputView(): View {
        val wv = WebView(this)
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.settings.mediaPlaybackRequiresUserGesture = false
        wv.addJavascriptInterface(Bridge(), "Android")
        wv.webChromeClient = WebChromeClient()
        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                view?.evaluateJavascript(SHIM, null)
            }
        }
        wv.loadUrl("file:///android_asset/index.html")
        val h = (350 * resources.displayMetrics.density).toInt()
        val box = FrameLayout(this)
        box.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h)
        box.addView(wv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        return box
    }

    // Never take over the whole screen (no extracted full-screen text view in landscape or when the app asks).
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onComputeInsets(outInsets: android.inputmethodservice.InputMethodService.Insets) {
        super.onComputeInsets(outInsets)
        if (!isFullscreenMode) {
            outInsets.contentTopInsets = outInsets.visibleTopInsets
        }
    }

    companion object {
        // Redirects every edit of the page's text buffer to the app the user is typing in.
        private const val SHIM = """
(function(){
  var o=document.getElementById('out');
  if(!o||!window.Android)return;
  o.style.display='none';
  var kb=document.getElementById('kb');if(kb)kb.classList.remove('hide');
  var f=document.getElementById('fab');if(f)f.style.display='none';
  var d=document.createElement('div');d.textContent='build 6730a79 · h='+innerHeight+' w='+innerWidth;d.style.cssText='position:fixed;top:0;left:0;z-index:99;font:11px sans-serif;background:#ff0;color:#000;padding:2px 4px';document.body.appendChild(d);
  ['chips','at'].forEach(function(id){var e=document.getElementById(id);if(e)e.style.display='none';});
  var h=document.querySelector('header');if(h)h.style.display='none';
  var st=o.setRangeText.bind(o);
  o.setRangeText=function(rep,s,e,mode){
    var removed=o.value.slice(s,e);
    st(rep,s,e,mode);
    if(removed.length)Android.deleteBefore(removed.length);
    if(rep)Android.commit(rep);
  };
})();
"""
    }
}
