package com.raja.tv.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.LayoutDirection
import com.raja.tv.data.Store
import java.util.Locale

/** The app's language (Arabic or English), chosen by the viewer and kept on the TV. */
object Lang {
    var code by mutableStateOf("ar")
        private set

    val en: Boolean get() = code == "en"
    val direction: LayoutDirection get() = if (en) LayoutDirection.Ltr else LayoutDirection.Rtl

    /** Dates and times: Arabic month and day names with Western digits, like the rest of the screen. */
    val locale: Locale get() = if (en) Locale.ENGLISH else Locale.forLanguageTag("ar-u-nu-latn")

    private var store: Store? = null

    fun init(s: Store) {
        store = s
        code = s.language ?: if (Locale.getDefault().language == "en") "en" else "ar"
    }

    fun set(c: String) {
        code = if (c == "en") "en" else "ar"
        store?.language = code
    }
}

/** How much a selected item moves (the yellow frame is always there). */
enum class Motion(val key: String) { FULL("full"), REDUCED("reduced"), OFF("off") }

object Ui {
    var motion by mutableStateOf(Motion.FULL)
        private set

    private var store: Store? = null

    fun init(s: Store) {
        store = s
        motion = Motion.entries.firstOrNull { it.key == s.motion } ?: Motion.FULL
    }

    fun chooseMotion(m: Motion) {
        motion = m
        store?.motion = m.key
    }
}

/** Every text of the app's screens, in both languages. Content names come from the subscription as they are. */
enum class S(val ar: String, val en: String) {
    // general
    Loading("جارٍ التحميل…", "Loading…"),
    Retry("حاول مرة ثانية", "Try again"),
    Error("خطأ", "error"),
    Channels("القنوات", "Channels"),
    Movies("أفلام", "Movies"),
    Series("مسلسلات", "Series"),
    MoviesTitle("الأفلام", "Movies"),
    SeriesTitle("المسلسلات", "Series"),
    Settings("الإعدادات", "Settings"),
    Refresh("تحديث", "Refresh"),
    Refreshing("جارٍ التحديث…", "Refreshing…"),
    Search("بحث", "Search"),
    OtherLanguage("English", "العربية"),

    // home
    LatestMovies("أحدث الأفلام المضافة", "Latest movies added"),
    MoviesFromList("أفلام من اشتراكك", "Movies from your subscription"),
    LatestSeries("آخر المسلسلات المحدّثة", "Recently updated series"),
    SeriesFromList("مسلسلات من اشتراكك", "Series from your subscription"),
    SourceOrder("بترتيب قائمة الاشتراك (لا يوجد تاريخ إضافة)", "In the subscription's order (no date added)"),
    ByUpdateDate("حسب تاريخ آخر تحديث من المزوّد", "By the provider's last-update date"),
    NoMovies("ما فيه أفلام في اشتراكك.", "No movies in your subscription."),
    NoSeries("ما فيه مسلسلات في اشتراكك.", "No series in your subscription."),
    NoContent("ما وصل محتوى من الاشتراك للحين. اضغط «تحديث».", "No content from the subscription yet. Press Refresh."),
    RefreshDone("تم تحديث المحتوى.", "Content updated."),
    RefreshFailed("ما قدرنا نحدّث: %s", "Couldn't refresh: %s"),

    // the app's own update
    UpdateAvailable("تحديث جديد متوفر (%s) · اضغط للتحديث", "New update available (%s) · press to update"),
    UpdateDownloading("جارٍ تنزيل التحديث… %d٪", "Downloading the update… %d%%"),
    UpdateAllow("فعّل «السماح» لـ RAJA TV في الشاشة اللي انفتحت، ثم ارجع واضغط التحديث مرة ثانية.", "Allow RAJA TV on the screen that opened, then come back and press update again."),
    UpdateFailed("ما قدرنا ننزّل التحديث: %s", "Couldn't download the update: %s"),
    WhatsNew("وش الجديد في التحديث:", "What's new in this update:"),
    UpToDate("التطبيق على آخر إصدار.", "The app is up to date."),
    CheckUpdate("التحقق من التحديث", "Check for updates"),

