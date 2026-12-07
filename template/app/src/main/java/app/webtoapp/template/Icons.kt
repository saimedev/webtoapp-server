package app.webtoapp.template

/** Icon keys used in config.json (drawer, bottom bar, FAB) -> bundled vector drawables. */
object Icons {
    fun of(key: String): Int = when (key) {
        "home" -> R.drawable.w2a_ic_home
        "search" -> R.drawable.w2a_ic_search
        "cart" -> R.drawable.w2a_ic_cart
        "user" -> R.drawable.w2a_ic_user
        "heart" -> R.drawable.w2a_ic_heart
        "bell" -> R.drawable.w2a_ic_bell
        "info" -> R.drawable.w2a_ic_info
        "settings" -> R.drawable.w2a_ic_settings
        "phone" -> R.drawable.w2a_ic_phone
        "mail" -> R.drawable.w2a_ic_mail
        "star" -> R.drawable.w2a_ic_star
        "share" -> R.drawable.w2a_ic_share
        "chat" -> R.drawable.w2a_ic_chat
        "map" -> R.drawable.w2a_ic_map
        "calendar" -> R.drawable.w2a_ic_calendar
        "video" -> R.drawable.w2a_ic_video
        "list" -> R.drawable.w2a_ic_list
        "grid" -> R.drawable.w2a_ic_grid
        "bag" -> R.drawable.w2a_ic_bag
        "news" -> R.drawable.w2a_ic_news
        "book" -> R.drawable.w2a_ic_book
        "music" -> R.drawable.w2a_ic_music
        "camera" -> R.drawable.w2a_ic_camera
        "whatsapp" -> R.drawable.w2a_ic_whatsapp
        "reload" -> R.drawable.w2a_ic_reload
        "back" -> R.drawable.w2a_ic_back
        "forward" -> R.drawable.w2a_ic_forward
        "menu" -> R.drawable.w2a_ic_menu
        "plus" -> R.drawable.w2a_ic_plus
        else -> R.drawable.w2a_ic_globe
    }
}
