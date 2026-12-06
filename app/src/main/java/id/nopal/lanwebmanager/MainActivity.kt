package id.nopal.lanwebmanager

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.io.File

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var urlView: TextView
    private lateinit var portInput: EditText
    private lateinit var filesBox: LinearLayout
    private lateinit var logsBox: TextView
    private val pickFile = 44

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 28)
            setBackgroundColor(0xFFF4F6FA.toInt())
        }
        scroll.addView(root)
        setContentView(scroll)

        text("LAN Web Manager", 26, true)
        text("v2.0 • Native Android • Local website server", 13, false)
        status = text("Status: OFF", 17, true)
        portInput = EditText(this).apply {
            hint = "Port server"
            setText("8000")
            inputType = 2
        }
        root.addView(portInput, match())
        rowButton("NYALAKAN SERVER", "MATIKAN") {
            if (it == 0) startServer() else stopServer()
        }
        urlView = text("URL: -", 15, true)
        rowButton("BUKA WEBSITE", "SALIN URL") {
            val url = currentUrl()
            if (it == 0) startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
            else {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("URL", url))
                toast("URL disalin")
            }
        }

        text("QR Code akses LAN", 18, true)
        val qr = ImageView(this)
        qr.adjustViewBounds = true
        root.addView(qr, LinearLayout.LayoutParams(240, 240).apply { gravity = Gravity.CENTER })
        root.findViewWithTag<View>("unused")
        rowButton("PERBARUI QR", "PILIH FILE") {
            if (it == 0) {
                try {
                    val matrix = MultiFormatWriter().encode(currentUrl(), BarcodeFormat.QR_CODE, 420, 420)
                    val bmp = Bitmap.createBitmap(420, 420, Bitmap.Config.RGB_565)
                    for (x in 0 until 420) for (y in 0 until 420)
                        bmp.setPixel(x, y, if (matrix[x, y]) 0xFF000000.toInt() else -1)
                    qr.setImageBitmap(bmp)
                } catch (_: Exception) { toast("QR belum dapat dibuat") }
            } else openPicker()
        }

        text("File Manager • website/", 18, true)
        filesBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(filesBox, match())
        text("PHP & Database (runtime Termux)", 18, true)
        text("Fitur ini memerlukan Termux terpisah, paket PHP/MariaDB, serta izin RUN_COMMAND. APK tetap menjadi dashboard native.", 13, false)
        rowButton("INSTALL RUNTIME", "PHP START") {
            val ok = if (it == 0) TermuxBridge.installRuntime(this) else TermuxBridge.startPhp(this)
            toast(if (ok) "Perintah dikirim ke Termux" else "Termux belum siap. Periksa instalasi dan izin RUN_COMMAND.")
            ServerCore.log(if (it == 0) "Perintah install runtime dikirim" else "Perintah PHP start dikirim")
            refresh()
        }
        rowButton("PHP STOP", "DB START") {
            val ok = if (it == 0) TermuxBridge.stopPhp(this) else TermuxBridge.startDatabase(this)
            toast(if (ok) "Perintah dikirim ke Termux" else "Gagal menghubungi Termux")
            refresh()
        }
        root.addView(button("DB STOP") {
            val ok = TermuxBridge.stopDatabase(this)
            toast(if (ok) "Perintah DB stop dikirim" else "Gagal menghubungi Termux")
        }, match())
        text("Catatan: PHP berjalan pada port internal 8001 dan diproxy melalui server utama. Database MariaDB tersedia di 127.0.0.1:3306.", 13, false)
        text("Log Aktivitas", 18, true)
        logsBox = text("-", 12, false)
        refresh()
        refreshQr(qr)
    }

    private fun text(value: String, size: Int, bold: Boolean): TextView {
        val v = TextView(this).apply {
            text = value; textSize = size.toFloat()
            setTextColor(0xFF182235.toInt())
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 10, 0, 10)
        }
        root.addView(v, match())
        return v
    }

    private fun match() = LinearLayout.LayoutParams(-1, -2)
    private fun button(label: String, action: () -> Unit) =
        Button(this).apply { text = label; setOnClickListener { action() } }

    private fun rowButton(a: String, b: String, action: (Int) -> Unit) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(button(a) { action(0) }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(button(b) { action(1) }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(row, match())
    }

    private fun startServer() {
        val port = portInput.text.toString().toIntOrNull()
        if (port == null || port !in 1025..65535) { toast("Port harus 1025–65535"); return }
        try {
            val i = Intent(this, WebServerService::class.java).putExtra("port", port)
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
            ServerCore.start(this, port)
            toast("Server aktif")
        } catch (e: Exception) { toast("Gagal: ${e.message}") }
        refresh()
    }

    private fun stopServer() {
        stopService(Intent(this, WebServerService::class.java))
        ServerCore.stop()
        refresh()
    }

    private fun currentUrl(): String {
        val ip = ServerCore.lanIp() ?: "127.0.0.1"
        val port = portInput.text.toString().toIntOrNull() ?: ServerCore.port
        return "http://$ip:$port/"
    }

    private fun refreshQr(qr: ImageView) {
        try {
            val m = MultiFormatWriter().encode(currentUrl(), BarcodeFormat.QR_CODE, 360, 360)
            val bmp = Bitmap.createBitmap(360, 360, Bitmap.Config.RGB_565)
            for (x in 0 until 360) for (y in 0 until 360)
                bmp.setPixel(x, y, if (m[x, y]) 0xFF000000.toInt() else -1)
            qr.setImageBitmap(bmp)
        } catch (_: Exception) {}
    }

    private fun openPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "*/*"; addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(intent, pickFile)
    }

    @Deprecated("Legacy result API retained for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickFile && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                val name = uri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/') ?: "upload.bin"
                val safe = File(ServerCore.webRoot(this), File(name).name)
                contentResolver.openInputStream(uri)?.use { input -> safe.outputStream().use(input::copyTo) }
                ServerCore.log("Upload ${safe.name}")
                toast("File berhasil diunggah")
                refresh()
            } catch (e: Exception) { toast("Upload gagal: ${e.message}") }
        }
    }

    private fun refresh() {
        if (!::status.isInitialized) return
        status.text = if (ServerCore.isRunning()) "Status: ON • port ${ServerCore.port}" else "Status: OFF"
        urlView.text = "URL: ${currentUrl()}"
        if (::filesBox.isInitialized) {
            filesBox.removeAllViews()
            val dir = ServerCore.webRoot(this)
            dir.listFiles()?.sortedBy { it.name }?.forEach { file ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val label = TextView(this).apply { text = file.name; textSize = 14f; setPadding(4, 12, 4, 12) }
                row.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
                row.addView(button("HAPUS") {
                    if (file.delete()) ServerCore.log("Hapus ${file.name}")
                    refresh()
                })
                filesBox.addView(row, match())
            }
        }
        if (::logsBox.isInitialized) logsBox.text = ServerCore.events.joinToString("\n").ifBlank { "Belum ada aktivitas" }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    override fun onResume() { super.onResume(); if (::status.isInitialized) refresh() }
}
