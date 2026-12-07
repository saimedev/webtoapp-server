package app.webtoapp.template

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object Notifications {
    const val WEB = "web"
    const val PUSH = "push"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(WEB, context.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(PUSH, context.getString(R.string.push_channel), NotificationManager.IMPORTANCE_HIGH))
    }
}
