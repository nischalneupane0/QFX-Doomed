package local.cinema.lite

import android.app.Activity
import android.content.Intent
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
class AccountFour:QfxAccount(4)
class AccountFive:QfxAccount(5)
class AccountSix:QfxAccount(6)
class AccountSeven:QfxAccount(7)
class AccountEight:QfxAccount(8)
class AccountNine:QfxAccount(9)
class AccountTen:QfxAccount(10)

private const val HOME="https://www.qfxcinemas.com/"
private const val CATALOG=HOME+"now-showing"
private const val EPAY="epay.esewa.com.np"
private const val QFX_API="website-api.qfxcinemas.com"
private const val EPAY_ID_FIELD="""
() => {
  if(location.origin!=='https://epay.esewa.com.np')return null;
  const candidates=[];
  for(const e of document.querySelectorAll('input')){
    if(!['text','tel','email','number'].includes(e.type) || !e.matches(':enabled') || e.readOnly ||
       e.closest('[inert],[aria-hidden=true]') || !e.getClientRects().length ||
       getComputedStyle(e).visibility!=='visible' || (e.maxLength>=0 && e.maxLength<10))continue;
    const refs=(e.getAttribute('aria-labelledby')||'').split(/\s+/).filter(Boolean);
    const label=[e.autocomplete,e.name,e.id,e.placeholder,e.getAttribute('aria-label'),
      ...refs.map(id=>document.getElementById(id)?.textContent),
      ...Array.from(e.labels||[],l=>l.textContent)].join(' ').toLowerCase().replace(/[_-]/g,' ');
    if(/otp|one *time|verification|captcha|pass *word|passcode|pin|token|amount|security code|cvv/.test(label))continue;
    const rank=/e *sewa *(id|number)/.test(label)?3:
      /user *name|user *id|login *id/.test(label)?2:
      /mobile|phone *number/.test(label)?1:0;
    if(rank)candidates.push({e,rank});
  }
  candidates.sort((a,b)=>b.rank-a.rank);
  if(!candidates.length || candidates[0].rank===candidates[1]?.rank)return null;
  return candidates[0].e;
}
"""
private const val EPAY_LINKS="""
(() => {
  if(location.origin!=='https://epay.esewa.com.np')return;
  if(window.qfxLinkObserver)return;
  const register=/^(?:don['’]?t have an account\s*\??\s*)?(?:register|sign up)(?: now| here)?[.!]?$/i;
  const forgot=/^forgot (?:your )?password\s*\??$/i;
  const text=e=>e.textContent.trim().replace(/\s+/g,' ');
  const style=document.createElement('style');
  style.textContent='html:not([data-show-help]) [data-epay-help]{display:none!important}';
  document.head.appendChild(style);
  function update(){
    const targets=new Set();
    for(const link of document.querySelectorAll('a,button[type=button],[role=link]')){
      const title=text(link);
      if(!register.test(title) && !forgot.test(title))continue;
      let item=link;
      for(let i=0;i<3;i++){
        const parent=item.parentElement;
        if(!parent || !parent.matches('div,p,span,small,li') ||
           parent.querySelector('input,select,textarea,iframe,[role=alert],.error') ||
           !register.test(text(parent)))break;
        item=parent;
      }
      targets.add(item);
    }
    document.querySelectorAll('[data-epay-help]').forEach(e=>{
      if(!targets.has(e))e.removeAttribute('data-epay-help');
    });
    targets.forEach(e=>e.setAttribute('data-epay-help',''));
  }
  window.qfxLinkObserver=new MutationObserver(update);
  window.qfxLinkObserver.observe(document.body,{childList:true,subtree:true,characterData:true});
  update();
})()
"""

// Match the entire authority, including any user info or nonstandard port.
internal fun checkoutHost(scheme:String?,authority:String?):Boolean =
    scheme=="https" && (authority==EPAY || authority==QFX_API)
