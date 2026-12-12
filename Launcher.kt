package local.cinema.lite

import android.app.*
import android.os.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.text.*
import android.view.*
import android.widget.*
import android.util.LruCache
import android.window.OnBackInvokedDispatcher
import org.json.*
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

private const val API = "https://website-api.qfxcinemas.com/api/v3/external/"
private const val INK = 0xff0e1119.toInt()
private const val TILE = 0xff1c2230.toInt()
private const val GRAY = 0xffb3bccf.toInt()
private const val ORANGE = 0xffffad54.toInt()
private const val WHITE = -1
private fun JSONObject.s(k:String) = if (isNull(k)) "" else optString(k).trim()
private fun JSONObject.rows(k:String):List<JSONObject> {
    val a=optJSONArray(k) ?: return emptyList()
    return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
}
private class ScheduleUnavailable:Exception()
private fun fetch(path:String):List<JSONObject> {
    val c=URL(API+path).openConnection()
    c.connectTimeout=10000
    c.readTimeout=18000
    c.useCaches=false
    if ((c as java.net.HttpURLConnection).responseCode in listOf(401,403)) {
        c.disconnect()
        throw ScheduleUnavailable()
    }
    val json=JSONObject(c.getInputStream().bufferedReader().use { it.readText() })
    check(json.optBoolean("status") && json.has("Records"))
    return json.optJSONObject("Records")?.rows("data") ?: json.rows("Records")
}
private fun JSONObject.content()=rows("languageSpecificImages").firstOrNull() ?: JSONObject()
private fun JSONObject.title()=s("movie_title")
private fun JSONObject.lang()=s("lang_names").ifBlank { s("lang_name") }.ifBlank {
    rows("trailer_array").firstOrNull()?.s("lang_name").orEmpty()
}
private fun JSONObject.key()=s("movie_id")
private fun pieces(vararg fields:String)=fields.filter { it.isNotBlank() }.joinToString("  ·  ")
private fun date(offset:Int):String {
    val zone=TimeZone.getTimeZone("Asia/Kathmandu")
    val calendar=Calendar.getInstance(zone).apply { add(Calendar.DATE,offset) }
    return SimpleDateFormat("yyyy-MM-dd",Locale.US).apply { timeZone=zone }.format(calendar.time)
}
private fun pretty(value:String):String = runCatching {
    val d=SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(value)!!
    SimpleDateFormat("EEE, d MMM yyyy",Locale.US).format(d)
}.getOrDefault(value)
private fun slots(movie:JSONObject):List<String> {
    val result=mutableListOf<String>()
    for (screen in movie.rows("screens")) for (day in screen.rows("shows")) {
        for (show in day.rows("shows")) {
            if (show.s("ss_is_active")=="N" || show.s("is_sch_disable")=="Y") continue
            val time=show.s("ss_start_show_time")
            if (time.isBlank()) continue
            result.add(day.s("date")+"|"+pieces(time,screen.s("screen_name"),screen.s("lang_name"),show.s("mf_name")))
        }
    }
    return result.distinct().sorted()
}

internal fun Activity.qfxLogo(center:Boolean)=ImageView(this).apply {
    contentDescription="QFX Doomed"
    scaleType=if(center) ImageView.ScaleType.FIT_CENTER else ImageView.ScaleType.FIT_START
    setImageResource(resources.getIdentifier("qfx_wordmark","drawable",packageName))
}

