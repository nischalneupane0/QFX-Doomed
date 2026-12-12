package local.cinema.lite

import android.app.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.webkit.*
import android.widget.*
import org.json.*
import java.util.Locale

private const val AMBER=0xffffad54.toInt()
private const val TILE=0xff1c2230.toInt()
private const val MUTED=0xffb3bccf.toInt()
private const val INK=0xff0e1119.toInt()
private val labels=listOf("Available","Reserved","Sold","Selected","Blocked","Unknown")
private val palette=listOf(0xff76d8c4.toInt(),0xffa69bea.toInt(),0xffeb7884.toInt(),AMBER,0xff6e798e.toInt(),0xff969fb1.toInt())
private fun JSONObject.items(k:String):List<JSONObject> {
    val a=optJSONArray(k) ?: return emptyList()
    return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
}

// Read the public page's displayed labels, geometry and seat legend only.
// No cookies, request headers, login forms or private application state are read.
private const val READ="""(()=>{
const all=(q,e=document)=>Array.from(e.querySelectorAll(q)),txt=e=>(e?.innerText||'').trim();
const a=all('button.tile'), dates=all('article.booking_date_n_day'),filters=all('.booking_languages');
const choice=(e,i)=>({label:txt(e),i,active:e.classList.contains('active')});
const times=all('.show-btn .show-time-flow');
const groups=all('.booking_shows_wrapper').map(g=>({
 title:txt(g).split('\n').slice(0,2).join(' '),
 times:all('.show-btn .show-time-flow',g).map(t=>({label:txt(t),i:times.indexOf(t),format:txt(t.parentElement.querySelector('button'))}))
})).filter(g=>g.times.length);
const legend=['Available','Reserved','Sold Out','Pick Seats','Unavailable'].map(l=>{
 const x=all('article p').find(p=>txt(p)===l && p.querySelector('img'));
 return x?.querySelector('img')?.src;
});
// Preserve a common coordinate space across all price bands, including
// empty cells, fractional gaps and shorter rows aligned to one side.
const tables=all('table.seat_plan_type').filter(t=>t.getBoundingClientRect().width>0);
const bounds=tables.map(t=>t.getBoundingClientRect());
const left=Math.min(...bounds.map(b=>b.left)),top=Math.min(...bounds.map(b=>b.top));
const rect=e=>{
 const r=e.getBoundingClientRect();
 return [r.left-left,r.top-top,r.width,r.height];
};
const sections=tables.map(tab=>{
 const rows=[];
 for(const label of all('.seat_cell > span',tab)){
   const row=label.closest('tr');
   if(!txt(label)||!row||label.closest('table.seat_plan_type')!==tab)continue;
   const chairs=[];
   for(const img of all('.seat_cell img',row)){
     const pos=rect(img);
     if(pos[2]<=0||pos[3]<=0)continue;
     const code=legend.indexOf(img.src);
     const cell=img.closest('td');
     chairs.push({pos,hit:rect(cell||img),column:cell?cell.cellIndex:chairs.length,status:code<0?5:code});
   }
   rows.push({name:txt(label),pos:rect(label),chairs});
 }
 const heading=all('tr',tab).find(r=>!r.querySelector('.seat_cell') && txt(r).includes('NPR'));
 return {name:txt(tab).split('\n').find(t=>t.includes('NPR'))||txt(tab).split('\n')[0],
         pos:rect(tab),heading:heading?rect(heading):null,rows};
}).filter(s=>s.rows.length);
return {place:txt(document.querySelector('.cinema_name_text')),cities:a.map(choice),dates:dates.map(choice),cinemas:filters[0]?all('article',filters[0]).map(choice):[],
 languages:filters[1]?all('article',filters[1]).map(choice):[],groups,sections,
 notice:document.body.innerText.split('\n').filter(t=>t.startsWith('Tickets are required')||t.includes('फिटभन्दा')||t.includes('फिट भन्दा')||t.includes('फीट')||t.includes('फिट')||t.includes('टिकट दर')).slice(0,2).join('\n'),
 stamp:document.body.innerText.split('2. Pick Seats')[0].trim().split('\n').filter(t=>t.trim()).slice(-2).join(' · ')};
})()"""

