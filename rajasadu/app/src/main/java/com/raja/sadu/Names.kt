package com.raja.sadu

/** Arabic names for common apps, so everyone (the elderly included) reads them easily. */
object Names {
    private val byPkg = listOf(
        "youtube.tv.kids" to "يوتيوب كيدز", "youtube.tv.unplugged" to "يوتيوب تي في", "youtube.music" to "يوتيوب ميوزك",
        "android.youtube" to "يوتيوب", "smarttube" to "سمارت تيوب", "netflix" to "نتفليكس", "shahid" to "شاهد",
        "amazon.amazonvideo" to "برايم فيديو", "primevideo" to "برايم فيديو", "disney" to "ديزني بلس", "spotify" to "سبوتيفاي",
        "anghami" to "أنغامي", "starzplay" to "ستارز بلاي", "osn" to "أو إس إن", "tod" to "تود", "bein" to "بي إن سبورت",
        "ssc" to "إس إس سي", "watchit" to "واتش إت", "tiktok" to "تيك توك", "twitch" to "تويتش", "plex" to "بلكس",
        "kodi" to "كودي", "videolan" to "في إل سي", "mxtech" to "إم إكس بلاير", "downloader" to "داونلودر", "kick" to "كيك",
        "com.raja.tv" to "راجا تي في", "android.chrome" to "كروم", "android.vending" to "متجر بلاي",
        "tvlauncher" to "جوجل تي في", "android.videos" to "أفلام بلاي", "apps.photos" to "الصور", "android.gm" to "جيميل",
        "apps.maps" to "الخرائط", "apps.docs" to "درايف", "android.calendar" to "التقويم", "deskclock" to "الساعة",
        "android.contacts" to "جهات الاتصال", "camera" to "الكاميرا", "documentsui" to "الملفات", "apps.messaging" to "الرسائل",
        "android.dialer" to "الهاتف", "android.settings" to "الإعدادات", "tv.settings" to "الإعدادات", "music" to "الموسيقى",
        "mediacenter" to "مشغل الوسائط", "filemanager" to "مدير الملفات", "file" to "الملفات", "browser" to "المتصفح",
        "weather" to "الطقس", "gallery" to "المعرض", "iptv" to "آي بي تي في", "smarters" to "آي بي تي في",
    )

    private val byLabel = mapOf(
        "youtube" to "يوتيوب", "netflix" to "نتفليكس", "shahid" to "شاهد", "prime video" to "برايم فيديو", "chrome" to "كروم",
        "calendar" to "التقويم", "camera" to "الكاميرا", "clock" to "الساعة", "contacts" to "جهات الاتصال", "files" to "الملفات",
        "gmail" to "جيميل", "maps" to "الخرائط", "messages" to "الرسائل", "phone" to "الهاتف", "photos" to "الصور",
        "drive" to "درايف", "settings" to "الإعدادات", "play store" to "متجر بلاي", "google play store" to "متجر بلاي",
        "play movies & tv" to "أفلام بلاي", "google tv" to "جوجل تي في", "music" to "الموسيقى", "gallery" to "المعرض",
        "browser" to "المتصفح", "file manager" to "مدير الملفات", "media center" to "مشغل الوسائط", "live tv" to "البث المباشر",
        "youtube music" to "يوتيوب ميوزك", "youtube kids" to "يوتيوب كيدز", "spotify" to "سبوتيفاي", "disney+" to "ديزني بلس",
        "kick" to "كيك", "downloader" to "داونلودر", "search" to "البحث", "voice search" to "البحث الصوتي", "system tracing" to "تتبّع النظام", "google" to "جوجل", "assistant" to "المساعد", "app store" to "متجر التطبيقات",
    )

    fun ar(pkg: String, label: String): String {
        if (label.any { it in '؀'..'ۿ' }) return label   // already Arabic
        byLabel[label.trim().lowercase()]?.let { return it }
        val p = pkg.lowercase()
        return byPkg.firstOrNull { p.contains(it.first) }?.second ?: label
    }
}
