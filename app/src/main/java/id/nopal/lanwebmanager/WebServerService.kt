package id.nopal.lanwebmanager

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder

class WebServerService : Service() {
    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel("lan_server", "LAN Web Server", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, "lan_server")
        else Notification.Builder(this)
        startForeground(10, notification.setContentTitle("LAN Web Manager")
            .setContentText("Layanan server lokal sedang berjalan")
            .setSmallIcon(android.R.drawable.stat_sys_upload_done).build())
        val port = intent?.getIntExtra("port", 8000) ?: 8000
        try { ServerCore.start(this, port) } catch (e: Exception) { ServerCore.log("Gagal: ${e.message}"); stopSelf() }
        return START_STICKY
    }

    override fun onDestroy() {
        ServerCore.stop()
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