class Booking:Activity() {
    private lateinit var reader:WebView
    private lateinit var body:LinearLayout
    private lateinit var scroll:ScrollView
    private var seq=0
    private val movie by lazy { intent.getStringExtra("movie").orEmpty().toInt() }
    private val titleText by lazy { intent.getStringExtra("title").orEmpty() }
    private val url by lazy { "https://www.qfxcinemas.com/now-showing-booking/$movie/1/" }
    private var city=""
    private var saved=false
    private fun result(weekly:Boolean=false) {
        setResult(RESULT_OK,android.content.Intent().putExtra("movie",movie.toString())
            .putExtra("saved",saved).putExtra("weekly",weekly))
    }
    private fun movieHeader() {
        body.add(section(titleText),8)
        val row=box(true)
        row.add(button("About this movie  ›") { about() },w=1f)
        val save=button(if(saved) "Saved ✓" else "Save",saved){}
        save.setOnClickListener {
            saved=!saved
            intent.putExtra("saved",saved)
            result()
            save.text=if(saved) "Saved ✓" else "Save"
            save.background=surface(if(saved) AMBER else TILE)
            save.setTextColor(if(saved) INK else Color.WHITE)
        }
        row.add(save,8,w=0.48f)
        body.add(row,8)
    }
    private fun about() {
        val content=box().apply { setPadding(dp(20),dp(16),dp(20),dp(12));background=surface(INK) }
        val dialog=AlertDialog.Builder(this).setView(ScrollView(this).apply { addView(content) }).create()
        content.add(section(titleText))
        content.add(info(intent.getStringExtra("about").orEmpty()).apply { textSize=16f },12)
        val trailer=intent.getStringExtra("trailer").orEmpty()
        if(trailer.startsWith("https://www.youtube.com/watch?") || trailer.startsWith("https://youtu.be/")) {
            content.add(button("Watch trailer in YouTube") {
                try { startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(trailer))
                    .setPackage("com.google.android.youtube")) }
                catch(_:android.content.ActivityNotFoundException) { Toast.makeText(this,"YouTube app unavailable",Toast.LENGTH_SHORT).show() }
            },16)
        }
        content.add(button("Done",true) { dialog.dismiss() },12)
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
    }
    private var preferred=""
    private val compact get()=resources.configuration.run { screenWidthDp/fontScale<355 }
    private fun showOptions(title:String,names:List<String>,current:Int,select:(Int)->Unit) {
        if(names.isEmpty()) return
        val layout=box().apply { background=surface(INK);setPadding(dp(18),dp(16),dp(18),dp(12)) }
        val popup=Dialog(this)
        popup.requestWindowFeature(Window.FEATURE_NO_TITLE)
        layout.add(label(title,21))
        val list=box()
        val track=ScrollView(this).apply { addView(list) }
        layout.add(track,10,1f,0)
        names.forEachIndexed { i,name ->
            val active=i==current
            val choice=button(if(active) "✓  $name" else name,active) {
                popup.dismiss()
                if(!active) select(i)
            }.apply {
                gravity=Gravity.START or Gravity.CENTER_VERTICAL
                setPadding(dp(16),dp(10),dp(16),dp(10))
                minHeight=dp(48)
                isSelected=active
            }
            list.add(choice,6)
            if(active) track.post { track.scrollTo(0,(choice.top-track.height/3).coerceAtLeast(0)) }
        }
        layout.add(button("Cancel"){popup.dismiss()},12)
        popup.setContentView(layout)
        popup.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        popup.show()
        val maxHeight=(resources.configuration.screenHeightDp*0.78f).toInt()
        val desired=(136+names.size*56)*resources.configuration.fontScale.coerceAtLeast(1f)
        popup.window?.setLayout(dp((resources.configuration.screenWidthDp-32).coerceAtMost(460)),dp(desired.toInt().coerceAtMost(maxHeight)))
    }



    private var seats=false
    private var hall=""
    private val picks=mutableSetOf<String>()

    private fun dp(v:Int)=(resources.displayMetrics.density*v).toInt()
    private fun box(horizontal:Boolean=false)=LinearLayout(this).apply { orientation=if(horizontal) 0 else 1 }
    private fun LinearLayout.add(v:View,gap:Int=0,w:Float=0f,h:Int=-2) {
        val row=orientation==0
        addView(v,LinearLayout.LayoutParams(if(!row)-1 else if(w>0)0 else -2,h,w).apply {
            if(row) leftMargin=dp(gap) else topMargin=dp(gap)
        })
    }
    private fun label(s:String,size:Int=14,color:Int=Color.WHITE)=TextView(this).apply {
        text=s; textSize=size.toFloat();setTextColor(color);typeface=Typeface.DEFAULT_BOLD
    }
    private fun surface(color:Int,r:Int=14)=GradientDrawable().apply {
        setColor(color);cornerRadius=dp(r).toFloat()
    }
    private fun button(s:String,active:Boolean=false,action:()->Unit)=label(s,14,if(active) INK else Color.WHITE).apply {
        gravity=Gravity.CENTER;minHeight=dp(46);setPadding(dp(8),dp(6),dp(8),dp(6))
        background=surface(if(active) AMBER else TILE)
        isFocusable=true;setOnClickListener { action() }
    }
    private fun section(s:String)=label(s,25).apply { setPadding(0,dp(6),0,dp(4)) }
    private fun panel()=box().apply { body.add(this,10) }
    private fun info(s:String)=label(s,13,MUTED).apply { typeface=Typeface.DEFAULT;setLineSpacing(0f,1.15f) }
    private fun legend():View {
        val group=box(true)
        for(i in 0..4) {
            val col=box()
            col.add(Chair(i),h=dp(30))
            col.add(label(labels[i],12,MUTED).apply { gravity=Gravity.CENTER })
            if(compact) group.addView(col,dp((78*resources.configuration.fontScale).toInt()),-2)
            else group.add(col,0,1f)
        }
        return if(compact) HorizontalScrollView(this).apply { addView(group) } else group
    }
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        saved=state?.getBoolean("saved") ?: intent.getBooleanExtra("saved",false)
        result()
        city=intent.getStringExtra("city") ?: "Kathmandu"
        preferred=intent.getStringExtra("cinema").orEmpty()
        val frame=FrameLayout(this)
        val page=box().apply { setBackgroundColor(INK);isClickable=true;fitsSystemWindows=true }
        val head=box(true).apply { gravity=Gravity.CENTER_VERTICAL;setPadding(dp(16),dp(10),dp(16),dp(6)) }
        head.add(button("‹  Films"){finish()})
        if(compact) head.add(View(this),w=1f,h=1)
        else head.add(qfxLogo(true),6,1f,dp(42))
        head.add(button(city+" ▾"){ cities() },4)
        page.add(head)
        status=label("",13,AMBER).apply {
            gravity=Gravity.CENTER
            visibility=View.GONE
            setPadding(dp(12),dp(5),dp(12),dp(5))
        }
        page.add(status)
        progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply { isIndeterminate=true }
        page.add(progress,h=dp(3))
        body=box().apply { setPadding(dp(16),0,dp(16),dp(28)) }
        scroll=ScrollView(this).apply { addView(body) }
        page.add(scroll,0,1f,0)
        frame.addView(page,-1,-1)
        setContentView(frame)
        if(Build.VERSION.SDK_INT>=33) onBackInvokedDispatcher.registerOnBackInvokedCallback(0){ back() }
        // Give the native screen its first frame before starting the web engine.
        selecting=true
        val snapshot=recent()
        if(snapshot!=null) {
            lastListing=snapshot
            listing(snapshot)
            busy("Checking recent showtimes…")
        } else {
            movieHeader()
            busy("Finding showtimes in $city…")
            val halls=intent.getStringArrayExtra("halls").orEmpty()
            val towns=intent.getStringArrayExtra("towns").orEmpty()
            val local=halls.filterIndexed { i,_ -> towns.getOrNull(i)==city }
            if(local.isNotEmpty()) {
                val venues=panel()
                venues.add(label("Cinemas",16))
                venues.add(info(local.joinToString("  ·  ")),10)
            }
        }
        page.postOnAnimation { page.post {
            if(!isFinishing && !isDestroyed) openReader(frame)
        } }
    }
    private lateinit var status:TextView
    private lateinit var progress:ProgressBar
    private var loadingMap=false
    private var snapshotKey=""
    private val listKey get()="movie-$movie-$city-$preferred"
    private var activeCacheKey=""
    private fun busy(message:String="") {
        status.text=message
        status.visibility=if(message.isEmpty()) View.GONE else View.VISIBLE
        progress.visibility=if(message.isEmpty()) View.INVISIBLE else View.VISIBLE
    }
    private fun recent():JSONObject? {
        activeCacheKey=listKey
        val savedTime=listingPrefs.getLong(activeCacheKey+"-at",0)
        if(System.currentTimeMillis()-savedTime !in 0L..120000L) return null
        return runCatching { JSONObject(listingPrefs.getString(activeCacheKey,null)!!) }.getOrNull()
    }
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private fun openReader(frame:FrameLayout) {
        if(Build.VERSION.SDK_INT>=28 && !isolated) {
            WebView.setDataDirectorySuffix("public_listings")
            isolated=true
        }
        reader=WebView(this).apply {
            importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            isFocusable=false
            settings.apply {
                // Only text and image URLs are used by the native listing reader.
                loadsImagesAutomatically=false
                javaScriptEnabled=true
                domStorageEnabled=true
                allowFileAccess=false
                allowContentAccess=false
                mediaPlaybackRequiresUserGesture=true
                mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }
            webViewClient=object:WebViewClient() {
                override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest):Boolean =
                    r.isForMainFrame && (r.url.host!="www.qfxcinemas.com" || r.url.scheme!="https")
            }
        }
        frame.addView(reader,0,FrameLayout.LayoutParams(-1,-1))
        start(keepChoice=true)
    }
    private fun cities() {
        val names=intent.getStringArrayExtra("cities")?.toList().orEmpty().ifEmpty { listOf(city) }
        showOptions("City",names,names.indexOf(city)) { i->
            intent.putExtra("city",names[i]).putExtra("cinema","")
            recreate()
        }
    }
    private val listingPrefs by lazy { getSharedPreferences("listingCity",MODE_PRIVATE) }
    private var selecting=false
    private var pendingChoice:(()->Unit)?=null
    private var checkedCity=false
    private var lastListing:JSONObject?=null
    private var listingAt=0L
    private var previousY=0
    private fun start(keepChoice:Boolean=false) {
        seats=false
        checkedCity=false
        if(!keepChoice) pendingChoice=null
        picks.clear()
        loadingMap=false
        if(listingPrefs.getString("city",null)==city) {
            reader.loadUrl(url)
            waitFor("list")
        } else setupCity()
    }
    private fun setupCity() {
        if(checkedCity) { failed();return }
        checkedCity=true
        listingPrefs.edit().remove("city").apply()
        reader.loadUrl("https://www.qfxcinemas.com/")
        waitFor("city")
    }
    private fun restoreShows() {
        val d=lastListing
        if(d==null || SystemClock.elapsedRealtime()-listingAt>90000L) {
            if(d!=null) listing(d)
            start()
            return
        }
        val token=++seq
        loadingMap=false
        busy()
        selecting=true
        pendingChoice=null
        picks.clear()
        listing(d)
        scroll.post { if(token==seq) scroll.scrollTo(0,previousY) }
        // Reopen the site's existing time picker. No previous seat state is reused.
        reader.evaluateJavascript("""(()=>{
            const header=document.querySelectorAll('.booking_accordion .card-header')[1];
            if(!header)return false;
            header.click();return true;
        })()""") {
            if(token==seq && !isDestroyed) {
                if(it=="true") waitFor("return") else start(keepChoice=true)
            }
        }
    }
    private fun waitFor(mode:String,kind:String="",expected:String="") {
        val token=++seq
        val begin=SystemClock.elapsedRealtime()
        val returning=mode=="return"
        selecting=true
        loadingMap=mode=="map"
        if(!returning) {
            busy(when {
                loadingMap -> "Checking seat availability…"
                mode=="filter" -> "Updating showtimes…"
                lastListing!=null -> "Checking recent showtimes…"
                else -> "Finding showtimes in $city…"
            })
            if(loadingMap) {
                val cached=charts[snapshotKey]
                if(cached!=null && SystemClock.elapsedRealtime()-cached.first in 0L..90000L) {
                    drawChart(cached.second,true)
                }
            }
        }
        // A hung renderer may never call the JavaScript completion handler.
        reader.postDelayed({
            if(token==seq && selecting && !isDestroyed && !isFinishing) {
                if(returning) start(keepChoice=true) else failed()
            }
        },if(returning) 2200L else 10500L)
        val probe=when(mode) {
            "city" -> """(()=>({place:document.querySelector('.cinema_name_text')?.textContent.trim(),
                tiles:Array.from(document.querySelectorAll('button.tile'),e=>e.textContent.trim())}))()"""
            "map" -> """(()=>{const t=document.querySelector('table.seat_plan_type .seat_cell img');
                return !!(t && t.src && document.querySelector('.seat_plan_type .seat_cell span') &&
                    Array.from(document.querySelectorAll('article p')).some(e=>e.textContent.trim()==='Available'));})()"""
            else -> """(()=>{
                if(!location.pathname.startsWith('/now-showing-booking/$movie/')) return false;
                if(document.querySelector('button.tile')) return 'city';
                if(!document.querySelector('.show-time-flow') && document.querySelector('.booking_languages article')
                    && !document.querySelector('table.seat_plan_type')) return 'empty';
                return !!(document.querySelector('.show-time-flow') && document.querySelector('.booking_languages article')
                    && !document.querySelector('table.seat_plan_type'));
            })()"""
        }
        var picked=false
        var menuOpened=false
        var emptySince=0L
        var stable:String?=null
        fun valid()=token==seq && !isFinishing && !isDestroyed
        fun poll() {
            if(!valid()) return
            val elapsed=SystemClock.elapsedRealtime()-begin
            if(returning && elapsed>1800) { start(keepChoice=true);return }
            if(elapsed>10000) { failed();return }
            fun again() {
                val pause=when {elapsed<1500 -> 55L;elapsed<5000 -> 125L;else -> 300L}
                reader.postDelayed({poll()},pause)
            }
            reader.evaluateJavascript(probe) probeDone@{ raw ->
                if(!valid()) return@probeDone
                if(mode=="city") {
                    val state=runCatching { JSONObject(raw) }.getOrNull()
                    val tiles=state?.optJSONArray("tiles")
                    val place=state?.optString("place").orEmpty()
                    val index=(0 until (tiles?.length() ?: 0)).firstOrNull { tiles?.optString(it).equals(city,true) }
                    when {
                        place.equals(city,true) && index==null -> {
                            listingPrefs.edit().putString("city",city).apply()
                            reader.loadUrl(url)
                            waitFor("list")
                            return@probeDone
                        }
                        index!=null && !picked -> {
                            picked=true
                            reader.evaluateJavascript("document.querySelectorAll('button.tile')[$index]?.click()",null)
                        }
                        index==null && !menuOpened && !picked && place.isNotBlank() && elapsed>350 -> {
                            menuOpened=true
                            reader.evaluateJavascript("document.querySelector('.cinema_name_text')?.click()",null)
                        }
                    }
                    again()
                    return@probeDone
                }
                if(raw=="\"city\"") { setupCity();return@probeDone }
                val empty=raw=="\"empty\""
                if(empty && emptySince==0L) emptySince=elapsed
                if(!empty) emptySince=0L
                if(raw!="true" && !(empty && elapsed-emptySince>=1500L)) { again();return@probeDone }
                reader.evaluateJavascript(READ) readDone@{ result ->
                    if(!valid()) return@readDone
                    val d=runCatching { JSONObject(result) }.getOrNull()
                    if(d==null) { again();return@readDone }
                    if(mode=="map") {
                        val sections=d.items("sections")
                        if(sections.isEmpty() || sections.any { it.items("rows").isEmpty() }) {
                            again();return@readDone
                        }
                        selecting=false
                        loadingMap=false
                        pendingChoice=null
                        busy()
                        if(snapshotKey.isNotBlank()) {
                            if(charts.size>=6) charts.remove(charts.keys.first())
                            charts[snapshotKey]=SystemClock.elapsedRealtime() to d
                        }
                        map(d)
                        return@readDone
                    }
                    if((!empty && d.items("groups").isEmpty()) || (!empty && expected.isNotEmpty() &&
                        d.items(kind).none { it.optBoolean("active") && it.optString("label")==expected })) {
                        again();return@readDone
                    }
                    // Let the new date, hall and showtimes settle together.
                    if(!returning && stable!=result) {stable=result;again();return@readDone}
                    val match=d.items("cinemas").find { it.optString("label")==preferred && preferred.isNotBlank() }
                    preferred=""
                    selecting=false
                    busy()
                    if(match!=null && !match.optBoolean("active")) { choose("cinemas",match);return@readDone }
                    if(mode=="list" && empty) {
                        listingPrefs.edit().remove(activeCacheKey).remove(activeCacheKey+"-at").apply()
                    } else if(mode=="list") {
                        listingPrefs.edit().putLong(activeCacheKey+"-at",System.currentTimeMillis())
                            .putString(activeCacheKey,d.toString()).apply()
                    }
                    val unchanged=lastListing!=null && (returning || mode=="list") && body.findViewWithTag<View>("times")!=null &&
                        listOf("dates","cinemas","languages","groups").all {
                            lastListing?.optJSONArray(it)?.toString()==d.optJSONArray(it)?.toString()
                        }
                    if(!unchanged) {
                        listing(d)
                        if(returning) scroll.post { if(valid()) scroll.scrollTo(0,previousY) }
                    }
                    lastListing=d
                    listingAt=SystemClock.elapsedRealtime()
                    val queued=pendingChoice
                    pendingChoice=null
                    if(unchanged) queued?.invoke()
                    else if(queued!=null) Toast.makeText(this,"Showtimes changed. Choose again.",Toast.LENGTH_SHORT).show()
                }
            }
        }
        reader.post { poll() }
    }
    private fun failed() {
        seq++
        busy()
        val wasMap=loadingMap
        loadingMap=false
        seats=false
        pendingChoice=null
        selecting=false
        body.removeAllViews()
        movieHeader()
        val p=panel()
        p.add(label(if(wasMap) "Seat availability could not be confirmed." else "Showtimes are taking longer than expected."))
        if(wasMap && lastListing!=null) p.add(button("Back to showtimes") { restoreShows() },12)
        p.add(button("Reload showtimes",true){start()},14)
        p.add(button("Weekly schedule"){ result(true);finish() },8)
    }
    private fun choose(kind:String,item:JSONObject) {
        if(selecting) {
            if(seats || loadingMap || lastListing==null) return
            pendingChoice={ choose(kind,item) }
            busy("Checking QFX before opening "+item.optString("label").replace('\n',' ')+"…")
            return
        }
        selecting=true
        val token=++seq
        if(kind=="time") {
            previousY=scroll.scrollY
            hall=item.optString("venue",hall)
            val day=lastListing?.items("dates")?.find { it.optBoolean("active") }?.optString("label")
            snapshotKey=if(day.isNullOrBlank()) "" else listOf(movie,city,hall,day,item.optString("label"),item.optString("format"),item.optInt("i")).joinToString("|")
        }
        val selector=when(kind) {
            "dates" -> "document.querySelectorAll('article.booking_date_n_day')"
            "cinemas" -> "document.querySelectorAll('.booking_languages')[0]?.querySelectorAll('article')"
            "languages" -> "document.querySelectorAll('.booking_languages')[1]?.querySelectorAll('article')"
            else -> "document.querySelectorAll('.show-btn .show-time-flow')"
        }
        val i=item.getInt("i")
        val name=JSONObject.quote(item.getString("label"))
        reader.evaluateJavascript("(()=>{const el=$selector?.[$i];if(!el||el.innerText.trim()!==$name)return false;el.click();return true})()") {
            if(token!=seq || isDestroyed) return@evaluateJavascript
            if(it!="true") failed()
            else if(kind=="time") waitFor("map")
            else waitFor("filter",kind,item.getString("label"))
        }
    }
    private fun listing(d:JSONObject) {
        seats=false
        body.removeAllViews()
        movieHeader()
        val p=panel()
        val dates=d.items("dates")
        if(dates.isNotEmpty()) {
            val strip=box(true)
            val track=HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled=false;addView(strip) }
            dates.forEachIndexed { i,opt ->
                val date=opt.getString("label").lines().filter { it.isNotBlank() }.joinToString(" ")
                val active=opt.optBoolean("active")
                val b=button(date,active) { if(!active) choose("dates",opt) }.apply { minWidth=dp(92) }
                strip.add(b,if(i==0)0 else 8)
                if(active) track.post { track.scrollTo((b.left-dp(20)).coerceAtLeast(0),0) }
            }
            p.add(label("Date",15),8)
            p.add(track,8)
        }
        val filters=box(!compact)
        fun filter(kind:String,title:String,weight:Float) {
            val options=d.items(kind)
            if(options.isEmpty()) return
            val active=options.indexOfFirst { it.optBoolean("active") }
            val current=options.getOrNull(active)?.optString("label") ?: "All"
            val col=box()
            col.add(label(title,15))
            col.add(button("$current  ▾") {
                showOptions(title,options.map { it.getString("label") },active) { i ->
                    choose(kind,options[i])
                }
            },8)
            filters.add(col,if(filters.childCount==0)0 else 10,if(compact)0f else weight)
        }
        filter("cinemas","Cinema",1.4f)
        filter("languages","Language",1f)
        p.add(filters,16)
        p.add(label("Showtimes",19).apply { tag="times" },22)
        if(d.items("groups").isEmpty()) {
            p.add(info("No times listed for this selection. Try a different date or cinema."),8)
            p.add(button("Check again") { waitFor("filter") },10)
        }
        for(g in d.items("groups")) {
            val title=g.getString("title")
            p.add(label(title,12,AMBER),12)
            val columns=if(compact) 2 else 3
            for(group in g.items("times").chunked(columns)) {
                val row=box(true)
                repeat(columns) { i ->
                    val t=group.getOrNull(i)
                    val col=box()
                    if(t!=null) {
                        col.background=surface(TILE)
                        col.setPadding(dp(4),dp(12),dp(4),dp(12))
                        col.add(label(t.getString("label"),15,AMBER).apply { gravity=Gravity.CENTER })
                        col.add(info(t.optString("format")).apply { gravity=Gravity.CENTER;textSize=12f },4)
                        col.isFocusable=true
                        col.setOnClickListener { choose("time",JSONObject(t.toString()).put("venue",title)) }
                    }
                    row.add(col,if(i==0)0 else 8,1f)
                }
                p.add(row,10)
            }
        }
        if(d.optString("notice").isNotBlank()) {
            p.add(info(d.getString("notice")).apply {
                background=surface(TILE);setPadding(dp(14),dp(12),dp(14),dp(12))
            },20)
        }
        scroll.scrollTo(0,0)
    }
    private inner class Chair(var code:Int,private val iconSize:Float=dp(22).toFloat()):View(this@Booking) {
        private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply {style=Paint.Style.STROKE;strokeWidth=1.8f}
        override fun onDraw(canvas:Canvas) {
            if(code !in palette.indices) return
            canvas.save()
            canvas.translate(width/2f,height/2f)
            val scale=iconSize/24f
            canvas.scale(scale,scale)
            pen.color=palette[code]
            pen.style=Paint.Style.FILL
            pen.alpha=if(code==0 || code==3) 255 else 195
            canvas.drawRoundRect(-8f,-10f,8f,4f,4f,4f,pen)
            canvas.drawRoundRect(-11f,-2f,11f,9f,3f,3f,pen)
            pen.color=INK
            pen.strokeWidth=1.5f
            canvas.drawLine(-8f,4f,8f,4f,pen)
            if(code==3) {
                canvas.drawLine(-4f,-3f,-1f,0f,pen)
                canvas.drawLine(-1f,0f,4f,-6f,pen)
            } else if(code==2) {
                canvas.drawLine(-3f,-6f,3f,0f,pen)
                canvas.drawLine(3f,-6f,-3f,0f,pen)
            }
            canvas.restore()
        }
    }
    private fun map(d:JSONObject) { drawChart(d,false) }
    private fun drawChart(d:JSONObject,preview:Boolean) {
        seats=true
        body.removeAllViews()
        val p=panel()
        val details=box().apply { background=surface(TILE);setPadding(dp(14),dp(10),dp(14),dp(10)) }
        details.add(label(titleText,18))
        details.add(label(hall,13,AMBER),4)
        details.add(info(d.optString("stamp").trim()),3)
        p.add(details)
        val parts=d.items("sections")
        if(parts.size==1) p.add(label(parts.first().optString("name"),15,AMBER).apply {gravity=Gravity.CENTER},12)
        val summary=info(if(preview) "Seating plan only · Checking availability" else "Preview only · No seats held").apply { gravity=Gravity.CENTER }
        p.add(summary,5)
        if(!preview) p.add(legend(),6)
        val chart=FrameLayout(this)
        val controls=box(true).apply { gravity=Gravity.CENTER_VERTICAL }
        lateinit var zoom:SeatZoom
        val minus=button("−"){zoom.scaleBy(0.8f)}.apply { textSize=21f;contentDescription="Zoom out" }
        val plus=button("+"){zoom.scaleBy(1.25f)}.apply { textSize=21f;contentDescription="Zoom in" }
        val level=label("100%",14,AMBER).apply { gravity=Gravity.CENTER }
        controls.add(minus,w=1f)
        controls.add(level,4,1.3f)
        controls.add(plus,4,1f)
        controls.add(button("Fit"){zoom.reset()}.apply { contentDescription="Fit all seats" },10,1.4f)
        p.add(controls,10)
        p.add(label("SCREEN",11,MUTED).apply {gravity=Gravity.CENTER;letterSpacing=0.2f},10)
        p.add(object:View(this){
            override fun onDraw(canvas:Canvas) {
                val pen=Paint(Paint.ANTI_ALIAS_FLAG)
                val w=width.toFloat()
                val h=height.toFloat()
                pen.shader=LinearGradient(0f,0f,0f,h,AMBER,INK,Shader.TileMode.CLAMP)
                canvas.drawPath(Path().apply {
                    moveTo(w*.08f,h);quadTo(w*.5f,h*.48f,w*.92f,h)
                    lineTo(w*.89f,h*.52f);quadTo(w*.5f,-h*.38f,w*.11f,h*.52f);close()
                },pen)
            }
        },2,h=dp(16))

        // Use one uniform scale. Never redistribute empty space between seats.
        val density=resources.displayMetrics.density
        fun JSONArray.n(i:Int)=optDouble(i,0.0).toFloat()
        fun JSONArray.cx()=n(0)+n(2)/2f
        fun JSONArray.cy()=n(1)+n(3)/2f
        val bounds=parts.mapNotNull { it.optJSONArray("pos") }
        val chartW=bounds.maxOfOrNull { it.n(0)+it.n(2) } ?: 0f
        val chartH=bounds.maxOfOrNull { it.n(1)+it.n(3) } ?: 0f
        if(chartW !in 1f..12000f || chartH !in 1f..30000f) { failed();return }
        chart.minimumWidth=Math.round(chartW*density)
        chart.minimumHeight=Math.round(chartH*density)
        fun place(view:View,x:Float,y:Float,w:Float,h:Float) {
            val width=Math.round(w*density).coerceAtLeast(1)
            val height=Math.round(h*density).coerceAtLeast(1)
            val lp=FrameLayout.LayoutParams(width,height,Gravity.TOP or Gravity.LEFT)
            lp.leftMargin=Math.round(x*density-width/2f)
            lp.topMargin=Math.round(y*density-height/2f)
            chart.addView(view,lp)
        }
        fun caption(value:String,size:Float,color:Int)=label(value,14,color).apply {
            gravity=Gravity.CENTER
            includeFontPadding=false
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,size)
        }
        var chairCount=0
        for((index,part) in parts.withIndex()) {
            val area=part.getJSONArray("pos")
            val heading=part.optJSONArray("heading")
            if(parts.size>1) {
                place(caption(part.optString("name"),17f,AMBER),area.cx(),heading?.cy() ?: (area.n(1)+12f),area.n(2),25f)
            }
            for((rIndex,r) in part.items("rows").withIndex()) {
                val name=r.optString("name")
                val mark=r.getJSONArray("pos")
                place(caption(name,16f,MUTED),mark.cx(),mark.cy(),maxOf(32f,mark.n(2)),28f)
                for((i,item) in r.items("chairs").withIndex()) {
                    val pos=item.getJSONArray("pos")
                    val hit=item.getJSONArray("hit")
                    val code=if(preview) 5 else item.optInt("status",5).coerceIn(0,5)
                    val seat=Chair(code,minOf(pos.n(2),pos.n(3))*density)
                    val description="Row $name, position "+(item.optInt("column",i)+1)+", "
                    seat.contentDescription=description+labels[code]
                    if(code==0) {
                        val key="$index/$rIndex/$i"
                        seat.isFocusable=true
                        seat.setOnClickListener {
                            if(!picks.add(key)) picks.remove(key)
                            seat.code=if(key in picks) 3 else 0
                            seat.contentDescription=description+labels[seat.code]
                            seat.invalidate()
                            summary.text=if(picks.isEmpty()) "Preview only · No seats held" else "${picks.size} selected · No seats held"
                        }
                    }
                    // Keep the tap target inside its own cell, even next to an aisle.
                    val w=minOf(pos.cx()-hit.n(0),hit.n(0)+hit.n(2)-pos.cx())*2
                    val h=minOf(pos.cy()-hit.n(1),hit.n(1)+hit.n(3)-pos.cy())*2
                    place(seat,pos.cx(),pos.cy(),maxOf(pos.n(2),w),maxOf(pos.n(3),h))
                    chairCount++
                }
            }
        }
        if(chairCount==0) {failed();return}
        zoom=SeatZoom(this,chart,scroll) { value ->
            level.text="${Math.round(value*100)}%"
            minus.isEnabled=value>1f
            plus.isEnabled=value<4f
            minus.alpha=if(minus.isEnabled) 1f else 0.45f
            plus.alpha=if(plus.isEnabled) 1f else 0.45f
        }.apply { background=surface(TILE);clipToOutline=true }
        p.add(zoom,8)
        val checked=java.text.SimpleDateFormat("HH:mm:ss",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Kathmandu") }.format(java.util.Date())
        p.add(info("Pinch to zoom · Drag to move · Tap Fit to reset"),10)
        if(!preview) p.add(label("Checked at $checked Nepal time. Availability can change.",12,MUTED),8)
        scroll.scrollTo(0,0)
    }
    private fun back(){ if(seats || loadingMap) restoreShows() else finish() }
    @Deprecated("Android 12 and older")
    override fun onBackPressed()=back()
    override fun onSaveInstanceState(out:Bundle) {
        out.putBoolean("saved",saved)
        super.onSaveInstanceState(out)
    }
    override fun onDestroy() {
        seq++
        if(::reader.isInitialized) {
            (reader.parent as? ViewGroup)?.removeView(reader)
            reader.destroy()
        }
        super.onDestroy()
    }
    companion object {
        private var isolated=false
        private val charts=linkedMapOf<String,Pair<Long,JSONObject>>()
    }
}