// Keep the QFX page, its controls and its events intact.
private const val ACCOUNT_CSS="""
html,body,.login-popup,.otp-popup {background:#0e1119!important}
body,#root,.App,.movie_n_fests_new {background:#0e1119!important;color:#f5f7fb!important}
.header_new,.footer_new,.search-comp,.show-details-popup .modal-content {
  background:#1c2230!important;color:#f5f7fb!important;border-color:#303b50!important;
}
.header_new .brand-logo {display:none!important}
/* QFX's three-line menu has no class or alt label. Keep search and back icons. */
.mob_header img[src^="data:image/svg+xml"][src*="viewBox='0%200%2024%2018'"][src*="%3cline" i] {
  display:none!important;
}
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
  .show-details-popup.modal:has(.btn-main-group>.tile) {
    transition:opacity 180ms ease!important;
  }
  .show-details-popup.modal:has(.btn-main-group>.tile) .modal-dialog {
    margin:0 auto!important;width:100%!important;max-width:500px!important;
    min-height:100%!important;display:flex!important;align-items:flex-end!important;
    transform:translateY(36px)!important;transition:transform 180ms ease-in!important;
  }
  .show-details-popup.modal.show:has(.btn-main-group>.tile) .modal-dialog {
    transform:translateY(0)!important;transition:transform 260ms cubic-bezier(.22,1,.36,1)!important;
  }
  .show-details-popup .modal-content:has(.btn-main-group>.tile) {
    background:#191f2c!important;border:1px solid #343e51!important;border-bottom:none!important;
    border-radius:24px 24px 0 0!important;padding:0!important;overflow:auto;max-height:92vh;
    box-shadow:0 -10px 36px #0003;
  }
  .show-details-popup .wrapper:has(.btn-main-group>.tile) {
    background:transparent!important;border:0!important;border-radius:0!important;
    padding:22px 18px 24px!important;position:relative;min-height:0!important;height:auto!important;
  }
  .show-details-popup .wrapper:has(.tile)>.row {margin:0!important;padding:0!important}
  .show-details-popup .wrapper:has(.tile)>.row>div {padding:0!important;margin:0!important}
  .show-details-popup .wrapper:has(.tile) .close-btn-main {
    position:absolute!important;top:10px!important;right:10px!important;width:44px!important;height:44px!important;
    padding:15px!important;box-sizing:border-box;background:radial-gradient(circle,#2b3446 54%,transparent 56%);
  }
  .show-details-popup .wrapper:has(.tile) .sub-heading {
    color:#fff!important;font:700 21px/1.2 system-ui!important;border:0!important;padding:0!important;margin:0 0 20px!important;
  }
  .show-details-popup .btn-main-group:has(>.tile) {
    display:grid!important;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px!important;margin:0!important;padding:0!important;
  }
  .show-details-popup .btn-main-group button.tile {
    width:100%!important;max-width:none!important;min-width:0!important;min-height:50px!important;height:auto!important;
    margin:0!important;padding:10px 4px!important;font:600 15px/1.25 system-ui!important;
    background:#242d3e!important;border-color:#39465c!important;white-space:normal;overflow-wrap:anywhere;
    transition:transform 120ms ease,background-color 150ms ease;
  }
  .show-details-popup .btn-main-group button.tile.active {
    background:#ffad54!important;border-color:#ffad54!important;color:#101521!important;
  }
  .show-details-popup .btn-main-group button.tile:active,.mob_header .location_tabs_mob:active {
    transform:scale(.97);background:#39465c!important;
  }
  @media(prefers-reduced-motion:reduce){
    .show-details-popup.modal:has(.tile),.show-details-popup.modal:has(.tile) .modal-dialog,
    .show-details-popup .btn-main-group button.tile {transition:none!important;transform:none!important}
  }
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
    display:grid!important;grid-template-columns:1fr 1fr 1.14fr;gap:3px;
    background:#101521;border-radius:14px;padding:4px!important;margin:9px 0 0!important;
  }
  .mob_header .doomed-tabs {margin-inline:15px!important}
  .mob_header>.container-fluid .list-inline-item {margin:0!important;min-width:0;width:auto!important;overflow:hidden;border-radius:11px}
  .mob_header[data-catalog] .list-inline .new_header_link,.doomed-tabs a {
    display:flex!important;align-items:center;justify-content:center;box-sizing:border-box;
    min-height:44px;width:100%;padding:4px 1px!important;white-space:normal!important;text-align:center;
    font:600 clamp(11px,3.35vw,14px)/1.25 system-ui!important;text-transform:capitalize!important;
    letter-spacing:0!important;color:#cbd4e5!important;background:transparent!important;
    border:none!important;border-radius:11px;text-decoration:none!important;cursor:pointer;
  }
  .mob_header[data-catalog] .list-inline :is(.list-inline-item,.new_header_link)::after,
  .mob_header[data-catalog] .list-inline :is(.list-inline-item,.new_header_link)::before {display:none!important}
  .footer_new_icon_links>img:first-child[src*="viewBox='0%200%2027%2025'"],
  .mob_header[data-catalog] .list-inline [data-home-tab] {display:none!important}
  .mob_header[data-catalog] .list-inline [data-current-tab] .new_header_link,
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
[data-doomed-food-step], [data-doomed-skipping]:not(:has(.error,[role=alert],.modal,.fnb-item-details)) {display:none!important}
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
[data-doomed-qr-note],
[data-doomed-qr-note]+.checkbox-container:has(>input#termsCheckbox:checked) {display:none!important}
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
.booking_flow_container .seat_cell>span {color:#e5ebf7!important}
.booking_flow_container .seat_plan_wrapper.doomed-map {
  max-height:58vh!important;overflow:auto!important;touch-action:pan-x pan-y;
  overflow-anchor:none;scroll-behavior:auto!important;
}
.doomed-scale::after {content:"Pinch to zoom · Drag to pan";flex-basis:100%;text-align:center;color:#c0cbde;font:12px system-ui}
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
/* Keep QFX's own payment button, including its disabled and loading states. */
[data-epay-only] {display:flex!important;justify-content:center;padding:0!important}
[data-epay-only]>button:not([data-epay-action]),
[data-epay-action]>img,[data-partner-heading],
.card[data-payment-open]>.card-header,
.card[data-details-done],
.card[data-details-ready]>.card-header,
.card[data-details-ready] form.booking_accordion_step>.custom-form>:is(label,div):not(:has(button.payment-submit-btn)) {
  display:none!important;
}
.payment-methods[data-epay-only]>button[data-epay-action] {
  width:100%!important;max-width:440px!important;min-height:50px!important;height:auto!important;
  color:#101521!important;background:#ffad54!important;border:0!important;border-radius:14px!important;
  font:700 16px/1.3 system-ui!important;padding:14px!important;margin:0!important;
}
/* QFX animates ::after as a spinner. Here it carries the button label. */
.payment-methods > button[data-epay-action]::after {
  content:"Continue to eSewa";animation:none!important;transform:none!important;
  width:auto!important;height:auto!important;border:0!important;margin:0!important;
}
.payment-methods > button[data-epay-action]:is(.loader-text,.loader)::after {content:"Opening eSewa…"}
/* Other payment methods and applied discounts share QFX's promo-code-input class. */
.payment-methods > button:has(img:is([src*="connectips" i],[alt="Connect IPS" i],[alt="ConnectIPS" i])),
.register_tabs > .tabs:has(> .voucher-btn),
.register_tabs:has(> .tabs:only-child > .voucher-btn),
.promo-code-input:has(.promo_code_wrapper),
.promo-code-input:has(.promo_code_wrapper) + .promo-code-input:has(.custom-accordion) {
  display:none!important;
}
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
body[data-profile-view] :is(.header_new,.mob_header,.footer_new),
[data-live-profile] .profile-header_new .lol:has(.my_loyalty_points),
[data-live-profile] :is(.custom-upload,[data-hidden-profile-tab]),
[data-live-profile] .user-settings > :not(.profile-details) {display:none!important}
[data-live-profile] {
  padding:8px 12px 28px!important;margin-top:0!important;overflow-wrap:anywhere;
}
[data-live-profile] .profile-top {
  display:flex;align-items:center;justify-content:space-between;gap:8px;margin:0 2px 12px;
}
[data-live-profile] .profile-top h1 {font:700 23px/1.2 system-ui!important;margin:0;letter-spacing:-.5px}
[data-live-profile] .profile-top a {
  display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 12px;
  background:#242e40;color:#ffc17d!important;border-radius:12px;font:600 14px system-ui;text-decoration:none;
}
[data-live-profile] .profile-top a:active {background:#354156}
[data-live-profile] .container-fluid {padding:0!important}
[data-live-profile] .profile-box {
  border:1px solid #303b50!important;border-radius:22px!important;background:#151b27!important;
}
[data-live-profile] :is(.profile-header,.profile-header_new) {
  background:radial-gradient(ellipse at top left,#483327,transparent 72%),#20293a!important;
  padding:22px 16px!important;border-radius:21px 21px 0 0!important;border-bottom:1px solid #354156!important;
}
[data-live-profile] .user-img {
  width:60px!important;flex-shrink:0;margin-right:16px!important;
}
[data-live-profile] .user-img>img:first-child {
  width:60px!important;height:60px!important;object-fit:cover;border-radius:50%;
  box-shadow:0 0 0 3px #202536,0 0 0 5px #ffad54;
}
[data-live-profile] .user-name {min-width:0}
[data-live-profile] .user-name h6 {
  font:700 21px/1.25 system-ui!important;letter-spacing:-.4px!important;margin:0!important;
}
[data-live-profile] .user-name p {
  font:400 14px/1.5 system-ui!important;color:#c6d0e3!important;margin:4px 0 0!important;
}
[data-live-profile] .profile-content .nav-pills {
  display:grid!important;grid-template-columns:repeat(auto-fit,minmax(min(128px,100%),1fr))!important;
  gap:8px!important;padding:12px!important;margin:0!important;background:#151b27!important;border-radius:16px;
}
[data-live-profile] .profile-content .nav-pills .nav-item {min-width:0;margin:0!important}
[data-live-profile] .profile-content .nav-pills .nav-link {
  display:flex;align-items:center;justify-content:center;gap:6px;text-align:center;
  background:#242e40!important;border-radius:12px!important;color:#dae3f3!important;
  width:100%;min-height:48px;padding:10px 6px!important;border:1px solid #344258!important;
  font:600 14px/1.3 system-ui!important;white-space:normal!important;
}
[data-live-profile] .profile-content .nav-pills .nav-item .active {
  background:#ffad54!important;border-color:#ffad54!important;color:#101521!important;border-radius:12px!important;
}
[data-live-profile] .nav-link.active :is(span,p,div) {color:#101521!important}
[data-live-profile] .profile-content .nav-pills .nav-item .active svg path {fill:#101521!important}
[data-live-profile] .profile-details {
  display:block;background:#1c2230;margin:0 0 12px;padding:0 16px;border-radius:16px;
}
[data-live-profile] .profile-details>div {padding:13px 0}
[data-live-profile] .profile-details>div+div {border-top:1px solid #354156}
[data-live-profile] .profile-details dt {font:500 13px/1.4 system-ui;color:#b9c5da}
[data-live-profile] .profile-details dd {
  font:600 16px/1.45 system-ui;color:#f5f7fb;margin:3px 0 0;overflow-wrap:anywhere;
}
[data-live-profile] .user-history-filters {
  flex:1;min-width:0;text-align:center;padding:12px 2px!important;margin:0!important;
  font:600 13px system-ui!important;color:#bbc6da!important;background:transparent!important;
}
[data-live-profile] .user-history-filters-selected {color:#ffb767!important;border-bottom:2px solid #ffad54!important}
.qfx-open-tickets {
  display:flex!important;align-items:center;justify-content:center;min-height:48px;
  max-width:420px;margin:14px auto;padding:10px 16px;border-radius:14px;
  background:#ffad54!important;color:#101521!important;text-decoration:none!important;
  font:700 16px/1.35 system-ui!important;
}
body[data-holds-open] {overflow:hidden!important}
#qfx-holds {
  position:fixed;inset:0;z-index:2147483640;overflow:auto;overscroll-behavior:contain;
  background:#0e1119;color:#f5f7fb;padding:14px 16px 28px;font:400 15px/1.45 system-ui;
}
#qfx-holds .hold-top {display:flex;align-items:center;justify-content:space-between;gap:8px}
#qfx-holds .hold-top h1 {font:700 clamp(19px,5.4vw,24px)/1.2 system-ui;color:#fff;margin:0}
#qfx-holds .hold-link {
  display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 14px;
  border-radius:12px;background:#273348;color:#ffc280;text-decoration:none;font-weight:600;
}
#qfx-holds .hold-timer {display:flex;align-items:center;justify-content:space-between;
  padding:10px 14px;background:#30281f;color:#ffc280;font-weight:600}
#qfx-holds time {font:700 20px/1.2 monospace}
#qfx-holds .hold-note {padding:16px 0;color:#bbc8de}
#qfx-holds .reservation-list {display:grid;gap:14px;margin-top:16px}
#qfx-holds .reservation-card .open-ticket {display:flex;align-items:center;justify-content:center;text-decoration:none}
#qfx-holds * {box-sizing:border-box}
#qfx-holds .reservation-card .open-ticket {background:#ffad54;color:#101521;font-weight:700}
#qfx-holds .hold-status {padding:12px 14px;color:#c6d1e2;font-size:14px}
#qfx-holds .hold-action {
  display:flex;align-items:center;justify-content:center;flex:1;min-height:48px;width:100%;
  border:0;background:#242f42;color:#ffabab;font:600 15px system-ui;text-decoration:none
}
#qfx-holds .hold-action.keep {color:#fff;background:#35455d}
#qfx-holds .hold-actions {display:flex;gap:1px}
#qfx-holds .booking-facts {overflow-wrap:anywhere}
#qfx-holds .seat-tags {display:flex;gap:5px;flex-wrap:wrap}
#qfx-holds .seat-tags span {padding:4px 9px;border-radius:7px;background:#364960;color:white}
[data-live-profile] .user-history-table-container:has(.reservation-list) {
  width:100%!important;max-height:none!important;overflow:visible!important;padding:0!important;
}
[data-live-profile] .reservation-list + table {display:none!important}
[data-live-profile] .reservation-list {display:grid;gap:14px;margin:14px 0}
.reservation-list .reservation-card {
  display:block;text-align:left;white-space:normal;background:#202939;
  border:1px solid #39465b;border-radius:18px;overflow:hidden;color:#fff;
}
.reservation-card .show-info {
  display:grid;grid-template-columns:clamp(72px,22vw,108px) minmax(0,1fr);
  align-items:center;padding:14px;gap:14px;
}
.reservation-card .artwork {
  display:grid;place-items:center;aspect-ratio:2/3;background:#111824;
  border-radius:10px;overflow:hidden;color:#ffbe76;font:700 26px system-ui;
}
.reservation-card .artwork img {width:100%;height:100%;object-fit:cover;min-height:0}
.reservation-card .film {font:700 18px/1.25 system-ui;margin:0 0 8px;overflow-wrap:anywhere}
.reservation-card .show-day {color:#ffc280;font:600 14px/1.45 system-ui}
.reservation-card .venue {font:400 13px/1.4 system-ui;color:#cad4e5;margin-top:6px}
.reservation-card .booking-facts {
  display:flex;justify-content:space-between;gap:12px;border-top:1px dashed #4a5870;
  margin:0 14px;padding:12px 0;font:600 15px/1.45 system-ui;
}
.reservation-card .booking-facts small {display:block;color:#b8c5da;font:500 12px system-ui;margin-bottom:3px}
.reservation-card .amount {flex-shrink:0;max-width:55%;text-align:right}
.reservation-card .open-ticket {
  display:block;width:100%;min-height:46px;border:none;border-top:1px solid #39465b;
  background:#29354a;color:#ffc280;font:600 15px system-ui;
}
.reservation-card .open-ticket:active {background:#394961}
[data-live-profile] .profile-accordion .custom-accordian {
  background:#1c2230!important;border:1px solid #364258;border-radius:14px;margin:10px 0!important;
}
[data-live-profile] .profile-accordion .custom-accordian .btn {min-height:48px;color:#f5f7fb!important}
@media(max-width:600px){
  [data-live-profile] .profile-content .row {margin-inline:0!important}
  [data-live-profile] .profile-content .row>div {min-width:0}
}
"""
private var initializedSuffix:String?=null // Each activity runs in its own process.

