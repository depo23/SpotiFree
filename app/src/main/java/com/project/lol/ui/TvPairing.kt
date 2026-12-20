package com.project.lol.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import android.view.Gravity
import android.webkit.CookieManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.project.lol.ui.materialui.tr
import org.json.JSONObject
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Signs a TV in from a phone that is already signed in. The TV shows a QR code with its local
 * address and a one-time key; the phone sends its Spotify cookies encrypted with that key,
 * over the local network only. The key travels only inside the QR code (URL fragment).
 */
object TvPairing {
    private const val SCHEME = "spotifree-pair"
    private const val MAX_BYTES = 64 * 1024
    private val COOKIE_URLS = listOf("https://open.spotify.com", "https://accounts.spotify.com")

    /** TV side: listens until [close], shows the QR panel, calls [onSignedIn] after cookies arrive. */
    class Host(private val activity: Activity, private val onSignedIn: () -> Unit) {
        private val key = ByteArray(16).also { SecureRandom().nextBytes(it) }
        private var server: ServerSocket? = null
        private var panel: LinearLayout? = null

        fun open(root: FrameLayout): Boolean {
            val ip = localIp() ?: return false
            val socket = runCatching { ServerSocket(0) }.getOrNull() ?: return false
            server = socket
            val url = "http://$ip:${socket.localPort}/#${Base64.encodeToString(key, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)}"
            Thread { serve(socket) }.apply { isDaemon = true }.start()
            val density = activity.resources.displayMetrics.density
            val side = (220 * density).toInt()
            val box = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setBackgroundColor(Color.WHITE)
                val pad = (12 * density).toInt()
                setPadding(pad, pad, pad, pad)
                addView(ImageView(activity).apply { setImageBitmap(qr(url, side)) }, LinearLayout.LayoutParams(side, side))
                addView(TextView(activity).apply {
                    text = tr("Scan with a phone signed in to SpotiFree (same Wi-Fi)")
                    setTextColor(Color.BLACK)
                    textSize = 13f
                    gravity = Gravity.CENTER
                }, LinearLayout.LayoutParams(side, LinearLayout.LayoutParams.WRAP_CONTENT))
            }
            root.addView(box, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.END or Gravity.CENTER_VERTICAL).apply {
                marginEnd = (32 * density).toInt()
            })
            panel = box
            return true
        }

        fun close() {
            runCatching { server?.close() }
            server = null
            panel?.let { (it.parent as? FrameLayout)?.removeView(it) }
            panel = null
        }

        private fun serve(socket: ServerSocket) {
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                runCatching { client.use { handle(it) } }
            }
        }

        private fun handle(client: Socket) {
            client.soTimeout = 8000
            val input = DataInputStream(client.getInputStream())
            // A browser starts with "GET "; the phone app starts with the payload length.
            val head = input.readInt()
            if (head == 0x47455420) {
                val body = PAGE.toByteArray()
                client.getOutputStream().apply {
                    write("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray())
                    write(body)
                    flush()
                }
                // Drain the request so closing does not reset the connection.
                runCatching { client.soTimeout = 300; while (input.read() >= 0) Unit }
                return
            }
            if (head <= 12 || head > MAX_BYTES) return
            val sealed = ByteArray(head).also { input.readFully(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, sealed, 0, 12))
            val json = JSONObject(String(cipher.doFinal(sealed, 12, sealed.size - 12)))
            client.getOutputStream().apply { write(1); flush() }
            activity.runOnUiThread { apply(json) }
        }

        private fun apply(json: JSONObject) {
            val cookies = CookieManager.getInstance()
            COOKIE_URLS.forEach { url ->
                json.optString(url).split(";").map { it.trim() }.filter { it.contains("=") }.forEach { pair ->
                    // __Host- cookies may not carry a Domain attribute.
                    val domain = if (pair.startsWith("__Host-")) "" else "; Domain=.spotify.com"
                    cookies.setCookie(url, "$pair$domain; Path=/; Secure; Max-Age=31536000")
                }
            }
            cookies.flush()
            close()
            onSignedIn()
        }
    }

    /** Phone side: true when the intent was a pairing link (it is then handled here). */
    fun handleIntent(activity: Activity, intent: Intent?): Boolean {
        val uri: Uri = intent?.data?.takeIf { it.scheme == SCHEME } ?: return false
        intent.data = null
        val host = uri.getQueryParameter("h").orEmpty()
        val port = uri.getQueryParameter("p")?.toIntOrNull()
        val key = runCatching { Base64.decode(uri.getQueryParameter("k"), Base64.URL_SAFE) }.getOrNull()
        if (!isPrivateIp(host) || port == null || port !in 1..65535 || key?.size != 16) return true
        AlertDialog.Builder(activity)
            .setTitle(tr("Sign in your TV?"))
            .setMessage(tr("This sends your Spotify session to the device at") + " $host. " + tr("Continue only if you just scanned the code on your own TV."))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ -> send(activity, host, port, key) }
            .show()
        return true
    }

    private fun send(activity: Activity, host: String, port: Int, key: ByteArray) {
        val json = JSONObject()
        COOKIE_URLS.forEach { url -> CookieManager.getInstance().getCookie(url)?.let { json.put(url, it) } }
        Thread {
            val ok = json.length() > 0 && runCatching {
                val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
                val sealed = iv + cipher.doFinal(json.toString().toByteArray())
                Socket().use { s ->
                    s.connect(InetSocketAddress(host, port), 8000)
                    s.soTimeout = 8000
                    DataOutputStream(s.getOutputStream()).apply { writeInt(sealed.size); write(sealed); flush() }
                    s.getInputStream().read() == 1
                }
            }.getOrDefault(false)
            activity.runOnUiThread {
                Toast.makeText(activity, tr(if (ok) "TV signed in" else "Could not reach the TV"), Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun isPrivateIp(host: String): Boolean {
        if (!Regex("""\d{1,3}(\.\d{1,3}){3}""").matches(host)) return false
        val (a, b) = host.split(".").map { it.toInt() }
        return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168)
    }

    private fun localIp(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .mapNotNull { it.hostAddress }
            .firstOrNull { isPrivateIp(it) }
    }.getOrNull()

    private fun qr(text: String, size: Int): Bitmap {
        val bits = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
        val pixels = IntArray(size * size) { if (bits.get(it % size, it / size)) Color.BLACK else Color.WHITE }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private val PAGE = "<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'>" +
        "<body style='font-family:sans-serif;background:#111;color:#fff;text-align:center;padding:40px 20px'>" +
        "<h2>SpotiFree TV</h2><p><a id=a style='display:inline-block;padding:16px 28px;border-radius:99px;background:#1ed760;color:#000;text-decoration:none;font-weight:bold'>Open in SpotiFree</a></p>" +
        "<script>document.getElementById('a').href='spotifree-pair://send?h='+location.hostname+'&p='+location.port+'&k='+location.hash.slice(1)</script>"
}