    // sign-in
    Username("اسم المستخدم", "Username"),
    Password("كلمة المرور", "Password"),
    ShowPassword("إظهار كلمة المرور", "Show password"),
    SignIn("تسجيل الدخول", "Sign in"),
    SigningIn("جارٍ الدخول…", "Signing in…"),
    LoginHint("ادخل باسم المستخدم وكلمة المرور اللي وصلتك من المزوّد.", "Sign in with the username and password from your provider."),
    RajaAccount("حساب RAJA", "RAJA account"),
    NeedUserPass("اكتب اسم المستخدم وكلمة المرور.", "Enter the username and password."),
    AddUser("+ إضافة يوزر", "+ Add user"),
    AddUserTitle("إضافة يوزر جديد", "Add a new user"),
    Users("المستخدمون", "Users"),
    UsersHint("اضغط على مستخدم للانتقال له.", "Press a user to switch to it."),
    CurrentUser("الحالي", "Current"),
    DeleteUser("حذف", "Delete"),
    ConfirmDelete("اضغط مرة ثانية للحذف", "Press again to delete"),
    ErrWrong("اسم المستخدم أو كلمة المرور غير صحيحة.", "Wrong username or password."),
    ErrDisabled("اشتراكك موقوف. تواصل مع المزوّد.", "Your subscription is stopped. Contact your provider."),
    ErrExpired("انتهى اشتراكك. تواصل مع المزوّد للتجديد.", "Your subscription has expired. Contact your provider to renew."),
    ErrTooMany("محاولات كثيرة. انتظر 10 دقائق وحاول مرة ثانية.", "Too many attempts. Wait 10 minutes and try again."),
    ErrSignIn("ما قدرنا ندخل: تأكد من اتصال التلفزيون بالنت. (%s)", "Couldn't sign in: check the TV's internet connection. (%s)"),

    // first load
    LoadingContent("جارٍ تحميل القنوات والأفلام…", "Loading channels and movies…"),
    LoadFailed("ما قدرنا نحمّل الاشتراك: %s. تأكد من اتصال النت.", "Couldn't load the subscription: %s. Check the internet connection."),
    ChangeSubscription("تبديل المستخدم", "Switch user"),

    // categories
    Favorites("★ المفضلة", "★ Favourites"),
    AllChannels("كل القنوات", "All channels"),
    AllMovies("جميع الأفلام", "All movies"),
    AllSeries("جميع المسلسلات", "All series"),
    RecentMovies("أحدث الإضافات", "Recently added"),
    RecentSeries("آخر التحديثات", "Recently updated"),
    ContinueWatching("تابع المشاهدة", "Continue watching"),
    NoCategory("بدون فئة", "No category"),

    // channels
    NoFavChannels("ما فيه قنوات مفضلة للحين.\nاعرض قناة واضغط «أضف للمفضلة».", "No favourite channels yet.\nPreview a channel and press Add to favourites."),
    NoChannels("ما فيه قنوات هنا.", "No channels here."),
    Guide("دليل البرامج", "TV guide"),
    LiveNow("مباشر الآن", "Live now"),
    LeftMin("باقي %d د", "%d min left"),
    LeftHourMin("باقي %d س %d د", "%d h %d min left"),
    NextUp("التالي", "Next"),
    NoGuideChannel("لا يتوفر دليل برامج لهذه القناة.", "No TV guide for this channel."),
    NoGuideAtAll("دليل البرامج غير متوفر حالياً من اشتراكك.", "The TV guide isn't available from your subscription right now."),
    FullScreen("⛶ عرض كامل", "⛶ Full screen"),
    AddFavorite("☆ أضف للمفضلة", "☆ Add to favourites"),
    InFavorites("★ في المفضلة", "★ In favourites"),
    PreviewFailed("ما قدرنا نشغّل المعاينة.", "Couldn't play the preview."),
    PreviewHint("OK على القناة المعروضة = عرض كامل", "OK on the playing channel = full screen"),
    ChannelsCount("%d قناة", "%d channels"),

    // movies and series
    NoMoviesHere("ما فيه أفلام هنا.", "No movies here."),
    NoSeriesHere("ما فيه مسلسلات هنا.", "No series here."),
    Watch("▶ مشاهدة", "▶ Watch"),
    Details("ⓘ التفاصيل", "ⓘ Details"),
    Episodes("▶ الحلقات", "▶ Episodes"),
    SelectItem("اختر عنواناً لعرض تفاصيله.", "Select a title to see its details."),
    SeasonsCount("%d موسم", "%d seasons"),
    EpisodesCount("%d حلقة", "%d episodes"),
    ResumeFrom("▶ كمّل من %s", "▶ Resume from %s"),
    Play("▶ تشغيل", "▶ Play"),
    FromStart("من البداية", "From the start"),
    Trailer("المقطع الدعائي", "Trailer"),
    Director("الإخراج: %s", "Director: %s"),
    Cast("التمثيل: %s", "Cast: %s"),
    Similar("أفلام مشابهة", "Similar movies"),
    ContinueEpisode("▶ كمّل: م%d ح%d", "▶ Continue: S%d E%d"),
    FromFirstEpisode("▶ شاهد من أول حلقة", "▶ Watch from episode 1"),
    SeasonN("الموسم %d", "Season %d"),
    EpisodeN("الحلقة %d", "Episode %d"),
    EpisodesFailed("ما قدرنا نحمّل الحلقات. جرّب مرة ثانية.", "Couldn't load the episodes. Try again."),
    NoEpisodes("ما فيه حلقات.", "No episodes."),
    StoppedAt("وقفت عند %s من %s", "Stopped at %s of %s"),
    EpisodeTitle("%s - م%d ح%d", "%s - S%d E%d"),

