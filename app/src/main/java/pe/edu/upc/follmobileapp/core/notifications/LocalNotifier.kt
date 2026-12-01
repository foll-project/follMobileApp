package pe.edu.upc.follmobileapp.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import pe.edu.upc.follmobileapp.MainActivity

/**
 * Muestra notificaciones en la bandeja del sistema.
 *
 * FCM NO muestra nada cuando la app esta en primer plano y SignalR solo guarda en Room,
 * por eso ambos caminos (FCM + SignalR) usan este helper. El id se deriva de titulo+cuerpo,
 * asi si llega el mismo aviso por los dos canales se reemplaza en vez de duplicarse.
 */
object LocalNotifier {
    private const val TAG = "FollPush"
    const val CHANNEL_ID = "foll_emergency_alerts"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Alertas de emergencia", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Avisos de caidas y emergencias de tus abuelitos"
                enableVibration(true)
            }
        )
    }

    fun show(context: Context, title: String, body: String) {
        if (title.isBlank() && body.isBlank()) return
        val app = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Sin permiso POST_NOTIFICATIONS; no se muestra la notificacion")
            return
        }
        ensureChannel(app)
        val intent = Intent(app, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            app, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title.ifBlank { "Foll" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(app).notify((title + body).hashCode(), notification)
    }
}
