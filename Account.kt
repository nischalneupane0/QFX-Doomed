package local.cinema.lite

import android.app.Activity
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.*
import android.webkit.*
import android.widget.*
import android.window.OnBackInvokedDispatcher

class AccountOne:QfxAccount(1)
class AccountTwo:QfxAccount(2)
class AccountThree:QfxAccount(3)

private const val HOME="https://www.qfxcinemas.com/"
// Keep the QFX page, its controls and its events intact.
private const val ACCOUNT_CSS="""
html,body,.login-popup,.otp-popup {background:#0e1119!important}
body,#root,.App,.movie_n_fests_new {background:#0e1119!important;color:#f5f7fb!important}
.header_new,.footer_new,.search-comp,.show-details-popup .modal-content {
  background:#1c2230!important;color:#f5f7fb!important;border-color:#303b50!important;
}
.header_new .brand-logo {display:none!important}
.header_new .location_tabs_mob,.show-details-popup .tile {
  background:#101521!important;border:1px solid #39445a!important;
  color:#fff!important;border-radius:12px!important;
}
.header_new .new_header_link,.movie_n_fests_new_category {color:#cbd4e5!important;opacity:1!important}
.header_new .active .new_header_link,.header_new .new_header_link.active,
.movie_n_fests_new_category.active,.hero-text .text-primary {color:#ffad54!important}
/* QFX animates the article with inline translateX and opacity on every render. */
.movie_n_fests_grid .parent_poster_wrapper>article {
  transform:none!important;opacity:1!important;animation:none!important;transition:none!important;
}
.movie_n_fests_grid .movie_card_new {transition:none!important}
@media(max-width:767px){
  .header_new.mob_header {opacity:1!important;padding:9px 0!important;box-shadow:0 1px #303b50!important}
  .mob_header .mob_logo_height {height:auto!important;min-height:42px;gap:8px}
  .mob_header .mob_logo_height>div:first-child {min-width:0;flex:1}
  .mob_header .location_tabs_mob {
    min-width:0;width:max-content!important;max-width:100%!important;margin:0!important;min-height:42px;align-items:center;
    padding:0 12px!important;gap:8px;box-sizing:border-box;
  }
  .mob_header .location_tabs_mob img {margin:0!important;flex-shrink:0!important}
  .mob_header .cinema_name_text {
    white-space:nowrap;overflow:hidden;text-overflow:ellipsis;font:600 15px/1.3 system-ui!important;
    max-width:none!important;width:auto!important;min-width:0;
  }
  .mob_header .mob_logo_height>div:last-child {gap:8px}
  .mob_header .mob_logo_height>div:last-child>img,
  .mob_header[data-catalog="2"]>.container-fluid>div>div>img,
  .mob_header[data-searching]>.container-fluid .d-flex>img {
    width:42px!important;height:42px!important;margin:0!important;padding:11px!important;object-fit:contain;
    border-radius:13px;background:#2b374c;box-sizing:border-box;cursor:pointer;
  }
  .mob_header .mob_logo_height>div:last-child>img:first-child,
  .mob_header[data-catalog="2"]>.container-fluid>div>div:last-child>img {background:#39465c;box-shadow:inset 0 0 0 1px #56647c}
  .mob_header[data-catalog]>.container-fluid .list-inline,.doomed-tabs {
    display:grid!important;grid-template-columns:0.7fr 1.25fr 1.25fr;gap:3px;
    background:#101521;border-radius:14px;padding:4px!important;margin:9px 0 0!important;
  }
  .mob_header .doomed-tabs {margin-inline:15px!important}
  .mob_header>.container-fluid .list-inline-item {margin:0!important;min-width:0;width:auto!important;overflow:hidden;border-radius:11px}
  .mob_header[data-catalog] .list-inline .new_header_link,.doomed-tabs a {
    display:flex!important;align-items:center;justify-content:center;box-sizing:border-box;
    min-height:39px;width:100%;padding:4px 1px!important;white-space:nowrap;
    font:600 clamp(11px,3.35vw,14px)/1.25 system-ui!important;text-transform:capitalize!important;
    letter-spacing:0!important;color:#cbd4e5!important;background:transparent!important;
    border:none!important;border-radius:11px;text-decoration:none!important;cursor:pointer;
  }
  .mob_header[data-catalog] .list-inline :is(.list-inline-item,.new_header_link)::after,
  .mob_header[data-catalog] .list-inline :is(.list-inline-item,.new_header_link)::before {display:none!important}
  .mob_header[data-catalog="0"] .list-inline li:first-child .new_header_link,
  .mob_header[data-catalog="1"] .list-inline li:nth-child(2) .new_header_link,
  .mob_header[data-catalog="2"] .list-inline li:nth-child(3) .new_header_link,
  .mob_header .doomed-tabs a[aria-current] {background:#ffad54!important;color:#101521!important}
  .mob_header .header_new_search {
    display:flex!important;align-items:center;min-width:0;flex:1;width:auto!important;height:46px!important;
    margin:0 0 0 10px!important;background:#101521!important;border:1px solid #52617a!important;border-radius:14px!important;
  }
  .mob_header .header_new_search:focus-within {border-color:#ffad54!important;box-shadow:0 0 0 2px #ffad541f}
  .mob_header .header_new_search input {
    min-width:0;width:100%!important;height:100%!important;color:white!important;background:transparent!important;
    font:500 16px/1.3 system-ui!important;border:0!important;outline:0!important;box-shadow:none!important;
    padding:0 42px 0 38px!important;
  }
  .mob_header .header_new_search input::placeholder {color:#b3bccf!important}
  .mob_header .header_new_search {position:relative!important}
  .mob_header .header_new_search img:not(.header_new_search_icon) {
    position:absolute!important;right:12px!important;left:auto!important;top:50%!important;transform:translateY(-50%)!important;
  }
  .mob_header .search-comp {transition:none!important;background:#0e1119!important}
  .mob_header .search-comp.active {opacity:1!important;top:100%!important;height:calc(100vh - 64px)!important;overflow-y:auto!important;overscroll-behavior:contain}
  .mob_header .search_container {padding-top:0!important}
  .mob_header .search_container .inline_scroll {scrollbar-width:none}
  .mob_header .search_container .inline_scroll>section {display:flex;align-items:center;gap:8px}
  .mob_header .search_container .search_tag {
    flex:none;margin:0!important;padding:8px 14px!important;height:auto!important;background:#1c2230!important;
    border:1px solid #39465c!important;border-radius:12px!important;color:#eef3ff!important;
    font:600 13px/1.4 system-ui!important;
  }
  .mob_header .search_container .search_tag.active {background:#ffad54!important;border-color:#ffad54!important;color:#101521!important}
}
.movie_card_new,.movie_poster_details {
  background:#1c2230!important;color:#f5f7fb!important;
}
.movie_card_new {border-radius:15px!important}
.movie_poster_details {border-radius:0 0 14px 14px!important}
.responsive_font_movie_title {color:white!important;font-weight:700!important}
.movie_poster_details .time_poster {color:#c1ccdf!important}
.movie_card_new_label_background,.movie_card_new_label,.book_now_btn,.show-details-popup .tile.active {
  background:#ffad54!important;color:#101521!important;border-color:#ffad54!important;
}
.movie_card_new_label * {color:#101521!important}
.home_banner {display:none!important}
/* Booking stays in the official session. Keep seat geometry and status icons intact. */
.header_new .header_mobile_title_primary {color:#ffad54!important}
.booking_flow_container {
  --ink:#0e1119;--tile:#1c2230;--line:#344157;--muted:#c0cbde;--accent:#ffad54;
  background:var(--ink)!important;color:#f5f7fb!important;font-family:Roboto,system-ui,sans-serif!important;
}
.booking_flow_container .booking_accordion .card {
  background:var(--tile)!important;border:0!important;border-radius:16px!important;
  box-shadow:inset 0 0 0 1px var(--line)!important;
}
.booking_flow_container .booking_accordion .card-header {
  background:#202a3b!important;color:#f5f7fb!important;border:0!important;border-radius:15px!important;
}
.booking_flow_container .booking_accordion .card-header.active {
  background:#2c2a2b!important;box-shadow:inset 4px 0 var(--accent)!important;
}
.booking_accordion .card-header.active article p {color:var(--accent)!important}
.booking_accordion .card-header::after,.booking_accordion .card-header article::after {filter:sepia(1) saturate(3)!important}
.booking_flow_container :is(.booking_accordion_step,.booking_accordion_step_one,.booking_accordion_step_three,.booking_sessions) {
  background:transparent!important;color:#f5f7fb!important;
}
.booking_accordion .booking_accordion_step_label {
  font-size:14px!important;color:var(--muted)!important;font-weight:600!important;
}
.booking_accordion_step_one [data-doomed-admission] {display:none!important}
.booking_accordion_step_one .booking_accordion_step_label {margin:0 0 7px!important}
.booking_accordion_step_one>.row:first-child>.col-xl-7 {margin-bottom:0!important}
.booking_accordion_step_one .booking_date>p {min-height:40px;display:flex;align-items:center;gap:6px}
@media(max-width:360px){
  .booking_accordion_step_one .booking_date>p {padding-inline:6px!important;font-size:14px!important;gap:3px}
  .booking_accordion_step_one .booking_date>p span {font-size:14px!important}
}
.booking_accordion :is(.booking_date>p,.booking_date_n_day,.booking_languages article) {
  background:#111824!important;border-radius:11px!important;color:#f5f7fb!important;
  box-shadow:inset 0 0 0 1px var(--line)!important;border-color:transparent!important;
}
.booking_flow_container .booking_languages {display:flex!important;flex-wrap:wrap!important;gap:7px!important;padding:0!important}
.booking_flow_container .booking_languages article {
  display:flex!important;align-items:center;justify-content:center;flex:1 0 29%;min-width:0;
  margin:0!important;min-height:41px!important;padding:6px 4px!important;max-width:100%!important;
  font-size:13px!important;line-height:17px!important;white-space:normal!important;text-align:center;overflow-wrap:anywhere;
}
.booking_accordion_step_one>.row.mb-2 {margin-bottom:16px!important}
.booking_accordion :is(.booking_date_n_day,.booking_languages article).active {
  background:var(--accent)!important;color:var(--ink)!important;box-shadow:none!important;
}
.booking_accordion .booking_date_n_day.active :is(h5,h6,p) {color:var(--ink)!important}
.booking_flow_container .booking_shows_wrapper {border-color:var(--line)!important;margin-top:18px!important;padding:14px 0 0!important}
.booking_flow_container .booking_shows {
  display:grid!important;grid-template-columns:repeat(auto-fill,minmax(79px,1fr));gap:12px 7px;
  padding:6px 0!important;margin:0!important;
}
.booking_shows_screen_n_price h6 {color:var(--accent)!important}
.booking_shows .movie-card__tooltip__wrapper {
  background:transparent!important;border-color:transparent!important;min-width:0!important;width:100%!important;
  height:50px!important;margin:0!important;padding:0!important;box-sizing:border-box!important;
}
.booking_accordion .booking_shows .show-btn {
  width:100%!important;min-width:76px!important;max-width:none!important;height:100%!important;
  margin:0!important;padding-inline:0!important;box-sizing:border-box!important;border-radius:11px!important;
}
.booking_accordion .booking_shows .show-btn.green {
  background:#172e33!important;box-shadow:inset 0 0 0 1px #429e96!important;
  color:#86ebd2!important;border-color:transparent!important;border-radius:11px!important;
}
.booking_accordion .booking_shows .show-btn .show-time-flow {color:inherit!important}
.booking_accordion .booking_shows .show-btn:is(.disabled,.red,.sold-out,[disabled]) {
  color:#ffa7a7!important;background:#39262c!important;box-shadow:inset 0 0 0 1px #894d58!important;
}
.booking_accordion .booking_shows .show-btn.active {background:var(--accent)!important;color:var(--ink)!important}
.booking_shows .three_d {background:#101521!important;color:var(--muted)!important;border-radius:5px!important}
.booking_flow_container .seat_plan_screen span {color:var(--muted)!important;letter-spacing:2px;text-transform:uppercase}
.booking_flow_container .seat_plan_screen img {filter:brightness(0) saturate(100%) invert(78%) sepia(68%) saturate(920%) hue-rotate(324deg) brightness(105%)}
.booking_flow_container .seat_plan_wrapper:not(.seat_plan_type) {
  background:#101723!important;border-radius:14px!important;box-shadow:inset 0 0 0 1px #33405a;
  scrollbar-color:#62718a #101723;overscroll-behavior-x:contain;
}
.booking_flow_container .seat_plan {margin-inline:auto!important}
.booking_flow_container .seat_plan_wrapper.doomed-map {
  max-height:58vh!important;overflow:auto!important;touch-action:pan-x pan-y;
  overflow-anchor:none;scroll-behavior:auto!important;
}
.doomed-scale::after {content:"Pinch to zoom · Drag to pan";flex-basis:100%;text-align:center;color:#c0cbde;font:12px system-ui}
.booking_flow_container .seat_cell>span {color:#e5ebf7!important;font-weight:600!important;display:inline-block;transform:scale(var(--row-label,1))}
.booking_flow_container .seat_plan_type_info_mobile p {width:fit-content!important;margin-inline:auto!important;transform:scale(var(--price-label,1));transform-origin:center}
.booking_flow_container :is(.seat_plan_type_info,.seat_plan_type_info_mobile) {
  color:var(--accent)!important;border-color:var(--line)!important;
}
.booking_flow_container .seat_plan_icons article {
  display:flex!important;flex-wrap:wrap!important;justify-content:center!important;gap:8px!important;
}
.booking_flow_container .seat_plan_icons article>p {margin:0!important;min-width:64px!important}
.booking_flow_container .seat_plan_icons article>p:last-child {display:flex!important;flex-direction:column;align-items:center}
.booking_flow_container .seat_plan_icons article p p {color:#e1e8f4!important;font-size:12px!important}
.doomed-scale {display:flex;flex-wrap:wrap;justify-content:center;align-items:center;gap:8px;margin:8px auto 12px}
.doomed-scale button {
  border:0;border-radius:12px;background:#2c384e;color:white;font:600 19px system-ui;
  min-width:44px;min-height:42px;padding:0 12px;touch-action:manipulation;
}
.doomed-scale button:first-child {color:#101521;background:#ffad54;font-size:14px;min-width:68px}
.doomed-scale button:disabled {opacity:.4}
.doomed-scale output {color:#e2ebfa;min-width:52px;text-align:center;font:600 14px system-ui}
.booking_flow_container :is(.btn-main,.btn-primary),.movie-bottom-checkout .btn-main {
  background:#ffad54!important;border-color:#ffad54!important;color:#101521!important;border-radius:12px!important;
}
.booking_data_final,.movie-bottom-checkout {background:#1c2230!important;color:#f5f7fb!important;border-color:#344157!important}
.booking_flow_container button:disabled {opacity:.55!important}
.footer_new_icon_links img.active {filter:brightness(0) saturate(100%) invert(78%) sepia(68%) saturate(920%) hue-rotate(324deg) brightness(105%)!important}
/* The native header supplies the wordmark. Leave avatars and provider icons alone. */
:is(.user-profile-page,.profile-box,.login-popup,.register-popup,.otp-popup,.register-complete-popup)
:is(.qfx-logo,.qfx_logo,.navbar-brand,img[alt="QFX" i],img[alt="QFX Cinemas" i],
    img[alt="QFX logo" i],img[src*="qfx" i][src*="logo" i],img[src*="/logo." i]) {
  display:none!important;
}
html,body,.user-profile-page,.mobile-sidebar {
  background-color:#0e1119!important;color:#f5f7fb!important;
}
:is(.login-popup,.otp-popup) .modal-content,
:is(.login-popup,.otp-popup) .wrapper,
.profile-box,.profile-content,.profile-header,.profile-header_new,
.profile-accordion .card,.profile-accordion .card-body {
  background:#1c2230!important;color:#f5f7fb!important;
  border-color:#384256!important;border-radius:18px!important;
}
:is(.login-popup,.otp-popup) .modal-content {
  border:1px solid #384256!important;box-shadow:0 14px 42px #0007!important;
}
:is(.login-popup,.otp-popup,.user-profile-page,.mobile-sidebar) {
  color-scheme:dark;accent-color:#ffad54;
  font-family:Roboto,system-ui,sans-serif!important;
}
:is(.login-popup,.otp-popup,.user-profile-page) :is(label,label>span,h1,h2,h3,h4,h5,h6,.title),
.mobile-sidebar .sidebar-links a {color:#f5f7fb!important}
:is(.login-popup,.otp-popup,.user-profile-page) :is(input:not([type=checkbox],[type=radio],[type=submit]),select,textarea),
.otp-input,.otp-input-new {
  color:#fff!important;background-color:#101521!important;border:1px solid #46516a!important;
  border-radius:12px!important;caret-color:#ffad54!important;
}
:is(.login-popup,.otp-popup,.user-profile-page) input::placeholder {color:#a8b4cb!important;opacity:1}
:is(.login-popup,.otp-popup,.user-profile-page) :is(input,select,textarea):focus {
  outline:2px solid #ffad54!important;outline-offset:1px;
}
.login-popup .register_tabs {background:#101521!important;border:0!important;border-radius:12px!important;padding:4px!important;margin-top:16px!important}
.login-popup .register_tabs .tabs {color:#bcc7dc!important;border:0!important;border-radius:9px!important}
.login-popup .register_tabs .tabs.active,
:is(.login-popup,.otp-popup,.user-profile-page,.mobile-sidebar) .btn-main,
.save_otp_btn {
  background:#ffad54!important;border-color:#ffad54!important;color:#101521!important;
  font-weight:700!important;border-radius:12px!important;
}
:is(.login-popup,.otp-popup,.user-profile-page) button:disabled {opacity:.6!important}
.login-popup .login-popup__actions .btn-basic,.otp-popup .btn-basic {
  background:#262f40!important;color:#ffc17d!important;border:1px solid #455069!important;border-radius:12px!important;
}
:is(.login-popup,.otp-popup,.user-profile-page) .error {color:#ff9999!important}
[data-live-profile] {padding-left:12px!important;padding-right:12px!important}
[data-live-profile]::before {
  content:"My account";display:block;margin:4px 4px 16px;color:#fff;
  font:700 25px/1.25 Roboto,system-ui,sans-serif;letter-spacing:-.5px;
}
[data-live-profile] .container-fluid {padding:0!important}
[data-live-profile] .profile-box {border:1px solid #303b50!important;overflow-wrap:anywhere}
[data-live-profile] :is(.profile-header,.profile-header_new) {
  background:linear-gradient(125deg,#302b2a,#1c2230 75%)!important;padding:18px!important;
}
[data-live-profile] .user-name h6 {font-size:20px!important;font-weight:700!important}
[data-live-profile] :is(.user-name p,.custom-form label,.text-muted) {color:#b3bccf!important}
[data-live-profile] .profile-content .nav-pills {
  display:flex!important;flex-wrap:wrap!important;gap:8px;padding:12px!important;
  background:#101521!important;border-radius:14px!important;
}
[data-live-profile] .profile-content .nav-pills .nav-item {margin:0!important;flex:1 1 auto!important}
[data-live-profile] .profile-content .nav-pills .nav-link {
  background:#242e40!important;border-radius:12px!important;color:#f5f7fb!important;
  min-height:44px;padding:10px 12px!important;border:none!important;
}
[data-live-profile] .profile-content .nav-pills .nav-item .active,
[data-live-profile] .user-settings .btn-update {
  background:#ffad54!important;color:#101521!important;border-radius:12px!important;
}
[data-live-profile] .nav-link.active :is(span,p,div) {color:#101521!important}
[data-live-profile] .user-settings .content {background:#1c2230!important;padding:14px!important;border-radius:16px}
[data-live-profile] .user-settings .custom-form .form-control {
  border-radius:12px!important;min-height:44px;background:#101521!important;color:#fff!important;
}
[data-live-profile] .user-settings .btn-cancel {background:#303a50!important;color:white!important;border-radius:12px}
"""
private var initialized=false // Each activity runs in its own process.

