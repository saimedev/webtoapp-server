package app.webtoapp.template.push

import android.content.Context

/** Build without Firebase Cloud Messaging. */
object Push {
    const val AVAILABLE = false
    fun init(context: Context, topic: String) = Unit
    fun token(context: Context): String = ""
}