class Launcher:Activity() {
    private val network=Executors.newFixedThreadPool(3)
    private val images=Executors.newFixedThreadPool(3)
    private val cache=object:LruCache<String,Bitmap>(20*1024*1024) {
        override fun sizeOf(k:String,v:Bitmap)=v.byteCount
    }
    private lateinit var prefs:android.content.SharedPreferences
    private var saved=mutableSetOf<String>()
    private fun loadPreferences(profileId:String) {
        val file=if(profileId.isEmpty()) "catalog" else "catalog_"+profileId
        prefs=getSharedPreferences(file,MODE_PRIVATE)
        saved=prefs.getStringSet("saved",emptySet()).orEmpty().toMutableSet()
        venue=prefs.getString("venue","").orEmpty()
    }
    private lateinit var root:LinearLayout
    private lateinit var home:LinearLayout
    private lateinit var grid:LinearLayout
    private lateinit var tabs:LinearLayout
    private lateinit var search:EditText
    private lateinit var info:TextView
    private lateinit var scroll:ScrollView
    private var now=listOf<JSONObject>()
    private var soon=listOf<JSONObject>()
    private var venues=listOf<JSONObject>()
    private var venue=""
    private var tab=0
    private var busy=false
    private var failed=false
    private var detail=""
    private var week=0
    private var request=0
    private val schedules=mutableMapOf<String,Pair<Long,List<JSONObject>>>()
    private fun dp(x:Int)=(x*resources.displayMetrics.density).toInt()
    private fun box(row:Boolean=false)=LinearLayout(this).apply {
        orientation=if(row) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
    }
    private fun LinearLayout.put(v:View,gap:Int=0,weight:Float=0f,height:Int=-2) {
        val row=orientation==LinearLayout.HORIZONTAL
        val w=if(row) { if(weight>0) 0 else -2 } else -1
        addView(v,LinearLayout.LayoutParams(w,height,weight).apply {
            if(row) leftMargin=dp(gap) else topMargin=dp(gap)
        })
    }
    private fun bg(color:Int,r:Int=14)=GradientDrawable().apply { setColor(color);cornerRadius=dp(r).toFloat() }
    private fun text(value:String,size:Int=14,color:Int=WHITE,strong:Boolean=false)=TextView(this).apply {
        text=value
        textSize=size.toFloat()
        setTextColor(color)
        if(strong) typeface=Typeface.DEFAULT_BOLD
    }
    private fun chip(value:String,on:Boolean=false,click:()->Unit)=text(value,14,if(on) INK else WHITE,true).apply {
        gravity=Gravity.CENTER
        background=bg(if(on) ORANGE else TILE)
        minHeight=dp(46)
        setPadding(dp(10),dp(6),dp(10),dp(6))
        isFocusable=true
        setOnClickListener { click() }
    }
    private fun poster(m:JSONObject):ImageView {
        val url=m.content().s("artwork")
        val v=ImageView(this).apply {
            scaleType=ImageView.ScaleType.FIT_CENTER
            background=bg(TILE)
            clipToOutline=true
            contentDescription=m.title()+" poster"
        }
        val hit=cache.get(url)
        if(hit!=null) v.setImageBitmap(hit)
        else if(url.startsWith("https://qfx-images.qfxcinemas.com/") || url.startsWith("https://website-api.qfxcinemas.com/")) {
            images.execute {
                val bitmap=runCatching {
                    val c=URL(url).openConnection().apply { connectTimeout=9000;readTimeout=15000 }
                    val bytes=c.getInputStream().use { it.readBytes() }
                    val options=BitmapFactory.Options().apply { inSampleSize=1; inJustDecodeBounds=true }
                    BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
                    while(options.outWidth/options.inSampleSize>850) options.inSampleSize*=2
                    options.inJustDecodeBounds=false
                    BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
                }.getOrNull()
                if(bitmap==null) runOnUiThread { if(!isDestroyed) v.contentDescription=m.title()+" poster unavailable" } else {
                    cache.put(url,bitmap)
                    runOnUiThread { if(!isDestroyed) v.setImageBitmap(bitmap) }
                }
            }
        }
        return v
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        if(Build.VERSION.SDK_INT>=30) window.setDecorFitsSystemWindows(false)
        root=box().apply {
            setBackgroundColor(INK)
            setPadding(dp(16),dp(12),dp(16),0)
            setOnApplyWindowInsetsListener { v,i ->
                if(Build.VERSION.SDK_INT>=30) {
                    val p=i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
                    v.setPadding(dp(16)+p.left,dp(12)+p.top,dp(16)+p.right,p.bottom)
                }
                i
            }
        }
        setContentView(root)
        loadPreferences("")
        tab=state?.getInt("tab") ?: 0
        home=box()
        root.put(home,weight=1f,height=0)
        val head=box(true).apply { gravity=Gravity.CENTER_VERTICAL }
        head.put(qfxLogo(false).apply { setPadding(0,0,dp(12),0) },weight=1f,height=dp(52))
        head.put(chip("Account") { accounts() })
        head.put(chip("↻") { refresh() }.apply { textSize=23f;minWidth=dp(46);contentDescription="Refresh movies" },6)
        home.put(head)
        search=EditText(this).apply {
            hint="Search movies"
            setHintTextColor(GRAY)
            setTextColor(WHITE)
            background=bg(TILE)
            textSize=15f
            isSingleLine=true
            setPadding(dp(14),dp(11),dp(14),dp(11))
            setText(state?.getString("query").orEmpty())
        }
        home.put(search,9)
        tabs=box(true)
        home.put(tabs,10)
        info=text("",13,GRAY)
        home.put(info,10)
        grid=box()
        scroll=ScrollView(this).apply { addView(grid);isVerticalScrollBarEnabled=false }
        home.put(scroll,6,1f,0)
        search.addTextChangedListener(object:TextWatcher {
            override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun afterTextChanged(s:Editable?) { render() }
        })
        if(Build.VERSION.SDK_INT>=33) onBackInvokedDispatcher.registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
        refresh(state?.getString("film") ?: intent.getStringExtra("movie_id").orEmpty())
    }
    private fun accounts() {
        val options=box().apply {
            setPadding(dp(20),dp(20),dp(20),dp(14))
            background=bg(TILE)
        }
        val dialog=AlertDialog.Builder(this).setView(ScrollView(this).apply { addView(options) }).create()
        options.put(text("QFX account",22,WHITE,true))
        options.put(text("Not signed in",16,ORANGE,true),12)
        options.put(text("QFX sign-in is unavailable in this app. You can still browse shows and preview seats.",15,GRAY),8)
        options.put(text("Saved on this phone",14,WHITE,true),20)
        options.put(chip("View saved films",true) {
            dialog.dismiss()
            tab=2
            search.text.clear()
            render()
        },8)
        options.put(chip("Close") { dialog.dismiss() },8)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }
    @Deprecated("Platform activity callback")
    override fun onActivityResult(code:Int,result:Int,data:android.content.Intent?) {
        super.onActivityResult(code,result,data)
        if(code==52 && result==RESULT_OK && data!=null) {
            val id=data.getStringExtra("movie") ?: return
            if(data.getBooleanExtra("saved",false)) saved.add(id) else saved.remove(id)
            prefs.edit().putStringSet("saved",saved.toSet()).apply()
            val pos=scroll.scrollY
            render()
            scroll.post { scroll.scrollTo(0,pos) }
            if(data.getBooleanExtra("weekly",false)) now.find { it.key()==id }?.let { show(it) }
        }
    }
    private fun refresh(restore:String="") {
        if(busy) return
        busy=true
        failed=false
        synchronized(schedules) { schedules.clear() }
        render()
        val paths=listOf("now-showing-movies","coming-soon-movies?limit=1000&currentPage=1&rtk=true","cinemas")
        var remaining=paths.size
        paths.forEachIndexed { index,path ->
            network.execute {
                val result=runCatching { fetch(path) }.getOrNull()
                runOnUiThread {
                    if(isDestroyed || isFinishing) return@runOnUiThread
                    if(result==null) failed=true
                    else when(index) {
                        0 -> now=result.sortedBy { it.optInt("m_order",999) }
                        1 -> soon=result.sortedBy { it.s("mrrdr_release_date") }
                        2 -> venues=result.sortedBy { it.s("city_name")+it.s("cinema_name") }
                    }
                    remaining--
                    if(remaining==0) {
                        busy=false
                        if(venues.none { it.s("cinema_id")==venue }) venue=""
                        render()
                        (now+soon).find { it.key()==restore }?.let { if(intent.hasExtra("movie_id")) openMovie(it) else show(it) }
                    }
                }
            }
        }
    }
    private fun cinema()=venues.find { it.s("cinema_id")==venue }
    private fun render() {
        tabs.removeAllViews()
        listOf("Showing","Coming soon","Saved").forEachIndexed { i,t ->
            tabs.put(chip(t,tab==i) { tab=i;render() }.apply { textSize=13f;setPadding(0,0,0,0) },if(i==0)0 else 6,1f)
        }
        val q=search.text.toString().trim()
        val films=when(tab) {
            0 -> now
            1 -> soon
            else -> (now+soon).distinctBy { it.key() }.filter { it.key() in saved }
        }.filter { pieces(it.title(),it.lang(),it.s("genre_name"),it.s("cast_crew")).contains(q,true) }
        info.text=when {
            busy -> "Loading QFX listings…"
            failed -> "Some listings could not refresh. Tap ↻ to retry."
            else -> ""
        }
        info.visibility=if(busy || failed) View.VISIBLE else View.GONE
        grid.removeAllViews()
        scroll.scrollTo(0,0)
        if(films.isEmpty() && !busy) grid.put(text(if(tab==2 && saved.isEmpty()) "Open a film and tap Save to start a watchlist." else "No films found. Try a different filter or refresh.",16,GRAY),20)
        val cols=(resources.configuration.screenWidthDp/(165*resources.configuration.fontScale.coerceAtLeast(1f))).toInt().coerceIn(2,5)

        for(group in films.chunked(cols)) {
            val row=box(true)
            repeat(cols) { i ->
                val card=box()
                row.put(card,if(i==0)0 else 12,1f)
                val movie=group.getOrNull(i) ?: return@repeat
                val pic=object:FrameLayout(this@Launcher) {
                    override fun onMeasure(w:Int,h:Int) {
                        val desired=(MeasureSpec.getSize(w)*1.43f).toInt()
                        super.onMeasure(w,MeasureSpec.makeMeasureSpec(desired,MeasureSpec.EXACTLY))
                    }
                }
                pic.addView(poster(movie),-1,-1)
                val rating=movie.s("rating")
                if(rating.isNotBlank()) pic.addView(text(rating,12,WHITE,true).apply {
                    background=bg(0xdd101521.toInt(),8)
                    setPadding(dp(8),dp(4),dp(8),dp(4))
                },FrameLayout.LayoutParams(-2,-2,Gravity.TOP or Gravity.END).apply { setMargins(0,dp(8),dp(8),0) })
                card.put(pic)
                card.put(text(movie.title(),16,WHITE,true),7)
                card.put(text(pieces(movie.lang(),movie.s("mrrdr_runtime").takeIf { it.isNotEmpty() }?.plus(" min").orEmpty()),13,GRAY),3)
                card.isFocusable=true
                card.setOnClickListener { openMovie(movie) }
            }
            grid.put(row,10)
        }
        grid.setPadding(0,0,0,dp(22))
    }
    @Suppress("DEPRECATION")
    private fun openMovie(m:JSONObject) {
        week=0
        if(now.none { it.key()==m.key() }) { show(m);return }
        search.clearFocus()
        (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(search.windowToken,0)
        val locations=venues.filter { it.s("cinema_id") in m.s("cine_ids").split(",") }
        val chosen=cinema()?.takeIf { it in locations }
        val cities=locations.map { it.s("city_name") }.distinct().ifEmpty { venues.map { it.s("city_name") }.distinct() }
        val defaultCity=chosen?.s("city_name") ?: cities.firstOrNull { it=="Kathmandu" } ?: cities.firstOrNull() ?: "Kathmandu"
        val about=buildString {
            append(pieces(m.s("rating"),m.lang(),m.s("mrrdr_runtime").let { if(it.isBlank()) "" else "$it min" }))
            append("\n"+m.s("genre_name").replace(",",", "))
            append("\n"+pretty(m.s("mrrdr_release_date")))
            val plot=m.content().s("mc_plot")
            if(plot.isNotBlank()) append("\n\nPlot\n"+plot)
            for(role in m.rows("castCrewDetails")) {
                val names=role.rows("Crew").map { it.s("mcc_cast_name") }.filter { it.isNotBlank() }
                if(names.isNotEmpty()) append("\n\n"+role.s("crew_title")+"\n"+names.joinToString(", "))
            }
        }
        val data=android.content.Intent(this,Booking::class.java)
            .putExtra("movie",m.key()).putExtra("title",m.title())
            .putExtra("halls",locations.map { it.s("cinema_name") }.toTypedArray())
            .putExtra("towns",locations.map { it.s("city_name") }.toTypedArray())
            .putExtra("cities",cities.toTypedArray()).putExtra("city",defaultCity)
            .putExtra("cinema",chosen?.s("cinema_name").orEmpty())
            .putExtra("about",about).putExtra("saved",m.key() in saved)
            .putExtra("trailer",m.rows("trailer_array").firstOrNull()?.s("mt_link").orEmpty())
        startActivityForResult(data,52)
    }
    private fun show(m:JSONObject) {
        detail=m.key()
        request++
        search.clearFocus()
        (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(search.windowToken,0)
        home.visibility=View.GONE
        if(root.childCount>1) root.removeViewAt(1)
        val page=box()
        root.put(page,weight=1f,height=0)
        val header=box(true)
        header.put(chip("‹  Films") { back() })
        header.put(View(this),weight=1f,height=1)
        val save=chip(if(detail in saved) "Saved ✓" else "Save",detail in saved) {}
        save.setOnClickListener {
            if(!saved.add(detail)) saved.remove(detail)
            prefs.edit().putStringSet("saved",saved.toSet()).apply()
            save.text=if(detail in saved) "Saved ✓" else "Save"
            save.background=bg(if(detail in saved) ORANGE else TILE)
            save.setTextColor(if(detail in saved) INK else WHITE)
        }
        header.put(save)
        page.put(header)
        val body=box()
        body.setPadding(0,0,0,dp(30))
        page.put(ScrollView(this).apply { addView(body) },12,1f,0)
        val hero=box(true)
        val posterWidth=(resources.configuration.screenWidthDp/3).coerceIn(80,122)
        hero.addView(poster(m),dp(posterWidth),dp((posterWidth*1.43).toInt()))
        val summary=box()
        summary.put(text(m.title(),21,WHITE,true))
        summary.put(text(pieces(m.s("rating"),m.lang(),m.s("mrrdr_runtime").let { if(it.isBlank()) "" else "$it min" }),14,ORANGE,true),7)
        summary.put(text(m.s("genre_name").replace(",",", "),14,GRAY),6)
        summary.put(text(pretty(m.s("mrrdr_release_date")),14,GRAY),6)
        hero.put(summary,14,1f)
        body.put(hero)
        if(now.any { it.key()==detail }) {
            body.put(text("Weekly schedule",20,WHITE,true),20)
            val locations=venues.filter { it.s("cinema_id") in m.s("cine_ids").split(",") }
            val current=cinema()?.takeIf { it in locations } ?: locations.minByOrNull { it.optInt("cinema_id",Int.MAX_VALUE) }
            val schedule=box()
            body.put(schedule,10)
            if(current!=null) schedule(m,current,schedule)
            else schedule.put(text("No cinema schedule available.",14,GRAY))
        }
        val more=box().apply { visibility=View.GONE }
        val toggle=chip("About this movie  ▾") {}
        toggle.setOnClickListener {
            more.visibility=if(more.visibility==View.GONE) View.VISIBLE else View.GONE
            toggle.text=if(more.visibility==View.VISIBLE) "About this movie  ▴" else "About this movie  ▾"
        }
        body.put(toggle,16)
        body.put(more)
        val plot=m.content().s("mc_plot")
        if(plot.isNotBlank()) more.put(text(plot,16).apply { setLineSpacing(0f,1.14f) },16)
        val format=m.s("format_name")
        if(format.isNotBlank()) more.put(text("Formats  ·  "+format.replace(",",", "),14,GRAY),16)
        for(role in m.rows("castCrewDetails")) {
            val names=role.rows("Crew").map { it.s("mcc_cast_name") }.filter { it.isNotEmpty() }
            if(names.isNotEmpty()) {
                more.put(text(role.s("crew_title"),16,WHITE,true),16)
                more.put(text(names.joinToString(", "),15,GRAY),4)
            }
        }
        val trailer=m.rows("trailer_array").firstOrNull()?.s("mt_link").orEmpty()
        if(trailer.startsWith("https://www.youtube.com/watch?") || trailer.startsWith("https://youtu.be/")) {
            more.put(chip("Play trailer in YouTube") {
                try {
                    startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(trailer))
                        .setPackage("com.google.android.youtube"))
                } catch(_:android.content.ActivityNotFoundException) {
                    Toast.makeText(this,"YouTube app unavailable",Toast.LENGTH_SHORT).show()
                }
            },18)
        }
    }
    private fun schedule(movie:JSONObject,c:JSONObject,area:LinearLayout) {
        val id=++request
        area.removeAllViews()
        val choices=venues.filter { it.s("cinema_id") in movie.s("cine_ids").split(",") }
        area.put(chip(pieces(c.s("cinema_name"),c.s("city_name"))+"  ▾") {
            AlertDialog.Builder(this).setTitle("Playing at").setItems(choices.map {
                pieces(it.s("city_name"),it.s("cinema_name"))
            }.toTypedArray()) { _,i -> schedule(movie,choices[i],area) }.show()
        })
        area.put(text(c.s("cinema_address"),13,GRAY),5)
        val options=box(true)
        listOf("This week","Next week").forEachIndexed { i,t ->
            options.put(chip(t,week==i) { week=i;schedule(movie,c,area) },if(i==0)0 else 8,1f)
        }
        area.put(options,12)
        val header=text("Checking QFX…",14,GRAY)
        area.put(header,10)
        val path="available-movie-shows/?start_date="+date(week*7)+"&cinema_id="+c.s("cinema_id")+"&city_id="+c.s("city_id")
        network.execute {
            val cached=synchronized(schedules) { schedules[path] }
            var denied=false
            val results=if(cached!=null && SystemClock.elapsedRealtime()-cached.first<120000) cached.second
                else runCatching { fetch(path) }.onFailure { denied=it is ScheduleUnavailable }.getOrNull()?.also {
                    synchronized(schedules) { schedules[path]=SystemClock.elapsedRealtime() to it }
                }
            val times=results?.find { it.key()==movie.key() }?.let { slots(it) }.orEmpty()
            runOnUiThread {
                if(id!=request || isDestroyed || isFinishing) return@runOnUiThread
                header.text=when {
                    denied -> "QFX restricted this schedule. Try another cinema or week."
                    results==null -> "Couldn’t load showtimes. Tap the week to retry."
                    times.isEmpty() -> "No sessions listed here this week."
                    else -> "Nepal time  ·  24-hour clock"
                }
                for((day,list) in times.groupBy { it.substringBefore("|") }) {
                    area.put(text(pretty(day),15,ORANGE,true),14)
                    for(slot in list) area.put(text(slot.substringAfter("|"),15,WHITE,true).apply {
                        background=bg(TILE)
                        setPadding(dp(12),dp(10),dp(12),dp(10))
                    },5)
                }
            }
        }
    }
    private fun back() {
        if(detail.isEmpty()) { finish();return }
        request++
        detail=""
        root.removeViewAt(1)
        home.visibility=View.VISIBLE
        val pos=scroll.scrollY
        render()
        scroll.post { scroll.scrollTo(0,pos) }
    }
    @Deprecated("Android 12 and older")
    override fun onBackPressed()=back()
    override fun onSaveInstanceState(out:Bundle) {
        out.putString("film",detail)
        out.putInt("tab",tab)
        out.putString("query",search.text.toString())
        super.onSaveInstanceState(out)
    }
    override fun onDestroy() {
        network.shutdownNow()
        images.shutdownNow()
        super.onDestroy()
    }
}
