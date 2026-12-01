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
        "com.raja.tv" to "رجا تيفي", "android.chrome" to "كروم", "android.vending" to "متجر بلاي",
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

    private val enByPkg = listOf(
        "com.raja.tv" to "RAJA TV", "youtube.tv.kids" to "YouTube Kids", "youtube.music" to "YouTube Music", "android.youtube" to "YouTube",
        "netflix" to "Netflix", "shahid" to "Shahid", "kick" to "Kick", "downloader" to "Downloader", "android.vending" to "Play Store",
        "android.chrome" to "Chrome", "android.videos" to "Play Movies", "tv.settings" to "Settings", "android.settings" to "Settings",
    )

    /** The app's English name (its own English label when the TV is in Arabic). */
    fun en(c: android.content.Context, pkg: String, label: String, ai: android.content.pm.ApplicationInfo?): String? {
        val p = pkg.lowercase()
        enByPkg.firstOrNull { p.contains(it.first) }?.let { return it.second }
        if (label.none { it in '\u0600'..'\u06FF' }) return label
        return try {
            val res = c.packageManager.getResourcesForApplication(pkg)
            val conf = android.content.res.Configuration(res.configuration).apply { setLocale(java.util.Locale.ENGLISH) }
            val r2 = c.createConfigurationContext(conf).let { android.content.res.Resources(res.assets, res.displayMetrics, conf) }
            val id = ai?.labelRes ?: 0
            if (id != 0) r2.getString(id).takeIf { s -> s.none { it in '\u0600'..'\u06FF' } } else null
        } catch (e: Exception) { null }
    }

    /** Arabic line (null when no Arabic name is known). */
    fun arOnly(label: String): String? = label.takeIf { s -> s.any { it in '\u0600'..'\u06FF' } }
}