abstract class QfxAccount(private val slot:Int):Activity() {
    private var browser:WebView?=null
    private fun official(uri:Uri)=uri.scheme=="https" && uri.encodedAuthority=="www.qfxcinemas.com"
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun back() {
        val view=browser
        if(view!=null && view.canGoBack() && view.url!=HOME) view.goBack() else finish()
    }
    @Deprecated("Legacy Android back handling")
    override fun onBackPressed()=back()

    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        if(Build.VERSION.SDK_INT<28) { finish();return }
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setBackgroundColor(0xff0e1119.toInt())
            if(Build.VERSION.SDK_INT>=30) setOnApplyWindowInsetsListener { v,i ->
                val pad=i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime() or WindowInsets.Type.displayCutout())
                v.setPadding(pad.left,pad.top,pad.right,pad.bottom)
                WindowInsets.CONSUMED
            }
        }
        setContentView(root)
        val bar=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
        root.addView(bar,-1,dp(52))
        fun control(title:String,action:()->Unit)=Button(this).apply {
            text=title
            isAllCaps=false
            setTextColor(0xffffad54.toInt())
            setBackgroundColor(Color.TRANSPARENT)
            minWidth=dp(56)
            setOnClickListener { action() }
        }
        bar.addView(control("Switch"){finish()})
        bar.addView(doomedLogo().apply {
            contentDescription="QFX Doomed home"
            setOnClickListener { browser?.loadUrl(HOME) }
        },LinearLayout.LayoutParams(0,dp(50),1f))
        bar.addView(control("Reload"){browser?.reload()})
        root.addView(TextView(this).apply {
            text="Account $slot"
            gravity=Gravity.CENTER
            setTextColor(0xffb3bccf.toInt())
            textSize=13f
            setPadding(0,0,0,dp(6))
        },-1,-2)
        val message=TextView(this).apply {
            text="Loading QFX…"
            gravity=Gravity.CENTER
            setPadding(dp(10),dp(8),dp(10),dp(8))
            setTextColor(Color.WHITE)
        }
        root.addView(message,-1,-2)
        val view=try {
            if(!initialized) {
                WebView.setDataDirectorySuffix("qfx_account_$slot")
                initialized=true
            }
            WebView(this)
        } catch(e:RuntimeException) {
            message.text="Cannot open an isolated session. Update Android System WebView and reopen the app."
            return
        }
        browser=view
        view.visibility=View.INVISIBLE
        view.setBackgroundColor(0xff0e1119.toInt())
        view.settings.apply {
            javaScriptEnabled=true
            domStorageEnabled=true
            allowFileAccess=false
            allowContentAccess=false
            mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically=false
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(view,false)
        view.webChromeClient=WebChromeClient()
        view.webViewClient=object:WebViewClient() {
            private var failed=false
            override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest):Boolean {
                if(!r.isForMainFrame || official(r.url)) return false
                message.text="Only www.qfxcinemas.com opens here."
                message.visibility=View.VISIBLE
                return true
            }
            override fun onPageStarted(v:WebView,url:String,icon:android.graphics.Bitmap?) {
                failed=false
                v.visibility=View.INVISIBLE
                if(!official(Uri.parse(url))) {
                    failed=true
                    v.stopLoading()
                    v.visibility=View.GONE
                }
                message.visibility=View.VISIBLE
                message.text=if(failed) "Outside QFX. Tap Reload." else "Loading QFX…"
            }
            override fun onReceivedError(v:WebView,r:WebResourceRequest,e:WebResourceError) {
                if(!r.isForMainFrame) return
                failed=true
                message.visibility=View.VISIBLE
                message.text="Could not load QFX. Check your connection and tap Reload."
            }
            override fun onPageFinished(v:WebView,url:String) {
                if(failed || !official(Uri.parse(url))) return
                v.evaluateJavascript("""
                    (() => {
                      if(location.origin!=='https://www.qfxcinemas.com') return false;
                      const existing=document.getElementById('doomed-theme');
                      if(existing) return Boolean(existing.sheet && existing.sheet.cssRules.length);
                      const style=document.createElement('style');
                      style.id='doomed-theme';
                      style.textContent=`$ACCOUNT_CSS`;
                      document.head.appendChild(style);
                      if(!style.sheet || !style.sheet.cssRules.length) return false;
                      // Scale the original table as one unit. Do not reconstruct rows or handle seat taps.
                      const maps=new Map();
                      function attachMap(table){
                        const wrap=table.closest('.seat_plan_wrapper');
                        if(!wrap || !CSS.supports('zoom','0.5'))return;
                        const tools=document.createElement('div');
                        tools.className='doomed-scale';
                        tools.setAttribute('role','group');
                        tools.setAttribute('aria-label','Seat map zoom');
                        const level=document.createElement('output');
                        const levels=[1,1.4,2,2.8,4];
                        let factor=1,lastWidth=0,lastHeight=0,fit=1,pinch=null;
                        wrap.classList.add('doomed-map');
                        function control(label,title,change){
                          const b=document.createElement('button');
                          b.type='button';b.textContent=label;b.setAttribute('aria-label',title);
                          b.onclick=()=>scale(change());
                          tools.appendChild(b);return b;
                        }
                        control('Fit','Fit all seats',()=>1);
                        const minus=control('−','Zoom out',()=>levels.filter(n=>n<factor-0.01).pop()||1);
                        tools.appendChild(level);
                        const plus=control('+','Zoom in',()=>levels.find(n=>n>factor+0.01)||4);
                        function anchor(x,y){
                          const r=table.getBoundingClientRect();
                          return {u:(x-r.left)/r.width,v:(y-r.top)/r.height,x,y};
                        }
                        function scale(next,point){
                          if(!wrap.clientWidth || !table.offsetWidth)return;
                          const box=wrap.getBoundingClientRect();
                          const pivot=point||anchor(box.left+box.width/2,box.top+box.height/2);
                          if(lastWidth!==wrap.clientWidth || lastHeight!==innerHeight){
                            lastWidth=wrap.clientWidth;
                            lastHeight=innerHeight;
                            table.style.zoom='1';
                            fit=Math.min(1,(wrap.clientWidth-3)/table.offsetWidth,
                              (innerHeight*0.58-3)/table.offsetHeight);
                          }
                          factor=Math.min(4,Math.max(1,next));
                          table.style.zoom=String(fit*factor);
                          const zoom=Number(table.style.zoom);
                          table.style.setProperty('--price-label',String(Math.min(2,Math.max(1,1/zoom))));
                          table.style.setProperty('--row-label',String(Math.min(1.65,Math.max(1,0.85/zoom))));
                          if(factor===1){
                            const correction=Math.min(1,wrap.clientWidth/wrap.scrollWidth,wrap.clientHeight/wrap.scrollHeight);
                            if(correction<1)table.style.zoom=String(fit*correction*0.99);
                            wrap.scrollTo(0,0);
                          }else{
                            // Keep the same seat under the midpoint as the fingers move.
                            const r=table.getBoundingClientRect();
                            wrap.scrollBy(r.left+pivot.u*r.width-pivot.x,r.top+pivot.v*r.height-pivot.y);
                          }
                          minus.disabled=factor===1;plus.disabled=factor===4;
                          const value=Math.round(factor*100)+'%';
                          if(level.textContent!==value)level.textContent=value;
                        }
                        function gesture(event){
                          if(!pinch && event.touches.length!==2)return;
                          if(event.cancelable)event.preventDefault();
                          if(event.touches.length!==2 || event.type==='touchcancel'){
                            pinch=null;return;
                          }
                          const [a,b]=event.touches;
                          const distance=Math.max(1,Math.hypot(a.clientX-b.clientX,a.clientY-b.clientY));
                          const x=(a.clientX+b.clientX)/2,y=(a.clientY+b.clientY)/2;
                          if(!pinch){
                            pinch={...anchor(x,y),distance,factor};
                            return;
                          }
                          scale(pinch.factor*distance/pinch.distance,{...pinch,x,y});
                        }
                        const events=['touchstart','touchmove','touchend','touchcancel'];
                        for(const name of events)wrap.addEventListener(name,gesture,{passive:false,capture:true});
                        wrap.before(tools);
                        function resize(){if(wrap.clientWidth!==lastWidth || innerHeight!==lastHeight)scale(factor)}
                        const observer=new ResizeObserver(resize);
                        observer.observe(wrap);
                        window.addEventListener('resize',resize);
                        maps.set(table,()=>{
                          observer.disconnect();tools.remove();wrap.classList.remove('doomed-map');
                          window.removeEventListener('resize',resize);
                          for(const name of events)wrap.removeEventListener(name,gesture,true);
                        });
                        scale(1);
                      }
                      function updatePage(){
                        // Match only the two standard admission messages. Keep new venue notices visible.
                        document.querySelectorAll('.booking_accordion_step_one article.col-xl-5').forEach(box=>{
                          const text=Array.from(box.querySelectorAll(':scope > .booking_sessions'),
                            n=>n.textContent.trim().replace(/\s+/g,' '));
                          const notice=text.length===2 &&
                            /^Tickets are required for all admissions\. No entry for children under 2\.5 feet\.?$/i.test(text[0]) &&
                            /^बृद्ध देखि बालक सम्म सबै दर्शकहरुलाई सिनेमा हेर्न तोकिएको टिकट दर लागू हूनेछ । २\.५ फीट भन्दा मुनिको बालबालिकालाई सिनेमाघर भित्र प्रवेश निषेध गरिएको छ।$/.test(text[1]);
                          box.toggleAttribute('data-doomed-admission',notice && box.children.length===5 &&
                            !box.querySelector('button,input,a,[role=alert]'));
                        });
                        const header=document.querySelector('header.mob_header');
                        if(header){
                          const page=['/','/now-showing','/upcoming'].indexOf(location.pathname.replace(/\/$/,'')||'/');
                          const searching=!!header.querySelector('.header_new_search');
                          header.toggleAttribute('data-searching',searching);
                          if(page<0 || searching)header.removeAttribute('data-catalog');
                          else header.dataset.catalog=String(page);
                          // On Coming Soon the site replaces its tabs with a back arrow.
                          const extra=header.querySelector('.doomed-tabs');
                          if(page===2 && !searching && !header.querySelector('.new_header_link')){
                            if(!extra){
                              const tabs=document.createElement('nav');
                              tabs.className='doomed-tabs';
                              tabs.setAttribute('aria-label','Movies');
                              for(const [label,path] of [['Home','/'],['Now Showing','/now-showing'],['Coming Soon','/upcoming']]){
                                const link=document.createElement('a');
                                link.textContent=label;link.href=path;
                                if(path==='/upcoming')link.setAttribute('aria-current','page');
                                tabs.appendChild(link);
                              }
                              header.appendChild(tabs);
                            }
                          }else if(extra)extra.remove();
                        }
                        maps.forEach((dispose,table)=>{
                          if(!table.isConnected){dispose();maps.delete(table)}
                        });
                        document.querySelectorAll('.booking_flow_container table.seat_plan').forEach(table=>{
                          if(!maps.has(table) && table.querySelector('.seat_cell img')) attachMap(table);
                        });
                        // QFX can mount the carousel again after in-page navigation.
                        document.querySelectorAll('.home_banner').forEach(banner=>{
                          const autoplay=banner.swiper?.autoplay;
                          if(autoplay?.running) autoplay.stop();
                        });
                        document.querySelectorAll('.user-profile-page').forEach(e=>{
                          e.toggleAttribute('data-live-profile', !e.closest('.mobile-sidebar,header,nav,.navbar,.modal'));
                        });
                      }
                      updatePage();
                      new MutationObserver(updatePage).observe(document.body,{subtree:true,childList:true});
                      return true;
                    })()
                """) { applied ->
                    if(browser!==v || !official(Uri.parse(v.url ?: "")) || failed) return@evaluateJavascript
                    // Keep the official page usable even if its styling policy changes.
                    message.visibility=View.GONE
                    v.visibility=View.VISIBLE
                    if(applied!="true") Toast.makeText(this@QfxAccount,"Using QFX website colors",Toast.LENGTH_SHORT).show()
                    if(intent.getBooleanExtra("newSlot",false) && v.url==HOME) {
                        intent.removeExtra("newSlot")
                        v.evaluateJavascript("""
                            (() => {
                              if(location.href!=='https://www.qfxcinemas.com/')return;
                              const timer=setInterval(()=>{
                                if(location.pathname!=='/' || document.querySelector('.login-popup,.otp-popup')){
                                  clearInterval(timer);return;
                                }
                                if(document.querySelector('.modal.show'))return;
                                const login=Array.from(document.querySelectorAll('button.btn-main')).find(b=>b.textContent.trim()==='Sign In');
                                if(login){clearInterval(timer);login.click();}
                              },400);
                              setTimeout(()=>clearInterval(timer),60000);
                            })()
                        """,null)
                    }
                }
            }
        }
        root.addView(view,LinearLayout.LayoutParams(-1,0,1f))
        if(Build.VERSION.SDK_INT>=33) onBackInvokedDispatcher.registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
        view.loadUrl(HOME)
    }
    override fun onDestroy() {
        browser?.let { (it.parent as? ViewGroup)?.removeView(it);it.destroy() }
        browser=null
        super.onDestroy()
    }
}