    // search
    SearchHint("ابحث في القنوات والأفلام والمسلسلات", "Search channels, movies and series"),
    TypeTwo("اكتب حرفين أو أكثر.", "Type two letters or more."),
    NothingFound("ما لقينا شي بهذا الاسم.", "Nothing found by that name."),
    ResultsChannels("القنوات (%d)", "Channels (%d)"),
    ResultsMovies("الأفلام (%d)", "Movies (%d)"),
    ResultsSeries("المسلسلات (%d)", "Series (%d)"),

    // settings
    Account("حسابي", "My account"),
    SignInWith("الدخول", "Sign-in"),
    Server("الخادم", "Server"),
    User("المستخدم", "User"),
    Status("الحالة", "Status"),
    Active("فعّال", "Active"),
    Expires("ينتهي", "Expires"),
    NoExpiry("بدون تاريخ انتهاء", "No expiry date"),
    Connections("الاتصالات", "Connections"),
    ConnectionsOf("%s من %s", "%s of %s"),
    M3uList("قائمة M3U", "M3U list"),
    Content("المحتوى", "Content"),
    ContentCounts("%d قناة · %d فيلم · %d مسلسل", "%d channels · %d movies · %d series"),
    NoGuide("ما فيه دليل", "No guide"),
    GuideCount("%d قناة لها برامج", "%d channels with programmes"),
    RefreshContent("تحديث المحتوى", "Refresh content"),
    RefreshGuide("تحديث دليل البرامج", "Refresh TV guide"),
    GuideDone("تم تحديث دليل البرامج.", "TV guide updated."),
    GuideFailed("ما قدرنا نحدّث الدليل: %s", "Couldn't refresh the guide: %s"),
    LanguageLabel("اللغة", "Language"),
    MotionLabel("حركة التحديد", "Selection motion"),
    MotionFull("كاملة", "Full"),
    MotionReduced("مخففة", "Reduced"),
    MotionOff("بدون حركة", "Off"),
    ClearHistory("حذف سجل المشاهدة", "Clear watch history"),
    ClearHistoryConfirm("اضغط مرة ثانية لحذف السجل", "Press again to clear the history"),
    HistoryCleared("انحذف سجل المشاهدة.", "Watch history cleared."),
    OpenLast("افتح آخر قناة لما يشتغل التطبيق", "Open the last channel when the app starts"),
    ScoreClockOn("ساعة نتائج RAJA TV فوق المباريات", "RAJA TV score clock over matches"),
    GoalAnimOn("أنميشن الأهداف", "Goal animation"),
    ClockDelay("تأخير البث إذا ما انقرت ساعة القناة: %s ثانية", "Stream delay when the channel clock cannot be read: %s s"),
    SyncOn("المزامنة: بساعة القناة", "Sync: channel clock"),
    SyncManual("المزامنة: تأخير يدوي %s ثانية", "Sync: manual delay %s s"),
    GoalWord("هدف!", "GOAL!"),
    ClockTestOn("أظهر «قناة اختبار ساعة المباراة» في قسم RAJA TV", "Show the match clock test channel under RAJA TV"),
    ClockTestName("قناة اختبار ساعة المباراة", "Match clock test channel"),
    ClockTestIntro("تشغّل آخر قناة شاهدتها وفوقها ساعة المباراة بأحداث تجريبية. افتحها بملء الشاشة.", "Plays the last channel you watched with the match clock and test events over it. Open it full screen."),
    TestBadge("تجربة • أحداث تجريبية وليست مباراة حقيقية", "TEST • test events, not a real match"),
    TestHome("الفريق (أ) - تجريبي", "Team A (test)"),
    TestAway("الفريق (ب) - تجريبي", "Team B (test)"),
    TestSentOff("طرد لاعب تجريبي من %s", "Test player sent off: %s"),
    TestRedAndOff("بطاقة حمراء وطرد", "Red card, sent off"),
    TestAttackOff("إلغاء الهجمة", "Attack called off"),
    TestReviewing("جارٍ مراجعة الحالة", "Reviewing the incident"),
    TestGoalStands("القرار: تأكيد الهدف", "Decision: goal stands"),
    TestGoalOff("القرار: إلغاء الهدف", "Decision: goal disallowed"),
    TestGoalHeld("هدف تجريبي وصل، يظهر بعد %s ث (التأخير اليدوي)", "Test goal received, shown in %s s (manual delay)"),
    TestSyncTitle("المزامنة وتأخير البث", "Sync and stream delay"),
    TestMeasuring("جارٍ فحص البث…", "Checking the stream…"),
    TestNotLive("تعذّر القياس: هذا المحتوى ليس بثًا مباشرًا", "Cannot measure: this is not a live stream"),
    TestMeasured("تأخير البث المقاس فعليًا: %s ث (من توقيت داخل البث)", "Measured stream delay: %s s (from timing inside the stream)"),
    TestNoStamp("تعذّر القياس: البث لا يرسل توقيت إنتاج الصورة. يُستخدم التأخير اليدوي", "Cannot measure: the stream sends no production time. The manual delay is used"),
    TestBuffer("المخزون المؤقت: %s ث (ليس تأخير البث الكامل)", "Buffer: %s s (not the full stream delay)"),
    TestScreenClock("ساعة القناة على الشاشة: %s", "Channel clock on screen: %s"),
    TestNoScreenClock("ما انقرت ساعة القناة من الصورة", "No channel clock read from the picture"),
    TestManual("التأخير اليدوي من الإعدادات: %s ث", "Manual delay from Settings: %s s"),
    MenuTitle("أحداث تجريبية", "Test events"),
    MenuGoalA("هدف للفريق (أ)", "Goal: team A"),
    MenuGoalB("هدف للفريق (ب)", "Goal: team B"),
    MenuRed("بطاقة حمراء وطرد", "Red card"),
    MenuSecondYellow("إنذار ثانٍ وطرد", "Second yellow"),
    MenuOffside("تسلل", "Offside"),
    MenuVarStands("VAR: تأكيد الهدف", "VAR: goal stands"),
    MenuVarOff("VAR: إلغاء الهدف", "VAR: goal disallowed"),
    MenuToHls("جرّب صيغة HLS للقياس", "Try HLS for measuring"),
    MenuToTs("ارجع لصيغة TS", "Back to TS"),
    MenuReset("تصفير النتيجة", "Reset the score"),
    MenuHint("▲ ▼ تنقّل • OK تشغيل • رجوع إغلاق", "▲ ▼ move • OK fire • Back close"),
    MenuOpenHint("اضغط OK لقائمة الأحداث التجريبية • ◀ ▶ قناة أخرى", "Press OK for the test events • ◀ ▶ other channel"),
    MatchToday("مباراة اليوم", "Today's match"),
    MatchSports("القنوات الرياضية", "Sports channels"),
    MixSuggested("المقترحة", "Suggested"),
    MixTooMany("خطّك ما يسمح بتشغيل قناتين مع بعض: رجعنا للصوت الأصلي. يحتاج خط لجهازين أو اشتراك مربوط من اللوحة.", "Your line cannot play two channels at once: back to the original sound. It needs a two-device line or a linked subscription."),
    MatchPickPicture("١. اختر القناة اللي تبي صورتها", "1. Choose the channel for the picture"),
    MatchPickPictureHint("القنوات الرياضية أولًا، ومعها اللي تعرضه الحين من دليل البرامج.", "Sports channels first, with what they show now."),
    MatchPickSound("٢. اختر قناة المعلّق", "2. Choose the commentary channel"),
    MatchChange("تغيير الصورة والمعلّق", "Change picture and commentary"),
    MatchClockOn("ساعة المباراة: ظاهرة", "Match clock: shown"),
    MatchClockOff("ساعة المباراة: مخفية", "Match clock: hidden"),
    MatchSection("مباراة اليوم", "Today's match"),
    MixReset("إعادة ضبط", "Reset"),
    MixAuto("التزامن التلقائي غير متاح لهالقنوات: اضبطه بالأزرار، وينحفظ لهالقناتين.", "Automatic sync is not available for these channels: set it with the buttons; it is kept for this pair."),
    ExternalPlayerOn("شغّل بمشغل خارجي (RAJA Player أو VLC أو MX)", "Play in an external player (RAJA Player, VLC, MX)"),
    NoExternalPlayer("ما فيه مشغل خارجي مثبت. يشتغل هنا.", "No external player installed. Playing here."),
    PickPlayer("اختر المشغل", "Choose a player"),
    ScoreSection("ساعة النتائج: اربط القناة بمباراة", "Score clock: link this channel to a match"),
    ScoreUnlink("إلغاء ربط المباراة", "Unlink the match"),
    GoalFor("هدف لـ%s", "Goal for %s"),
    ScoreFixed("تصحيح النتيجة", "Score corrected"),
    HalfTime("استراحة", "Half-time"),
    FullTime("انتهت", "Full time"),
    ShowAdult("أظهر محتوى الكبار", "Show adult content"),
    Disclaimer("RAJA TV مشغّل وسائط فقط، وما يوفّر أي قنوات أو محتوى. استخدمه مع اشتراك من مزوّد مرخّص.", "RAJA TV is a media player only and provides no channels or content. Use it with a subscription from a licensed provider."),
    VersionLabel("الإصدار %s", "Version %s"),