abstract class QfxAccount(private val slot:Int):Activity() {
    private var browser:WebView?=null
    private data class SavedCheckout(val root:View,val view:WebView,val id:String)
    private var saved:SavedCheckout?=null
    private var pageId=""
    private fun disposeView(view:WebView){
        (view.parent as? ViewGroup)?.removeView(view)
        view.destroy()
    }
    private fun isPayment(view:WebView):Boolean {
        val uri=Uri.parse(view.url ?: return false)
        return checkout(uri) || (official(uri) && uri.path?.startsWith("/payment/")==true)
    }
    // Preserve the actual POST result, cookies and web navigation state.
    private fun parkCheckout():Boolean {
        val view=browser ?: return false
        if(!isPayment(view))return false
        saved?.let { disposeView(it.view) }
        saved=SavedCheckout(view.parent.parent as View,view,pageId)
        checkoutGeneration++
        namePort?.close()
        namePort=null
        openBrowser(reservationsOnly=true)
        return true
    }
    private fun releaseCheckout(id:String) {
        val old=saved ?: return
        if(old.id!=id || !isPayment(old.view))return
        val uri=Uri.parse(old.view.url ?: return)
        if(official(uri)){
            old.view.evaluateJavascript("window.qfxReleaseHold?.() === true"){ clicked->
                if(saved!==old)return@evaluateJavascript
                if(clicked=="true")resumeCheckout(id) else closeCheckout(old)
            }
        }else closeCheckout(old)
    }
    private fun closeCheckout(old:SavedCheckout){
        if(saved!==old)return
        saved=null
        disposeView(old.view)
        if(!viewIsLocal())browser?.evaluateJavascript("window.qfxSavedId=''",null)
    }
    private fun resumeCheckout(id:String,openEpay:Boolean=false) {
        val old=saved
        if(old==null || old.id!=id || !isPayment(old.view)){
            Toast.makeText(this,"Checkout is no longer open. Check My Tickets.",Toast.LENGTH_LONG).show()
            return
        }
        checkoutGeneration++
        namePort?.close()
        namePort=null
        browser?.let { disposeView(it) }
        saved=null
        browser=old.view
        pageId=id
        setContentView(old.root)
        val uri=Uri.parse(old.view.url ?: "")
        if(epay(uri))runCatching {
            paymentNumber.load()?.let { fillNumber(old.view,checkoutGeneration,it) }
        }else if(openEpay && official(uri)){
            old.view.post {
                if(browser===old.view && official(Uri.parse(old.view.url ?: "")))
                    old.view.evaluateJavascript("window.qfxResumeEpay?.()",null)
            }
        }
    }
    private fun switchAccount(){
        parkCheckout()
        if(saved==null)finish()
        else startActivity(Intent(this,Launcher::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
    }
    private var namePort:WebMessagePort?=null
    private fun watchName(view:WebView,label:TextView) {
        view.evaluateJavascript("""
            (() => {
              if(location.origin!=='https://www.qfxcinemas.com') return false;
              window.addEventListener('message',function connect(event){
                if(event.data!=='doomed-name' || !event.ports.length) return;
                window.removeEventListener('message',connect);
                const port=event.ports[0];
                let last;
                function sync(){
                  const signedOut=document.querySelector('.login-popup,.otp-popup') ||
                    Array.from(document.querySelectorAll('button.btn-main')).some(b=>
                      /^sign in$/i.test(b.textContent.trim()) && b.getClientRects().length);
                  const heading=document.querySelector('.user-profile-page .user-name h6, .mobile-sidebar .user-name h6, .profile-box .user-name h6, .header_new .user-name h6');
                  const name=signedOut ? '' : heading?.textContent.replace(/\s+/g,' ').trim();
                  if(!signedOut && (!name || /^(guest|sign in|null|undefined)$/i.test(name))) return;
                  if(name!==last){last=name;port.postMessage(name)}
                }
                window.doomedNameObserver?.disconnect();
                let scheduled=false;
                window.doomedNameObserver=new MutationObserver(()=>{
                  if(scheduled)return;
                  scheduled=true;
                  requestAnimationFrame(()=>{scheduled=false;sync()});
                });
                window.doomedNameObserver.observe(document.body,{subtree:true,childList:true,characterData:true});
                sync();
              });
              return true;
            })()
        """) { ready ->
            if(ready!="true" || browser!==view || !official(Uri.parse(view.url ?: ""))) return@evaluateJavascript
            namePort?.close()
            val ports=view.createWebMessageChannel()
            namePort=ports[0]
            ports[0].setWebMessageCallback(object:WebMessagePort.WebMessageCallback(){
                override fun onMessage(port:WebMessagePort,message:WebMessage) {
                    if(ports[0]!==namePort) return
                    val name=message.data?.trim() ?: return
                    if(name.length>120 || name.any { it.isISOControl() }) return
                    val file=nameFile(slot)
                    if(name.isEmpty()) file.delete()
                    else if(name!=label.text) runCatching { file.writeText(name) }
                    label.text=name.ifEmpty { "Account $slot" }
                }
            })
            view.postWebMessage(WebMessage("doomed-name",arrayOf(ports[1])),Uri.parse(HOME))
        }
    }
    private val reservations by lazy { assets.open("reservations.js").bufferedReader().use { it.readText() } }
    private val paymentNumber by lazy { PaymentNumber(this,slot) }
    private var checkoutGeneration=0
    private fun epay(uri:Uri)=uri.scheme=="https" && uri.encodedAuthority==EPAY
    private fun fillNumber(view:WebView,generation:Int,username:String,attempt:Int=0,filledAt:Int=-1){
        if(generation!=checkoutGeneration || browser!==view || isFinishing ||
            !epay(Uri.parse(view.url ?: return)))return
        view.evaluateJavascript("""
            (() => {
              if(location.origin!=='https://epay.esewa.com.np')return false;
              const field=($EPAY_ID_FIELD)();
              if(!field)return 'waiting';
              if(field.value || field.dataset.qfxFilled)return 'occupied';
              const username=${org.json.JSONObject.quote(username)};
              field.dataset.qfxFilled='true';
              Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(field,username);
              field.dispatchEvent(new Event('input',{bubbles:true}));
              field.dispatchEvent(new Event('change',{bubbles:true}));
              return field.value===username;
            })()
        """){ ok->
            // Some checkout pages replace their initial form once it finishes loading.
            // Recheck briefly for a replacement, never overwrite an edit in the original.
            val firstFill=if(ok=="true" && filledAt<0)attempt else filledAt
            val limit=if(firstFill<0)60 else firstFill+5
            if(attempt<limit && checkoutGeneration==generation &&
                (ok=="\"waiting\"" || firstFill>=0))
                view.postDelayed({fillNumber(view,generation,username,attempt+1,firstFill)},500)
        }
    }
    private fun official(uri:Uri)=uri.scheme=="https" && uri.encodedAuthority=="www.qfxcinemas.com"
    private fun checkout(uri:Uri)=checkoutHost(uri.scheme,uri.encodedAuthority)
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun viewIsLocal()=browser?.url==HOME+"app-holds"
    private fun back() {
        if(parkCheckout())return
        if(viewIsLocal()){browser?.loadUrl(CATALOG);return}
        val view=browser
        if(view==null || !view.canGoBack() || view.url==HOME || view.url==CATALOG) { switchAccount();return }
        // Going back through an empty food step would send the user straight to checkout again.
        val history=view.copyBackForwardList()
        var target=history.currentIndex-1
        while(target>0) {
            val uri=Uri.parse(history.getItemAtIndex(target).url)
            if(!official(uri) || uri.path?.startsWith("/fnb/")!=true) break
            target--
        }
        view.goBackOrForward(target-history.currentIndex)
    }
    @Deprecated("Legacy Android back handling")
    override fun onBackPressed()=back()

    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        if(Build.VERSION.SDK_INT<28) { finish();return }
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if(Build.VERSION.SDK_INT>=33) onBackInvokedDispatcher.registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
        openBrowser()
    }
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private fun openBrowser(reservationsOnly:Boolean=false){
        val id=java.util.UUID.randomUUID().toString()
        pageId=id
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
        bar.addView(control("Switch"){switchAccount()})
        bar.addView(doomedLogo().apply {
            contentDescription="Now Showing"
            setOnClickListener { if(!parkCheckout())browser?.loadUrl(CATALOG) }
        },LinearLayout.LayoutParams(0,dp(50),1f))
        val reload=control("Reload"){browser?.reload()}
        reload.setOnClickListener {
            if(viewIsLocal())browser?.evaluateJavascript("window.dispatchEvent(new Event('pageshow'))",null)
            else browser?.reload()
        }
        bar.addView(reload)
        val help=control("Show links"){}.apply {
            visibility=View.GONE
            setOnClickListener {
                val view=browser ?: return@setOnClickListener
                if(!epay(Uri.parse(view.url ?: "")))return@setOnClickListener
                view.evaluateJavascript("location.origin==='https://epay.esewa.com.np' && document.documentElement.toggleAttribute('data-show-help')"){
                    text=if(it=="true") "Hide links" else "Show links"
                }
            }
        }
        bar.addView(help)
        val numberButton=control("Save eSewa ID"){}
        numberButton.setOnClickListener {
            val view=browser ?: return@setOnClickListener
            if(!epay(Uri.parse(view.url ?: "")))return@setOnClickListener
            val page=checkoutGeneration
            paymentNumber.configure { number->
                if(page==checkoutGeneration){
                    checkoutGeneration++
                    numberButton.text=if(number==null) "Save eSewa ID" else "Change eSewa ID"
                    if(number!=null)fillNumber(view,checkoutGeneration,number)
                }
            }
        }
        numberButton.visibility=View.GONE
        root.addView(numberButton,-1,dp(44))
        val label=TextView(this).apply {
            text=accountLabel(slot)
            gravity=Gravity.CENTER
            setTextColor(0xffb3bccf.toInt())
            textSize=13f
            setPadding(0,0,0,dp(6))
        }
        root.addView(label,-1,-2)
        val message=TextView(this).apply {
            text="Loading QFX…"
            gravity=Gravity.CENTER
            setPadding(dp(10),dp(8),dp(10),dp(8))
            setTextColor(Color.WHITE)
        }
        // Keep QFX usable while posters and third-party resources load.
        val content=FrameLayout(this)
        root.addView(content,LinearLayout.LayoutParams(-1,0,1f))
        message.setBackgroundColor(0xff0e1119.toInt())
        message.isClickable=true
        content.addView(message,-1,-1)
        val suffix=accountSuffix(slot,intent.getIntExtra("generation",0))
        val startup=getSharedPreferences("startup_"+suffix,MODE_PRIVATE)
        val view=try {
            if(initializedSuffix==null) {
                WebView.setDataDirectorySuffix(suffix)
                initializedSuffix=suffix
            }
            check(initializedSuffix==suffix)
            WebView(this)
        } catch(e:RuntimeException) {
            message.text="Cannot open an isolated session. Update Android System WebView and reopen the app."
            return
        }
        browser=view
        message.visibility=View.GONE
        val progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal)
        progress.isIndeterminate=false
        content.addView(progress,FrameLayout.LayoutParams(-1,dp(3),Gravity.TOP))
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
        view.webChromeClient=object:WebChromeClient(){
            override fun onProgressChanged(v:WebView,value:Int){
                progress.progress=value
                progress.visibility=if(value>=100)View.GONE else View.VISIBLE
            }
        }
        view.webViewClient=object:WebViewClient() {
            private var failed=false
            private var navigation=0
            private var prepared=-1
            private fun probePage(v:WebView,current:Int,url:String,attempt:Int=0){
                if(current!=navigation || failed || v!==browser || prepared==current)return
                val path=org.json.JSONObject.quote(Uri.parse(url).encodedPath)
                v.evaluateJavascript("location.origin==='https://www.qfxcinemas.com' && location.pathname===$path && document.readyState!=='loading' && !!document.body?.childElementCount"){ ready->
                    if(current!=navigation || failed || v!==browser || prepared==current)return@evaluateJavascript
                    if(ready=="true" && official(Uri.parse(v.url ?: ""))){
                        onPageFinished(v,url)
                    }else if(attempt<16){
                        v.postDelayed({probePage(v,current,url,attempt+1)},if(attempt<5)300L else 1000L)
                    }
                }
            }
            private fun rememberCheckout(uri:Uri){
                if(checkout(uri) || (official(uri) && uri.path?.startsWith("/payment/")==true))
                    startup.edit().putLong("checkout",System.currentTimeMillis()).apply()
            }
            override fun doUpdateVisitedHistory(v:WebView,url:String,isReload:Boolean){
                // QFX can transition to checkout with history.pushState.
                rememberCheckout(Uri.parse(url))
            }
            override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest):Boolean {
                if(r.isForMainFrame && r.url.scheme in listOf("qfx-resume","qfx-release")){
                    if(v===browser && r.hasGesture() && official(Uri.parse(v.url ?: "")))
                        v.post {
                            if(browser!==v)return@post
                            val token=r.url.host ?: return@post
                            if(r.url.scheme=="qfx-release")releaseCheckout(token) else resumeCheckout(token,openEpay=true)
                        }
                    return true
                }
                if(!r.isForMainFrame || official(r.url) || checkout(r.url)) return false
                Toast.makeText(this@QfxAccount,"This destination is unsupported. Use QFX or eSewa checkout.",Toast.LENGTH_SHORT).show()
                return true
            }
            override fun onPageStarted(v:WebView,url:String,icon:android.graphics.Bitmap?) {
                val current=++navigation
                if(v===browser){
                    checkoutGeneration++
                    namePort?.close()
                    namePort=null
                }
                numberButton.visibility=View.GONE
                help.visibility=View.GONE
                reload.visibility=View.VISIBLE
                failed=false
                v.visibility=View.VISIBLE
                // WebView skips shouldOverrideUrlLoading for form POSTs such as ePay.
                val uri=Uri.parse(url)
                rememberCheckout(uri)
                val payment=checkout(uri)
                reload.isEnabled=official(uri)
                reload.alpha=if(reload.isEnabled) 1f else 0.4f
                label.text=if(payment) uri.encodedAuthority else accountLabel(slot)
                if(!official(uri) && !payment) {
                    failed=true
                    v.stopLoading()
                    v.visibility=View.GONE
                }
                message.visibility=if(failed || payment)View.VISIBLE else View.GONE
                message.text=when {
                    failed -> "Unsupported page. Tap the QFX logo to return."
                    uri.encodedAuthority==EPAY -> "Opening eSewa checkout…"
                    else -> "Loading QFX…"
                }
                if(official(uri) && url!=HOME+"app-holds"){
                    v.postDelayed({probePage(v,current,url)},350)
                }
            }
            override fun onPageCommitVisible(v:WebView,url:String){
                // The previous page is gone. Don't wait for every poster to finish.
                val current=navigation
                if(failed)return
                if(checkout(Uri.parse(url)) && checkout(Uri.parse(v.url ?: return))){
                    message.visibility=View.GONE
                    return
                }
                if(!official(Uri.parse(url)) || !official(Uri.parse(v.url ?: return)))return
                message.visibility=View.GONE
                v.visibility=View.VISIBLE
                if(prepared==current || v.url==HOME+"app-holds")return
                v.evaluateJavascript("!!(document.head && document.body)"){ ready->
                    if(ready=="true" && navigation==current && prepared!=current && !failed)
                        onPageFinished(v,url)
                }
            }
            override fun onReceivedError(v:WebView,r:WebResourceRequest,e:WebResourceError) {
                if(!r.isForMainFrame) return
                failed=true
                message.visibility=View.VISIBLE
                message.text=if(checkout(r.url)) "Checkout interrupted. Check your QFX booking and eSewa history before retrying."
                    else "Could not load QFX. Check your connection and tap Reload."
            }
            override fun onPageFinished(v:WebView,url:String) {
                if(failed) return
                if(v.url==HOME+"app-holds"){
                    message.visibility=View.GONE
                    v.visibility=View.VISIBLE
                    return
                }
                val uri=Uri.parse(v.url ?: return)
                if(uri.encodedAuthority!=Uri.parse(url).encodedAuthority) return
                if(checkout(uri)) {
                    // Keep the merchant's form submission and return in the same session.
                    // Never inject theme, profile or booking scripts into checkout pages.
                    if(epay(uri)){
                        v.importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_YES
                        reload.visibility=View.GONE
                        help.text="Show links"
                        help.visibility=View.VISIBLE
                        numberButton.visibility=View.VISIBLE
                        v.evaluateJavascript(EPAY_LINKS,null)
                        val generation=if(v===browser)++checkoutGeneration else -1
                        runCatching { paymentNumber.load() }.onSuccess { number->
                            numberButton.text=if(number==null) "Save eSewa ID" else "Change eSewa ID"
                            if(number!=null)fillNumber(v,generation,number)
                        }.onFailure {
                            Toast.makeText(this@QfxAccount,"Please save your eSewa number again.",Toast.LENGTH_SHORT).show()
                        }
                    }
                    message.visibility=View.GONE
                    v.visibility=View.VISIBLE
                    return
                }
                if(!official(uri)) return
                if(prepared==navigation)return
                val current=navigation
                prepared=current
                message.visibility=View.GONE
                v.visibility=View.VISIBLE
                watchName(v,label)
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
                        // Keep QFX's screen graphic directly above the seats.
                        const screen=wrap.parentElement?.querySelector(':scope > .seat_plan_screen');
                        (screen || wrap).before(tools);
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
                      let skippedFoodPath='';
                      function skipFood(){
                        document.querySelectorAll('span.bor_new1').forEach(step=>{
                          step.toggleAttribute('data-doomed-food-step',step.textContent.trim()==='Food & Beverages');
                        });
                        if(!location.pathname.startsWith('/fnb/')){
                          skippedFoodPath='';
                          return;
                        }
                        if(skippedFoodPath===location.pathname || document.querySelector('.fnb-item-details,.modal.show'))return;
                        if(Array.from(document.querySelectorAll('.fnb-order-details button.btn-main-new,button.btn-main.footer'))
                          .some(b=>/^(proceed|pay now)$/i.test(b.textContent.trim())))return;
                        const skip=Array.from(document.querySelectorAll(
                          '.food button.check_out_mob,.food button.check_out,.fnb-order-details button.btn-main-new,button.btn-main.footer'
                        )).find(b=>!b.disabled && b.getClientRects().length &&
                          /^skip(?: to checkout\s*\?)?$/i.test(b.textContent.trim()));
                        if(!skip)return;
                        skippedFoodPath=location.pathname;
                        const menu=skip.closest('.mob_fnb_over_flow,.new_fnb_grid');
                        skip.click();
                        // Restore QFX controls if the transition stalls or fails.
                        if(menu?.isConnected && !menu.querySelector('.error,[role=alert]')){
                          menu.setAttribute('data-doomed-skipping','');
                          setTimeout(()=>menu.removeAttribute('data-doomed-skipping'),3500);
                        }
                      }
                      const initializedTerms=new WeakSet();
                      function updateBookingPopup(){
                        document.querySelectorAll('.checkbox-container > input#termsCheckbox[type=checkbox]').forEach(input=>{
                          const row=input.parentElement, note=row.previousElementSibling;
                          if(!note?.matches('article') || !row.querySelector('label[for="termsCheckbox"] a[href="/tnc"]'))return;
                          const lines=note.querySelectorAll(':scope > .booking_sessions');
                          const standard=lines.length===2 && note.children.length===2 &&
                            lines[0].textContent.trim().startsWith('PLEASE NOTE: Transactions are confirmed only if you receive a QR code with ticket details.') &&
                            lines[1].textContent.includes('QR code') &&
                            !note.querySelector('button,input,a,[role=alert],.error');
                          note.toggleAttribute('data-doomed-qr-note',standard);
                          if(!standard || input.disabled || initializedTerms.has(input))return;
                          initializedTerms.add(input);
                          // Use the site's change handler. Confirm stays under the user's control.
                          if(!input.checked)input.click();
                        });
                      }
                      function updateProfileFields(form){
                        const missing=value=>/^(?:[-–—]+|n\/?a|null|undefined|invalid date|not (?:set|provided|available|specified)|0000-00-00)?$/i.test(value.trim());
                        const settings=form.closest('.user-settings');
                        form.parentElement.setAttribute('inert','');
                        let details=settings.querySelector(':scope > .profile-details');
                        if(!details){
                          details=document.createElement('dl');
                          details.className='profile-details';
                          settings.appendChild(details);
                        }
                        const values=[];
                        for(const row of form.querySelectorAll(':scope > div')){
                          const label=row.querySelector('label')?.textContent.trim();
                          const field=row.querySelector('input.form-control:not(.w-25):not([type=hidden]):not([type=password]),select.form-control,textarea.form-control');
                          if(!label || !field || missing(field.value))continue;
                          let value=field.tagName==='SELECT'?field.selectedOptions[0]?.textContent.trim():field.value.trim();
                          if(!value || missing(value))continue;
                          const code=row.querySelector('input.w-25')?.value.trim();
                          if(code && !missing(code))value=(code.startsWith('+')?code:'+'+code)+' '+value;
                          values.push([label,value]);
                        }
                        // Leave the original QFX form intact as its data arrives.
                        if(details.children.length===values.length && values.every(([label,value],i)=>
                          details.children[i].firstChild.textContent===label &&
                          details.children[i].lastChild.textContent===value))return;
                        details.replaceChildren(...values.map(([label,value])=>{
                          const pair=document.createElement('div');
                          const key=document.createElement('dt'),text=document.createElement('dd');
                          key.textContent=label;text.textContent=value;
                          pair.append(key,text);
                          return pair;
                        }));
                      }
                      let profileTimer;
                      function refreshProfile(){
                        const forms=document.querySelectorAll('[data-live-profile] .user-settings .content > .custom-form');
                        forms.forEach(updateProfileFields);
                        // QFX populates form values asynchronously, sometimes without changing the DOM.
                        if(forms.length && !profileTimer)profileTimer=setInterval(refreshProfile,500);
                        if(!forms.length && profileTimer){clearInterval(profileTimer);profileTimer=null}
                      }
                      const handoffKey='doomed.seatsToEpay';
                      let handoff, handoffTimer, openingEpay=false;
                      function stopHandoff(){
                        clearInterval(handoffTimer);
                        handoff=null;
                        sessionStorage.removeItem(handoffKey);
                      }
                      function handoffStep(){
                        if(!handoff)return;
                        const path=location.pathname;
                        if(Date.now()>handoff.until)return stopHandoff();
                        if(document.hidden){
                          if(handoff.resuming)return;
                          return stopHandoff();
                        }
                        if(handoff.resuming && !window.qfxActiveHold?.())return stopHandoff();
                        if(!handoff.payment){
                          if(path===handoff.start || path.startsWith('/fnb/'))return;
                          sessionStorage.removeItem(handoffKey);
                          if(!/^\/payment\/[^/]+\/[^/]+\/?$/.test(path))return stopHandoff();
                          handoff.payment=path;
                        }
                        if(path!==handoff.payment)return stopHandoff();
                        updateCheckout();
                        const visible=e=>e.getClientRects().length && getComputedStyle(e).visibility==='visible';
                        if(Array.from(document.querySelectorAll('.error,[role=alert],.Toastify__toast--error'))
                          .some(e=>visible(e) && e.textContent.trim()))return stopHandoff();
                        if(document.querySelector('.modal.show,.collapsing'))return;
                        if(Array.from(document.querySelectorAll('.g-recaptcha,iframe[src*="recaptcha"],input[autocomplete="one-time-code"],.otp-popup,.remove-code'))
                          .some(visible))return stopHandoff();
                        const details=document.querySelector('.card[data-details-ready] .collapse.show form.booking_accordion_step');
                        if(details){
                          const button=details.querySelector('button.payment-submit-btn[type=submit]');
                          if(handoff.confirmed || !button || !visible(button) || button.disabled ||
                             button.textContent.trim().toLowerCase()!=='confirm' || !details.checkValidity())return;
                          handoff.confirmed=true;
                          button.click();
                          return;
                        }
                        if(document.querySelector('.card:has(.current-user-details-card-header) .collapse.show'))return;
                        const buttons=Array.from(document.querySelectorAll(
                          '.card[data-payment-open] .collapse.show .payment-methods > button[data-epay-action]'
                        )).filter(visible);
                        if(buttons.length!==1)return;
                        const pay=buttons[0];
                        if(openingEpay || pay.disabled || pay.matches('.loader-text,.loader,.inactive,[aria-disabled=true]') ||
                            !pay.querySelector('img[src*="esewa" i],img[alt="esewa" i]'))return;
                        stopHandoff();
                        pay.click();
                      }
                      function beginHandoff(value){
                        handoff=value;
                        clearInterval(handoffTimer);
                        handoffTimer=setInterval(handoffStep,200);
                      }
                      window.qfxResumeEpay=()=>{
                        if(openingEpay || !window.qfxActiveHold?.() ||
                           document.querySelector('.payment-success,[data-epay-action].loader-text'))return;
                        beginHandoff({payment:location.pathname,resuming:true,until:Date.now()+12000,
                          confirmed:handoff?.confirmed});
                      };
                      document.addEventListener('click',event=>{
                        if(event.target.closest('button[data-epay-action]')){
                          openingEpay=true;
                          setTimeout(()=>{openingEpay=false},12000);
                        }
                        if(!event.isTrusted)return;
                        const button=event.target.closest('button.btn_pop_spacing');
                        if(handoff)stopHandoff();
                        if(!button || button.disabled || button.matches('.inactive,.loader-text') ||
                           button.textContent.trim().toLowerCase()!=='confirm' ||
                           !button.parentElement.querySelector('.checkbox-container > input#termsCheckbox:checked'))return;
                        const value={start:location.pathname,until:Date.now()+90000};
                        sessionStorage.setItem(handoffKey,JSON.stringify(value));
                        beginHandoff(value);
                      },true);
                      window.addEventListener('pagehide',()=>{
                        clearInterval(handoffTimer);
                        handoff=null;
                      });
                      let pending;
                      try { pending=JSON.parse(sessionStorage.getItem(handoffKey)) } catch {}
                      if(pending){
                        const navigation=performance.getEntriesByType('navigation')[0];
                        if(navigation?.type==='navigate' && /^\/(fnb|payment)\//.test(location.pathname) &&
                            pending.until>Date.now())beginHandoff(pending);
                        else stopHandoff();
                      }
                      function updateCheckout(){
                        if(!location.pathname.startsWith('/payment/'))return;
                        let paymentOpen=false;
                        document.querySelectorAll('.payment-methods').forEach(group=>{
                          const pay=Array.from(group.querySelectorAll(':scope > button')).find(button=>
                            button.querySelector('img[src*="esewa" i],img[alt="esewa" i]'));
                          const available=!!pay && (!pay.disabled || pay.classList.contains('loader-text'));
                          group.toggleAttribute('data-epay-only',available);
                          group.querySelectorAll(':scope > button').forEach(button=>{
                            button.toggleAttribute('data-epay-action',available && button===pay);
                          });
                          const heading=group.previousElementSibling;
                          if(heading?.matches('p'))heading.toggleAttribute('data-partner-heading',
                            available && /^payment partners\s*:?$/i.test(heading.textContent.trim()));
                          const card=group.closest('.card');
                          if(!card)return;
                          const open=!!group.closest('.collapse.show') && !!group.getClientRects().length;
                          paymentOpen=paymentOpen || open;
                          card.toggleAttribute('data-payment-open',available && open);
                        });
                        document.querySelectorAll('.current-user-details-card-header').forEach(heading=>{
                          const card=heading.closest('.card');
                          if(!card)return;
                          const form=card.querySelector('form.booking_accordion_step');
                          const errors=Array.from(card.querySelectorAll('.error,[role=alert]')).some(e=>e.textContent.trim());
                          const active=!!card.querySelector('.collapse.show,.collapsing');
                          card.toggleAttribute('data-details-done',paymentOpen && !active && !errors);
                          const mail=form?.querySelector('input[type=email]');
                          const phone=form?.querySelector('input[type=number],input[type=tel]');
                          const confirm=form?.querySelector('button.payment-submit-btn[type=submit]');
                          const ready=active && !errors && !/guest/i.test(heading.textContent) &&
                            mail?.value.trim() && mail.validity.valid && phone?.value.trim().length>=7 &&
                            phone.validity.valid && confirm && !confirm.disabled &&
                            !form.querySelector('input:invalid,input[type=text],input[type=password],input[type=checkbox],iframe,.g-recaptcha,[aria-invalid=true]');
                          card.toggleAttribute('data-details-ready',!!ready);
                        });
                      }
                      function updatePage(){
                        updateCheckout();
                        skipFood();
                        updateBookingPopup();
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
                          if(page>=0)header.querySelectorAll('.list-inline .list-inline-item').forEach(item=>{
                            const label=item.textContent.trim().toLowerCase();
                            item.toggleAttribute('data-home-tab',label==='home');
                            item.toggleAttribute('data-current-tab',label===(page===2?'coming soon':'now showing'));
                          });
                          const holds='#my-reservations';
                          const list=header.querySelector('.list-inline');
                          if(list && page>=0 && !searching && !list.querySelector('[data-reservations]')){
                            const item=document.createElement('li');
                            item.className='list-inline-item';
                            item.setAttribute('data-reservations','');
                            const link=document.createElement('a');
                            link.className='new_header_link';
                            link.href=holds;link.textContent='My Reservations';
                            item.appendChild(link);list.appendChild(item);
                          }else if(page<0 || searching)list?.querySelector('[data-reservations]')?.remove();
                          // On Coming Soon the site replaces its tabs with a back arrow.
                          const extra=header.querySelector('.doomed-tabs');
                          if(page===2 && !searching && !header.querySelector('.new_header_link')){
                            if(!extra){
                              const tabs=document.createElement('nav');
                              tabs.className='doomed-tabs';
                              tabs.setAttribute('aria-label','Movies');
                              for(const [label,path] of [['Now Showing','/now-showing'],['Coming Soon','/upcoming'],['My Reservations',holds]]){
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
                        const profilePage=/^\/(guest-)?user-profile\/?$/.test(location.pathname);
                        document.body.toggleAttribute('data-profile-view',profilePage);
                        document.querySelectorAll('.user-profile-page').forEach(e=>{
                          const live=profilePage && !e.closest('.mobile-sidebar,header,nav,.navbar,.modal');
                          e.toggleAttribute('data-live-profile',live);
                          if(!live)return;
                          if(!e.querySelector(':scope > .profile-top')){
                            const top=document.createElement('div');
                            top.className='profile-top';
                            const title=document.createElement('h1'),home=document.createElement('a');
                            title.textContent='My Profile';
                            home.textContent='\u2190 Back to Home';
                            home.href='/now-showing';
                            top.append(title,home);e.prepend(top);
                          }
                          e.querySelectorAll('.profile-content .nav-pills .nav-item').forEach(item=>{
                            const label=(item.querySelector('.text')||item).textContent.trim().replace(/\s+/g,' ');
                            item.toggleAttribute('data-hidden-profile-tab',/^(My Loyalty|Link Connect IPS Account)$/i.test(label));
                          });
                        });
                        refreshProfile();
                      }
                      updatePage();
                      let pageQueued=false;
                      new MutationObserver(()=>{
                        if(pageQueued)return;
                        pageQueued=true;
                        requestAnimationFrame(()=>{pageQueued=false;updatePage()});
                      }).observe(document.body,{subtree:true,childList:true});
                      new MutationObserver(updateCheckout).observe(document.body,{
                        subtree:true,attributes:true,attributeFilter:['class','disabled','value','src','aria-invalid']
                      });
                      return true;
                    })()
                """) { applied ->
                    if(navigation!=current || (browser!==v && saved?.view!==v) || !official(Uri.parse(v.url ?: "")) || failed) return@evaluateJavascript
                    v.evaluateJavascript("window.qfxPageId='$id';window.qfxSavedId='${saved?.id.orEmpty()}';"+reservations,null)
                    // Keep the official page usable even if its styling policy changes.
                    message.visibility=View.GONE
                    v.visibility=View.VISIBLE
                    if(applied!="true") Toast.makeText(this@QfxAccount,"Using QFX website colors",Toast.LENGTH_SHORT).show()
                    if(intent.getBooleanExtra("newSlot",false) && (v.url==HOME || v.url==CATALOG)) {
                        intent.removeExtra("newSlot")
                        v.evaluateJavascript("""
                            (() => {
                              if(location.origin!=='https://www.qfxcinemas.com')return;
                              const timer=setInterval(()=>{
                                if(!['/','/now-showing'].includes(location.pathname) || document.querySelector('.login-popup,.otp-popup')){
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
        content.addView(view,0,FrameLayout.LayoutParams(-1,-1))
        // Only a recent checkout can have an unexpired local hold. The actual
        // expiry remains in QFX storage, isolated by account and generation.
        val recent=System.currentTimeMillis()-startup.getLong("checkout",0L) in 0L..600_000L
        if(reservationsOnly || (recent && !intent.getBooleanExtra("newSlot",false))){
            // Read this account's local holds immediately, without starting the QFX catalog.
            view.loadDataWithBaseURL(HOME+"app-holds",
                """<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
                   <style>$ACCOUNT_CSS</style>
                   <body style="background:#0e1119;color:white">
                   <a href="/now-showing" style="color:#ffad54">Return to Now Showing</a>
                   <script>window.qfxLocal=true;window.qfxPageId='$id';window.qfxSavedId='${saved?.id.orEmpty()}';
                   $reservations
                   </script></body>""",
                "text/html","UTF-8",null)
        }else view.loadUrl(CATALOG)
    }
    override fun onStop() {
        super.onStop()
        if(browser!=null)CookieManager.getInstance().flush()
    }
    override fun onDestroy() {
        namePort?.close()
        namePort=null
        saved?.let { disposeView(it.view) }
        saved=null
        browser?.let { disposeView(it) }
        browser=null
        super.onDestroy()
    }
}
