package id.nopal.lanwebmanager

import android.content.Context
import android.content.Intent
import android.content.ComponentName

/**
 * Optional Termux bridge. Termux must be installed and the user must enable
 * "Allow external apps" / RUN_COMMAND in Termux settings.
 */
object TermuxBridge {
    private const val SERVICE = "com.termux.app.RunCommandService"
    private const val ACTION = "com.termux.RUN_COMMAND"
    private const val PREFIX = "/data/data/com.termux/files/usr"

    fun run(context: Context, vararg args: String): Boolean {
        return try {
            val intent = Intent(ACTION).apply {
                component = ComponentName("com.termux", SERVICE)
                putExtra("com.termux.RUN_COMMAND_PATH", "$PREFIX/bin/bash")
                putExtra("com.termux.RUN_COMMAND_ARGUMENTS", args)
                putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
                putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
            }
            context.startService(intent)
            true
        } catch (_: Exception) { false }
    }

    fun startPhp(context: Context): Boolean =
        run(context, "/data/data/com.termux/files/home/lanweb/control.sh", "php-start")

    fun stopPhp(context: Context): Boolean =
        run(context, "/data/data/com.termux/files/home/lanweb/control.sh", "php-stop")

    fun installRuntime(context: Context): Boolean =
        run(context, "/data/data/com.termux/files/home/lanweb/control.sh", "install")

    fun startDatabase(context: Context): Boolean =
        run(context, "/data/data/com.termux/files/home/lanweb/control.sh", "db-start")

    fun stopDatabase(context: Context): Boolean =
        run(context, "/data/data/com.termux/files/home/lanweb/control.sh", "db-stop")
}
