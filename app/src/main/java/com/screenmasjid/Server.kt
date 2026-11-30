package com.screenmasjid

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.SystemClock
import android.util.Base64
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoHTTPD.Response.Status
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom

const val PORT = 8080
private const val MAX_BODY = 8 * 1024 * 1024
private val PAGES = mapOf("/" to "index.html", "/admin" to "admin.html", "/core.js" to "core.js")

class Server(private val context: Context, private val clock: Clock) : NanoHTTPD(PORT) {
    private val file = File(context.filesDir, "config.json")
    private val pin: String = context.getSharedPreferences("auth", Context.MODE_PRIVATE).let { prefs ->
        prefs.getString("pin", null) ?: (100000 + SecureRandom().nextInt(900000)).toString()
            .also { prefs.edit().putString("pin", it).apply() }
    }
    private var failures = 0
    private var lockedUntil = 0L
    private var lastQr = "" to ""

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri
        return when {
            session.method == Method.POST && uri == "/api/config" -> save(session)
            session.method != Method.GET -> error(Status.NOT_FOUND, "Tidak ditemukan")
            uri == "/api/config" -> json(Status.OK, if (file.exists()) file.readText() else "null")
            // PIN hanya diberikan ke layar TV sendiri.
            uri == "/api/status" -> json(Status.OK, status(session.remoteIpAddress == "127.0.0.1"))
            else -> page(uri)
        }
    }

    private fun page(uri: String): Response {
        val name = PAGES[uri] ?: return error(Status.NOT_FOUND, "Tidak ditemukan")
        val type = if (name.endsWith(".js")) "application/javascript" else "text/html"
        return newChunkedResponse(Status.OK, "$type; charset=utf-8", context.assets.open("web/$name"))
    }

    private fun save(session: IHTTPSession): Response {
        val length = session.headers["content-length"]?.toIntOrNull() ?: 0
        if (length !in 1..MAX_BODY) {
            // Body tidak dibaca, jadi koneksi harus ditutup.
            return error(Status.BAD_REQUEST, "Data kosong atau terlalu besar").apply { closeConnection(true) }
        }
        val body = ByteArray(length)
        DataInputStream(session.inputStream).readFully(body)
        return write(session.headers, body)
    }

    @Synchronized
    private fun write(headers: Map<String, String>, body: ByteArray): Response {
        val now = SystemClock.elapsedRealtime()
        if (now < lockedUntil) return error(Status.FORBIDDEN, "Terlalu banyak PIN salah. Tunggu 1 menit.")
        if (headers["x-pin"] != pin) {
            if (++failures >= 5) {
                failures = 0
                lockedUntil = now + 60_000
            }
            return error(Status.UNAUTHORIZED, "PIN salah")
        }
        failures = 0
        try {
            JSONObject(String(body, Charsets.UTF_8))
            // Tulis ke file sementara dulu agar data lama tidak rusak bila listrik mati.
            val temp = File(file.path + ".tmp")
            FileOutputStream(temp).use {
                it.write(body)
                it.fd.sync()
            }
            if (!temp.renameTo(file)) throw IOException("rename gagal")
        } catch (e: JSONException) {
            return error(Status.BAD_REQUEST, "Data tidak valid")
        } catch (e: IOException) {
            return error(Status.INTERNAL_ERROR, "TV gagal menyimpan. Cek ruang penyimpanan.")
        }
        headers["x-time"]?.toLongOrNull()?.let { clock.sync(it) }
        return json(Status.OK, "{}")
    }

    private fun status(isTv: Boolean): String {
        val (offset, doubt) = clock.read()
        val result = JSONObject().put("offset", offset).put("clockDoubt", doubt)
        val ip = address()
        if (isTv && ip != null) {
            val url = "http://$ip:$PORT/admin"
            result.put("url", url).put("qr", qr(url)).put("pin", pin)
        }
        return result.toString()
    }

    private fun address(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .sortedByDescending { it.name.startsWith("wlan") || it.name.startsWith("eth") }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }
            ?.hostAddress
    }.getOrNull()

    @Synchronized
    private fun qr(text: String): String {
        if (lastQr.first != text) {
            val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 300, 300)
            val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.RGB_565)
            for (x in 0 until matrix.width) for (y in 0 until matrix.height) {
                bitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            lastQr = text to "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }
        return lastQr.second
    }

    private fun json(status: Status, body: String): Response =
        newFixedLengthResponse(status, "application/json; charset=utf-8", body)

    private fun error(status: Status, message: String): Response =
        json(status, JSONObject().put("error", message).toString())
}
