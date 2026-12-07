package app.webtoapp.template.push

import android.content.Context
import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging

/** Firebase Cloud Messaging with the app owner's own google-services.json. */
object Push {
    const val AVAILABLE = true
    private const val PREFS = "w2a_push"

    fun init(context: Context, topic: String) {
        val fm = FirebaseMessaging.getInstance()
        fm.isAutoInitEnabled = true
        if (topic.isNotBlank()) {
            fm.subscribeToTopic(topic).addOnCompleteListener { Log.i("W2A-Push", "topic '$topic' subscribed=${it.isSuccessful}") }
        }
        fm.token.addOnSuccessListener { save(context, it) }
    }

    fun save(context: Context, token: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("token", token).apply()
    }

    fun token(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("token", "") ?: ""
}