    // player
    ResumedAt("كمّلنا من %s · اضغط ⏮ للبداية", "Resumed at %s · press ⏮ to start over"),
    SeekForward("⏩ +%d ثانية", "⏩ +%d s"),
    SeekBack("⏪ −%d ثانية", "⏪ −%d s"),
    NoChannelNumber("ما فيه قناة رقم %d", "No channel number %d"),
    LastEpisode("هذي آخر حلقة", "This is the last episode"),
    FromStartNote("⏮ من البداية", "⏮ From the start"),
    CantPlay("ما قدرنا نشغّل هذا المحتوى. جرّب مرة ثانية بعدين.", "Couldn't play this. Try again later."),
    ChannelDown("القناة ما تشتغل حالياً… نعيد المحاولة", "The channel isn't working right now… retrying"),
    Reconnecting("انقطع الاتصال… نعيد المحاولة", "Connection lost… retrying"),
    NowShowing("الحين: %s  ·  %s", "Now: %s  ·  %s"),
    NextShowing("بعده: %s %s", "Next: %s %s"),
    LiveHints("▲▼ القنوات · OK أو ◀ القائمة · الأرقام للانتقال لقناة · Menu الصوت والترجمة والصورة", "▲▼ channels · OK or ◀ list · digits jump to a channel · Menu audio, subtitles, picture"),
    VodHints("OK إيقاف/تشغيل · ◀▶ ترجيع وتقديم (اضغط مطوّل للأسرع) · ▲ الصوت والترجمة والسرعة", "OK pause/play · ◀▶ rewind/forward (hold for faster) · ▲ audio, subtitles, speed"),
    VodHintsEpisodes(" · ▼ الحلقات", " · ▼ episodes"),
    Remaining("باقي %s", "%s left"),
    NextLabel("التالي: %s", "Next: %s"),
    NextIn("الحلقة التالية خلال %d", "Next episode in %d"),
    NextActions("OK شغّلها الآن · رجوع للإلغاء", "OK play now · Back to cancel"),
    NowMark("● الحين", "● Now"),
    Audio("الصوت", "Audio"),
    Subtitles("الترجمة", "Subtitles"),
    NoSubtitles("بدون ترجمة", "Off"),
    PictureSize("حجم الصورة", "Picture size"),
    UpscaleSection("رفع دقة الصورة", "Upscale picture"),
    UpscaleOff("إيقاف (تكبير الجهاز العادي)", "Off (the device's own scaling)"),
    UpscaleOn("تشغيل (حدّة أعلى بدقة الشاشة)", "On (sharper, at the screen's resolution)"),
    UpscaleOnNote("رفع دقة الصورة: يعمل", "Upscale picture: on"),
    UpscaleOffNote("رفع دقة الصورة: متوقف", "Upscale picture: off"),
    UpscaleTripped("أُوقف رفع دقة الصورة: الجهاز ما قدر يشغّله بسلاسة", "Upscale turned off: this device could not run it smoothly"),
    CleanSection("منظّف البكسلة (تجريبي)", "Pixel cleaner (experimental)"),
    CleanOff("إيقاف (الصورة الأصلية)", "Off (original picture)"),
    CleanLight("خفيف", "Light"),
    CleanMedium("متوسط", "Medium"),
    CleanStrong("قوي", "Strong"),
    CleanNote("منظّف البكسلة: %s", "Pixel cleaner: %s"),
    CleanTripped("أُوقف منظّف البكسلة: الجهاز ما قدر يشغّله بسلاسة", "Pixel cleaner turned off: this device could not run it smoothly"),
    Speed("السرعة", "Speed"),
    NormalSpeed("عادية", "Normal"),
    Fit("ملاءمة الشاشة", "Fit screen"),
    Zoom("تكبير بدون أطراف سوداء", "Zoom (no black bars)"),
    Stretch("تمديد على كامل الشاشة", "Stretch to full screen"),
    Boxed("مربع (صورة أوضح)", "Box (sharper picture)"),
    NoExtraAudio("ما فيه مسارات صوت إضافية لهذا البث.", "No extra audio tracks for this stream."),
    TrackN("مسار %d", "Track %d"),

