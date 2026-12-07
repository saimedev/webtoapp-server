package app.webtoapp.template.push

import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.webtoapp.template.MainActivity
import app.webtoapp.template.Notifications
import app.webtoapp.template.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/** Shows FCM messages; a "url" data field opens that page in the app. */
class W2AMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) = Push.save(this, token)

    override fun onMessageReceived(msg: RemoteMessage) {
        val title = msg.notification?.title ?: msg.data["title"] ?: getString(R.string.app_name)
        val body = msg.notification?.body ?: msg.data["body"] ?: ""
        val url = msg.data["url"] ?: msg.notification?.link?.toString()
        Notifications.ensureChannels(this)
        val open = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (url != null) putExtra(MainActivity.EXTRA_URL, url)
        }
        val pi = PendingIntent.getActivity(this, url.hashCode(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(this, Notifications.PUSH)
            .setSmallIcon(R.drawable.w2a_ic_bell)
            .setColor(getColor(R.color.w2a_theme))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(this).notify((System.currentTimeMillis() % 100000).toInt(), n)
        } catch (_: SecurityException) { }
    }
}
