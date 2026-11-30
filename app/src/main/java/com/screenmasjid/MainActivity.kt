package com.screenmasjid

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import fi.iki.elonen.NanoHTTPD
import java.io.IOException

class MainActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var clock: Clock
    private var server: Server? = null
    private val timeChanged = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = clock.systemTimeChanged()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        clock = Clock(this)
        registerReceiver(timeChanged, IntentFilter(Intent.ACTION_TIME_CHANGED))
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        setContentView(web)
        web.requestFocus()
        try {
            server = Server(this, clock).also { it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false) }
            web.loadUrl("http://127.0.0.1:$PORT/")
        } catch (e: IOException) {
            web.loadData("Port $PORT dipakai aplikasi lain. Restart TV.", "text/plain; charset=utf-8", null)
        }
    }

    @Suppress("DEPRECATION")
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        }
    }

    // Tombol OK remote memunculkan atau menyembunyikan QR dan PIN.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_DPAD_CENTER && event.keyCode != KeyEvent.KEYCODE_ENTER) {
            return super.dispatchKeyEvent(event)
        }
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            web.evaluateJavascript("togglePairing()", null)
        }
        return true
    }

    override fun onDestroy() {
        unregisterReceiver(timeChanged)
        server?.stop()
        web.destroy()
        super.onDestroy()
    }
}