    // film and series requests
    RequestMovie("اطلب فيلم", "Request a film"),
    RequestShow("اطلب مسلسل", "Request a series"),
    RequestTitle("اطلب فيلم أو مسلسل", "Request a film or series"),
    RequestHint("مو لاقي اللي تبيه؟ اكتب اسمه ونجيبه لك إن شاء الله، ويوصلك تنبيه هنا لما يصير موجود.", "Can't find it? Type its name and we'll ask for it; you'll be told here when it's in."),
    RequestKindMovie("فيلم", "Film"),
    RequestKindShow("مسلسل", "Series"),
    RequestName("اسم الفيلم أو المسلسل", "Name of the film or series"),
    RequestSend("أرسل الطلب", "Send request"),
    RequestTurnedDown("طلبك «%s» ما انقبل: %s · اضغط تعدّله", "\"%s\" was turned down: %s · press to fix it"),
    FindOpen("🔍 بحث", "🔍 Search"),
    FindClose("✕ إغلاق البحث", "✕ Close search"),
    FindInList("ابحث في هذه القائمة", "Search this list"),
    SortNew("المضاف حديثًا", "Newest"),
    SortOld("الأقدم", "Oldest"),
    MixSection("التعليق", "Commentary"),
    MixOption("تعليق من قناة ثانية…", "Commentary from another channel…"),
    MixPick("اختر قناة التعليق", "Pick the commentary channel"),
    MixFromLink("من خطك الثاني. الصورة تبقى من هذه القناة، والصوت من القناة اللي تختارها.", "From your second line. The picture stays; the sound comes from the channel you pick."),
    MixFromSame("الصورة تبقى من هذه القناة، والصوت من القناة اللي تختارها (يحتاج خط لجهازين).", "The picture stays; the sound comes from the channel you pick (needs a line for two devices)."),
    MixNone("ما لقينا قنوات.", "No channels found."),
    MixNotAllowed("هذي الميزة تحتاج خط ثاني مربوط من المزوّد، أو خط يسمح بجهازين. تواصل مع المزوّد.", "This needs a second line linked by your provider, or a line for two devices. Contact your provider."),
    MixOriginal("الصوت الأصلي", "Original sound"),
    MixSame("✓ نفس المباراة:", "✓ Same match:"),
    MixOn("التعليق من %s", "Commentary from %s"),
    MixSync("ضبط التزامن", "Sync"),
    MixPreview("قناة الصوت: %s", "Sound from: %s"),
    MixPreviewNo("جهازك ما يقدر يعرض القناتين مع بعض. اضبط بالسمع.", "This device can't show both channels at once. Sync by ear."),
    MixSyncHint("اضغط لين يتطابق صوت المعلّق مع اللقطة. يتحفظ لهذي القناتين.", "Press until the commentary matches the picture. Kept for these two channels."),
    MixLater("الصوت متأخر %s ث", "Sound %s s later"),
    MixEarlier("الصوت مبكر %s ث", "Sound %s s earlier"),
    MixEven("بدون فرق", "No difference"),
    MixSoundEarlier("◀ الصوت أبكر", "◀ Sound earlier"),
    MixSoundLater("الصوت أتأخر ▶", "Sound later ▶"),
    Done("تم", "Done"),
    SignInAgain("لحماية بياناتك، سجّل دخولك مرة ثانية.", "To keep your details safe, please sign in again."),
    RequestPick("اختر العمل من IMDb (يعبّي السنة والصورة):", "Pick it from IMDb (fills the year and picture):"),
    RequestPicked("✓ من IMDb: %s", "✓ From IMDb: %s"),
    RequestYear("سنة الإنتاج (اختياري)", "Year (optional)"),
    RequestSeasons("المواسم، مثل 1-3 (اختياري)", "Seasons, e.g. 1-3 (optional)"),
    RequestSubtitled("مترجم", "Subtitled"),
    RequestDubbed("مدبلج", "Dubbed"),
    RequestSent("وصل طلبك ✓ نبلغك لما يصير موجود.", "Request received ✓ We'll tell you when it's in."),
    RequestAgain("طلبته من قبل، وهو تحت المتابعة.", "You've already asked for it; it's on its way."),
    RequestFor("اطلب «%s»", "Request \"%s\""),
    MyRequests("طلباتي", "My requests"),
    NoRequests("ما طلبت شي بعد.", "No requests yet."),
    Schedule("جدول المباريات", "Match schedule"),
    ScheduleRowSub("مباريات اليوم بتوقيت السعودية والقنوات الناقلة", "Today's matches, Saudi time, and their channels"),
    ScheduleFailed("ما قدرنا نحمّل جدول المباريات", "Couldn't load the match schedule"),
    ScheduleEmpty("ما فيه مباريات اليوم", "No matches today"),
    ScheduleCount("%d مباراة اليوم", "%d matches today"),
    ScheduleLive("مباشر", "Live"),
    ScheduleEnded("انتهت", "Full time"),
    ScheduleKsaTime("بتوقيت السعودية", "Saudi time"),
    ScheduleCommentator("🎙️ تعليق: %s", "🎙️ Commentary: %s"),
    ScheduleChannels("📺 القنوات: %s", "📺 Channels: %s"),
    NotAvailable("غير متوفر", "Not available"),
    NewArrivals("جديد الأفلام والمسلسلات", "New films and series"),
    NewUpdated("آخر تحديث: %s · يتحدث كل 12 ساعة", "Updated %s · every 12 hours"),
    NewUpdating("جاري التحديث من السيرفر…", "Updating from the server…"),
    NewFailed("ما قدرنا نوصل للسيرفر. هذي آخر قائمة محفوظة (%s)", "Couldn't reach the server. Last saved list (%s)"),
    NewNoDates("سيرفر اشتراكك ما يعطي تاريخ إضافة الأفلام والمسلسلات، فما نقدر نعرف الجديد منها.", "Your server doesn't give the date titles were added, so the new ones can't be told apart."),
    NewEmpty("ما فيه أفلام أو مسلسلات في اشتراكك.", "No films or series in your subscription."),
    NewEpisode("حلقة جديدة", "New episode"),
    NewOpenHint("اضغط OK لفتح القائمة", "Press OK to open"),
    NewSeasonEpisode("الموسم %d · الحلقة %d", "Season %d · Episode %d"),
    NewEpisodeUnknown("رقم الحلقة ما يوفره السيرفر", "The server doesn't give the episode number"),
    NewCategory("القسم: %s", "Category: %s"),
    NewCategoryUnknown("القسم ما يوفره السيرفر", "The server doesn't give the category"),
    NewArrived("🆕 وصل الآن", "🆕 Just in"),
    NewOffline("بدون اتصال بالسيرفر · نعرض آخر عرض ونعيد المحاولة تلقائيًا", "Server not reachable · showing the last show, trying again"),
    NewChecked("آخر فحص للجديد: %s", "Last checked: %s"),
    NewKindEpisode("مسلسل · حلقة جديدة", "Series · new episode"),
    KindMovie("فيلم", "Film"),
    KindSeries("مسلسل", "Series"),
    AgoNow("الحين", "Just now"),
    AgoMinutes("قبل %d دقيقة", "%d min ago"),
    AgoHours("قبل %d ساعة", "%d h ago"),
    AgoYesterday("أمس", "Yesterday"),
    AgoDays("قبل %d يوم", "%d days ago"),
    PaperChannel("القناة الناقلة", "Channel"),
    PaperVenue("الملعب", "Stadium"),
    PaperTime("موعد المباراة", "Kick-off"),
    PhoneHome("الرئيسية", "Home"),
    PhoneNewSub("أحدث ما انضاف لسيرفر اشتراكك", "The newest on your server"),
    NowLabel("الآن:", "Now:"),
    PhoneNoEpisodes("ما قدرنا نجيب الحلقات. جرّب بعد شوي.", "Couldn't load the episodes. Try again shortly."),
    PhoneSeason("الموسم %d", "Season %d"),
    PhoneEpisode("الحلقة %d", "Episode %d"),
    MyDownloads("تحميلاتي", "My downloads"),
    DlStart("⬇ تحميل", "⬇ Download"),
    DlSeason("⬇ تحميل الموسم %d", "⬇ Download season %d"),
    DlSeasonAdded("انضافت %d حلقة لقائمة التحميل", "%d episodes added to downloads"),
    DlCancelSeason("✕ إلغاء تحميل الموسم", "✕ Cancel the season"),
    DlQueued("في الانتظار", "Waiting in the queue"),
    DlQueuedShort("⏳ بالانتظار", "⏳ Queued"),
    DlRunning("جاري التحميل %d%% · %s من %s", "Downloading %d%% · %s of %s"),
    DlRunningNoSize("جاري التحميل · %s", "Downloading · %s"),
    DlPaused("متوقف مؤقتًا", "Paused"),
    DlWaiting("انقطع الاتصال، يكمل لحاله لما يرجع", "Connection lost, will go on by itself"),
    DlDone("✓ جاهز بدون إنترنت · %s", "✓ Ready offline · %s"),
    DlDoneShort("✓ محمّل", "✓ Downloaded"),
    DlRetry("↻ إعادة التحميل", "↻ Try again"),
    DlGoOn("كمّل", "Resume"),
    DlPause("⏸ إيقاف", "⏸ Pause"),
    DlCancel("✕ إلغاء", "✕ Cancel"),
    DlDelete("🗑 حذف", "🗑 Delete"),
    DlNone("ما حمّلت شي للحين. افتح فيلم أو مسلسل واضغط «تحميل».", "Nothing downloaded yet. Open a film or series and press Download."),
    DlSpace("المساحة المتوفرة: %s · المحمّل: %s", "Free space: %s · Downloaded: %s"),
    DlLowSpace("المساحة قليلة", "Space is low"),
    DlWhyStream("هذا المحتوى يُبث بأجزاء (HLS) وما يدعم التحميل.", "This is streamed in parts (HLS) and can't be downloaded."),
    DlWhyNotFile("السيرفر ما أعطى ملف فيديو قابل للحفظ.", "The server didn't give a video file that can be saved."),
    DlWhyRefused("السيرفر رفض التحميل (الاشتراك أو مزود الخدمة ما يسمح).", "The server refused (the subscription or provider doesn't allow it)."),
    DlWhyGone("الملف مو موجود في السيرفر.", "The file isn't on the server."),
    DlWhySpace("المساحة ما تكفي. احذف تحميلات وجرّب مرة ثانية.", "Not enough space. Delete some downloads and try again."),
    DlWhyNetwork("انقطع الاتصال.", "Connection lost."),
    DlWhyStorage("ما قدرنا نحفظ الملف على الجهاز.", "Couldn't save the file on the device."),
    UnitGB("جيجا", "GB"),
    UnitMB("ميجا", "MB"),
    UnitKB("كيلو", "KB"),
    OpeningChannel("جاري فتح القناة…", "Opening the channel…"),
    TodayMatches("مباريات اليوم", "Today's matches"),
    ScheduleNext("باقي مباريات اليوم", "More matches today"),
    ScheduleRetrying("نعيد المحاولة تلقائيًا خلال ثواني…", "Trying again in a few seconds…"),
    ReqNew("قيد الطلب", "Requested"),
    ReqSent("أُرسل للمزوّد", "Sent to the provider"),
    ReqAvailable("متوفر ✓", "Available ✓"),
    ReqRejected("غير متوفر عند المزوّد", "Not available from the provider"),
    RequestReady("✅ طلبك «%s» صار موجود · اضغط تشوفه", "✅ \"%s\" you asked for is in · press to see it");

    /** In the viewer's language (read inside a screen, it redraws when the language changes). */
    val t: String get() = if (Lang.en) en else ar

    fun f(vararg args: Any?): String = String.format(Lang.locale, t, *args)
}

/** What an update fixes, in the viewer's language (Arabic when there is no English). */
fun notesOf(v: com.raja.tv.data.Updater.Version): List<String> = if (Lang.en && v.notesEn.isNotEmpty()) v.notesEn else v.notesAr

/** «باقي 25 د» / «باقي 1 س 10 د» until [end]. */
fun leftText(end: Long, now: Long): String {
    val min = ((end - now + 59_999L) / 60_000L).coerceAtLeast(1L).toInt()
    return if (min >= 60) S.LeftHourMin.f(min / 60, min % 60) else S.LeftMin.f(min)
}

/** A category name from the subscription, with the app's own placeholder name translated. */
fun catLabel(name: String): String = if (name == "بدون فئة") S.NoCategory.t else name
