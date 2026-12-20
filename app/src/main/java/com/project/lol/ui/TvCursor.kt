package com.project.lol.ui

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.Toast
import com.project.lol.ui.materialui.isTvDevice
import com.project.lol.ui.materialui.tr
import com.project.lol.webview.WebViewHost

/**
 * Sign-in helper for TV: while the web view is on a sign-in page, the remote's arrows move a
 * pointer and OK clicks, so every button and field is reachable. Typing uses the TV keyboard,
 * and nothing typed goes anywhere but the page itself.
 */
class TvCursor(private val activity: Activity) {
    private var view: Pointer? = null
    private var hinted = false
    private var pairing: TvPairing.Host? = null
    private val tick = object : Runnable {
        override fun run() {
            val web = target()
            if (web == null) {
                hide()
                pairing?.close()
                pairing = null
            } else {
                show()
                if (pairing == null) pair()
                // Sign-in pages are tall phone-style columns: shrink them so the whole form fits the screen.
                web.evaluateJavascript("document.documentElement.style.zoom='0.6'", null)
            }
            activity.window.decorView.postDelayed(this, 700)
        }
    }

    fun start() {
        if (!isTvDevice(activity)) return
        stop()
        activity.window.decorView.post(tick)
    }

    fun stop() {
        activity.window.decorView.removeCallbacks(tick)
        pairing?.close()
        pairing = null
    }

    private fun pair() {
        val root = activity.findViewById<FrameLayout>(android.R.id.content) ?: return
        val host = TvPairing.Host(activity) {
            activity.getSharedPreferences("spotifree_prefs", Context.MODE_PRIVATE).edit().putBoolean("LoggedIn", true).apply()
            WebViewHost.webView?.loadUrl("https://open.spotify.com/")
        }
        if (host.open(root)) pairing = host
    }

    /** The web view when it shows a sign-in page (anything that is not the player), else null. */
    private fun target(): WebView? {
        val web = WebViewHost.webView ?: return null
        val url = web.url ?: return null
        if (!web.isShown || !url.startsWith("http") || url.startsWith("https://open.spotify.com")) return null
        return web
    }

    private fun show(): Pointer? {
        view?.let { return it }
        val root = activity.findViewById<FrameLayout>(android.R.id.content) ?: return null
        val p = Pointer(activity)
        root.addView(p, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        view = p
        if (!hinted) {
            hinted = true
            // The engine version helps to tell why Spotify refuses a sign-in on a given TV.
            val engine = WebView.getCurrentWebViewPackage()?.versionName.orEmpty()
            Toast.makeText(activity, tr("tv_pointer_hint") + "\nWebView $engine", Toast.LENGTH_LONG).show()
        }
        return p
    }

    private fun hide() {
        view?.let { (it.parent as? FrameLayout)?.removeView(it) }
        view = null
    }

    /** True when the key was used by the pointer. */
    fun handle(event: KeyEvent): Boolean {
        if (!isTvDevice(activity)) return false
        val web = target() ?: return false
        val code = event.keyCode
        val ok = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
        val arrow = code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN ||
            code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT
        if (!ok && !arrow) return false
        val p = show() ?: return false
        if (event.action != KeyEvent.ACTION_DOWN) return true

        val density = activity.resources.displayMetrics.density
        // Holding an arrow speeds the pointer up.
        val step = minOf(14 + event.repeatCount * 4, 60) * density
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> p.x0 -= step
            KeyEvent.KEYCODE_DPAD_RIGHT -> p.x0 += step
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (p.y0 - step < 0) web.scrollBy(0, -step.toInt() * 2)
                p.y0 -= step
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (p.y0 + step > p.height) web.scrollBy(0, step.toInt() * 2)
                p.y0 += step
            }
            else -> if (event.repeatCount == 0) click(web, p)
        }
        p.x0 = p.x0.coerceIn(0f, p.width.toFloat())
        p.y0 = p.y0.coerceIn(0f, p.height.toFloat())
        p.invalidate()
        return true
    }

    private fun click(web: View, p: Pointer) {
        val webAt = IntArray(2).also { web.getLocationInWindow(it) }
        val pointerAt = IntArray(2).also { p.getLocationInWindow(it) }
        val x = p.x0 + pointerAt[0] - webAt[0]
        val y = p.y0 + pointerAt[1] - webAt[1]
        web.requestFocus()
        val now = SystemClock.uptimeMillis()
        listOf(MotionEvent.ACTION_DOWN to 0L, MotionEvent.ACTION_UP to 60L).forEach { (action, after) ->
            val e = MotionEvent.obtain(now, now + after, action, x, y, 0)
            web.dispatchTouchEvent(e)
            e.recycle()
        }
    }

    private class Pointer(context: Context) : View(context) {
        var x0 = -1f
        var y0 = -1f
        private val density = resources.displayMetrics.density
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 3 * density
        }

        override fun onDraw(canvas: Canvas) {
            if (x0 < 0) {
                x0 = width / 2f
                y0 = height / 2f
            }
            canvas.drawCircle(x0, y0, 9 * density, fill)
            canvas.drawCircle(x0, y0, 9 * density, edge)
        }
    }
}
