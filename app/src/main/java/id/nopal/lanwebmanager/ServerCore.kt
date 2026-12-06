package id.nopal.lanwebmanager

import android.content.Context
import fi.iki.elonen.NanoHTTPD
import java.io.File
import java.net.NetworkInterface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

object ServerCore {
    private var server: WebsiteServer? = null
    var port: Int = 8000
    private set
    val events = CopyOnWriteArrayList<String>()

    fun isRunning() = server?.isAlive == true

    @Synchronized fun start(context: Context, requestedPort: Int): String {
        if (isRunning()) return "Server sudah berjalan"
        require(requestedPort in 1025..65535) { "Port harus 1025–65535" }
        val root = File(context.getExternalFilesDir(null), "website").apply { mkdirs() }
        if (!File(root, "index.html").exists()) {
            File(root, "index.html").writeText(
                "<!doctype html><html><head><meta name='viewport' content='width=device-width'><title>LAN Web Manager</title></head><body><h1>LAN Web Manager v2.0</h1><p>Website server aktif.</p></body></html>"
            )
        }
        port = requestedPort
        val instance = WebsiteServer(requestedPort, root)
        instance.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
        server = instance
        log("Server ON pada port $port")
        return "Server aktif"
    }

    @Synchronized fun stop() {
        server?.stop()
        server = null
        log("Server OFF")
    }

    fun webRoot(context: Context) =
        File(context.getExternalFilesDir(null), "website").apply { mkdirs() }

    fun log(message: String) {
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        events.add(0, "[$stamp] $message")
        while (events.size > 100) events.removeAt(events.lastIndex)
    }

    fun lanIp(): String? {
        return try {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { !it.isLoopbackAddress && it.hostAddress?.contains(':') == false }
                ?.hostAddress
        } catch (_: Exception) { null }
    }

    private class WebsiteServer(port: Int, private val root: File) : NanoHTTPD("0.0.0.0", port) {
        override fun serve(session: IHTTPSession): Response {
            return try {
                val relative = if (session.uri == "/") "index.html" else
                    session.uri.removePrefix("/").substringBefore("?")
                if (relative.lowercase().endsWith(".php")) {
                    return proxyPhp(session)
                }
                val target = File(root, relative).canonicalFile
                if (!target.path.startsWith(root.canonicalPath + File.separator) && target != root) {
                    return newFixedLengthResponse(Response.Status.FORBIDDEN, "text/plain", "Forbidden")
                }
                if (!target.exists() || !target.isFile) {
                    return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
                }
                log("${session.method} ${session.uri}")
                val mime = when (target.extension.lowercase()) {
                    "html", "htm" -> "text/html; charset=utf-8"
                    "css" -> "text/css; charset=utf-8"
                    "js" -> "application/javascript"
                    "json" -> "application/json"
                    "png" -> "image/png"
                    "jpg", "jpeg" -> "image/jpeg"
                    "svg" -> "image/svg+xml"
                    "txt" -> "text/plain; charset=utf-8"
                    else -> "application/octet-stream"
                }
                newFixedLengthResponse(Response.Status.OK, mime, target.inputStream(), target.length())
            } catch (e: Exception) {
                newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Server error")
            }
        }

        private fun proxyPhp(session: IHTTPSession): Response {
            return try {
                val query = session.queryParameterString?.let { "?$it" } ?: ""
                val connection = java.net.URL("http://127.0.0.1:8001/${session.uri.removePrefix("/")}$query")
                    .openConnection() as java.net.HttpURLConnection
                connection.connectTimeout = 4000
                connection.readTimeout = 15000
                connection.requestMethod = session.method.name
                if (session.method == Method.POST || session.method == Method.PUT) {
                    val body = HashMap<String, String>()
                    session.parseBody(body)
                    val data = body["postData"] ?: ""
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type",
                        session.headers["content-type"] ?: "application/x-www-form-urlencoded")
                    connection.outputStream.use { it.write(data.toByteArray(Charsets.UTF_8)) }
                }
                val code = connection.responseCode
                val stream = if (code >= 400) connection.errorStream else connection.inputStream
                val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
                val mime = connection.contentType ?: "text/html; charset=utf-8"
                log("${session.method} ${session.uri} [PHP $code]")
                newFixedLengthResponse(
                    if (code in 200..299) Response.Status.OK else Response.Status.lookup(code),
                    mime, bytes.inputStream(), bytes.size.toLong()
                )
            } catch (e: Exception) {
                newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "text/plain",
                    "PHP belum aktif. Jalankan Termux runtime dari dashboard. Detail: ${e.message}")
            }
        }
    }
}
