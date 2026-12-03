package com.raja.sadu

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*

object Cup {
    val styles = arrayOf("تطريز الوشاح","تذكرة ورقية","خشب محفور","فضة مصقولة","حجر منقوش","زجاج مدخّن","نسيج كربوني","عملة نحاسية","بلاط خزفي","شارة جلدية","قميص مخطط","شاشة مضيئة")
    private val categories = listOf("توتنهام","الشباب","الاتحاد","ريال مدريد","الدوري السعودي","الدوري الإنجليزي","الدوري الإسباني")
    private val titles = listOf("المدرج","نفق الجماهير","شباك التذاكر","مقصورة التعليق","خزانة الكؤوس","رايات الملعب")
    private val groups = listOf("eng.1","ksa.1","ksa.1","esp.1","ksa.1","eng.1","esp.1")
    val scenes = categories.flatMapIndexed { c, category -> titles.mapIndexed { j,title ->
        val slots = (0..4).map { i ->
            val x = 77 + i*370
            Slot(if(i==4) "apps" else "", R4(x,749,x+288,1037),Color.WHITE,true)
        }
        Scene("cup_${c}_${j}", "$category | $title",R4(1640,24,1890,99),Color.WHITE,false,slots,dates=true,free=true,group=groups[c])
    } }
    fun active(s:Scene) = s.key.startsWith("cup_")
    private fun category(s:Scene) = s.key.split('_')[1].toInt()
    fun defaultStyle(s:Scene) = (listOf(3,0,1,5,7,9)[s.key.substringAfterLast('_').toInt()] + category(s)*2)%12
    private val identities = listOf(
        "142659|توتنهام|tottenham","444950|الشباب|al shabab","efb810|الاتحاد|al ittihad","b7a377|ريال مدريد|real madrid",
        "ba1c34|آرسنال|أرسنال|arsenal","164dc7|الهلال|al hilal","dfb126|النصر|al nassr","138258|الأهلي|al ahli",
        "982248|برشلونة|barcelona","b82d43|أتلتيكو مدريد|أتلتيكو|atletico","c9253e|ليفربول|liverpool","65b2d7|مانشستر سيتي|manchester city"
    ).map { it.split('|') }
    private fun identity(name:String):Int {
        val key=Schedule.key(name).replace("-","")
        return identities.indexOfFirst { row -> row.drop(1).any { key.contains(Schedule.key(it)) } }
    }
    fun peak(s:Scene, matches:List<Match>):Match? {
        val c=category(s)
        val available=matches.filter { !it.done && (if(c<4) identity(it.home)==c || identity(it.away)==c else it.code==s.group) }
        val day=available.minByOrNull { it.ko }?.let { Dates.riyadhDay(it.ko) } ?: return null
        return available.filter { Dates.riyadhDay(it.ko)==day }.sortedWith(compareByDescending<Match>{it.live}
            .thenByDescending { (if(identity(it.home)>=0) 1 else 0)+(if(identity(it.away)>=0) 1 else 0) }.thenBy {it.ko}).first()
    }
    fun color(name:String):Int {
        val id=identity(name)
        val c=if(id>=0) Color.parseColor("#"+identities[id][0]) else Color.HSVToColor(floatArrayOf(((name.hashCode().toLong() and 65535L)%360L).toFloat(),0.45f,0.62f))
        return Color.argb(140,Color.red(c),Color.green(c),Color.blue(c))
    }
    fun tile(a:MainActivity, f:FrameLayout, style:Int, sym:String?,app:MainActivity.App?,ar:String,en:String) {
        val ink=if(style in listOf(1,3,4,8)) Color.rgb(33,37,41) else Color.rgb(249,244,228)
        val body=LinearLayout(a).apply { orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER }
        val mark=ImageView(a)
        val shape=Material.markShape(a,sym,app?.icon,Ui.px(112))
        if(shape!=null){mark.setImageBitmap(shape);mark.setColorFilter(ink)} else mark.setImageDrawable(app?.icon)
        body.addView(mark,LinearLayout.LayoutParams(Ui.px(108),Ui.px(108)))
        for((name,size) in listOf(ar to 34f,en to 24f)) body.addView(Ui.text(a,size,ink,bold=true).apply {
            text=name;gravity=Gravity.CENTER;isSingleLine=true;ellipsize=android.text.TextUtils.TruncateAt.END
        },LinearLayout.LayoutParams(Ui.MATCH,Ui.WRAP))
        f.addView(body,FrameLayout.LayoutParams(Ui.MATCH,Ui.MATCH))
    }
}
