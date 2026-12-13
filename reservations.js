(() => {
  'use strict';
  if (location.origin !== 'https://www.qfxcinemas.com' || window !== window.top || window.qfxReservations) return;
  const text = node => node?.textContent.trim().replace(/\s+/g, ' ') || '';
  const element = (tag, name, value) => {
    const node = document.createElement(tag);
    node.className = name;
    if (value) node.textContent = value;
    return node;
  };
  const weekday = new Intl.DateTimeFormat('en-US', {weekday:'long', timeZone:'UTC'});
  function showDay(value) {
    const named=value.match(/^([a-z]+) (\d{1,2}), (\d{4})$/i);
    if (named) value=named[2]+' '+named[1]+' '+named[3];
    const match = value.match(/^(\d{1,2})[ /.-]([a-z]+|\d{1,2})[ /.-](\d{4})$/i);
    const iso = value.match(/^(\d{4})-(\d\d)-(\d\d)$/);
    if (!match && !iso) return value;
    const [,d,m,y] = match || ['',iso[3],iso[2],iso[1]];
    const month = Number(m) || 'jan feb mar apr may jun jul aug sep oct nov dec'.split(' ').indexOf(m.slice(0,3).toLowerCase())+1;
    const date = new Date(Date.UTC(+y,month-1,+d));
    if (month<1 || month>12 || date.getUTCDate()!==+d) return value;
    return weekday.format(date)+', '+value;
  }

  let current = null;
  function dispose() {
    if (!current) return;
    current.observer.disconnect();
    current.cancel?.();
    current.list.remove();
    current = null;
  }

  // Only open the same ticket control that QFX offers for this exact history row.
  // No account identifiers, QR data or transaction records are persisted.
  function readTicket(state, item) {
    return new Promise(resolve => {
      const frame = document.createElement('iframe');
      frame.setAttribute('aria-hidden','true');
      frame.tabIndex = -1;
      frame.style.cssText='position:fixed;left:-1500px;top:0;width:390px;height:780px;visibility:hidden;pointer-events:none';
      frame.src = location.pathname+'?transactions=Y';
      let chosen=false, opened=false;
      function finish(result) {
        clearInterval(timer);
        frame.remove();
        state.cancel=null;
        resolve(result);
      }
      const deadline=Date.now()+18000;
      const timer=setInterval(()=>{
        if (current!==state || !item.row.isConnected || Date.now()>deadline) return finish(null);
        const doc=frame.contentDocument;
        if (!doc || doc.location.origin!==location.origin) return;
        if (!opened) {
          const tab=Array.from(doc.querySelectorAll('.user-history-filters')).find(f=>text(f)===state.filter);
          if (!tab) return;
          if (!tab.classList.contains('user-history-filters-selected')) {
            if (!chosen) {chosen=true;tab.click()}
            return;
          }
          const row=Array.from(doc.querySelectorAll('table.user-history-table tbody tr')).find(r=>
            text(r.cells[4])===item.id && text(r.cells[1])===item.title && text(r.cells[3])===item.date &&
            text(r.cells[0])===text(item.row.cells[0]) && text(r.cells[2])===text(item.row.cells[2]));
          const button=row?.querySelector('.user-history-ticket-btn');
          if (!button || button.disabled) return;
          opened=true;
          button.click();
          return;
        }
        if (!doc.location.pathname.startsWith('/final-ticket/') ||
            doc.location.pathname.split('/')[2]!==encodeURIComponent(item.id)) return;
        const ticket=doc.querySelector('.ticket-content.payment_details_new');
        if (!ticket || !text(ticket.querySelector('.movie_info_title'))) return;
        const seats=Array.from(doc.querySelectorAll('.comma-separated.content')).find(e=>
          /^selected seats\s*:?$/i.test(text(e.previousElementSibling)));
        const labels=Array.from(seats?.querySelectorAll('span')||[],text).filter(Boolean);
        const image=ticket.querySelector('img.final_image,img.movie-img');
        finish({seats:labels.join(', ') || text(seats), poster:image?.currentSrc || image?.src});
      },250);
      state.cancel=()=>finish(null);
      document.body.appendChild(frame);
    });
  }

  async function populate(state) {
    if (state.busy) return;
    state.busy=true;
    while (state===current) {
      const item=state.items.find(i=>i.visible && !i.started);
      if (!item) break;
      item.started=true;
      const info=await readTicket(state,item);
      if (state!==current || !item.row.isConnected) break;
      item.seatValue.textContent=info?.seats || 'See ticket';
      if (info?.poster && info.poster.startsWith('https://')) {
        const image=element('img','');
        image.alt='';
        image.onload=()=>item.art.replaceChildren(image);
        image.src=info.poster;
      }
    }
    state.busy=false;
  }

  function makeCard(row,filter) {
    const [venue,title,time,date,id,,paid]=Array.from(row.cells,text);
    const button=row.querySelector('.user-history-ticket-btn');
    const card=element('article','reservation-card');
    const top=element('div','show-info');
    const art=element('div','artwork',title.slice(0,1));
    const info=element('div','');
    info.append(element('h2','film',title),element('div','show-day',[showDay(date),time].filter(Boolean).join(' · ')),element('div','venue',venue));
    if (id) info.appendChild(element('div','venue','Booking ID '+id));
    top.append(art,info);
    const facts=element('div','booking-facts');
    const seats=element('div','');
    const seatValue=element('span','',button && id?'Loading…':'Unavailable');
    seats.append(element('small','','Seats'),seatValue);
    const amount=element('div','amount');
    const price=/^[\d,.]+$/.test(paid)?'NPR '+paid:paid;
    amount.append(element('small','',filter==='Refunded'?'Originally paid':'Paid'),element('span','',price || '—'));
    facts.append(seats,amount);
    card.append(top,facts);
    if (button) {
      const link=element('button','open-ticket','View ticket  →');
      link.type='button';
      link.onclick=()=>{if(row.isConnected && text(row.cells[4])===id)button.click()};
      card.appendChild(link);
    }
    return {card,art,seatValue,row,id,title,date,started:!button || !id};
  }

  // Storage is isolated by Android account slot. Only a running QFX timer
  // establishes a hold. Clicking a seat or opening a popup is not sufficient.
  const holdsKey='doomed.holds.v1',draftKey='doomed.seatDraft',lastKey='doomed.checkout';
  const payment=/^\/payment\/[a-zA-Z0-9_-]+\/[a-zA-Z0-9_-]+\/?$/;
  function safePoster(src){
    try {
      const u=new URL(src);
      return u.protocol==='https:' && /(^|\.)qfxcinemas\.com$/i.test(u.hostname)?u.href:'';
    }catch{return ''}
  }
  function save(items){
    const next=JSON.stringify(items);
    if(!items.length)localStorage.removeItem(holdsKey);
    else if(localStorage.getItem(holdsKey)!==next)localStorage.setItem(holdsKey,next);
  }
  function holds(){
    const now=Date.now();
    let data;
    try{data=JSON.parse(localStorage.getItem(holdsKey))}catch{}
    if(!Array.isArray(data))return [];
    const list=data.filter(h=>h && payment.test(h.path) && h.until>now && h.until<=now+600000);
    if(data.length!==list.length)save(list);
    return list;
  }
  // After process loss, let QFX validate the existing hold before handing off.
  // Only the original QFX path is retained. Never replay a payment POST.
  if(window.qfxLocal && !window.qfxSavedId && !holds().some(h=>!h.releasing)){
    location.replace('/now-showing');
    return;
  }
  const recoveryKey='doomed.reopen';
  let recovery;
  try{recovery=JSON.parse(sessionStorage.getItem(recoveryKey))}catch{}
  sessionStorage.removeItem(recoveryKey);
  if(!recovery || recovery.path!==location.pathname || !payment.test(location.pathname) ||
     performance.getEntriesByType('navigation')[0]?.type!=='navigate')recovery=null;
  function selectedSeats(){
    const labels=Array.from(document.querySelectorAll('h2,h3,h4,h5,h6,.card-header,.booking_para,.comma-separated.content'))
      .filter(n=>/selected seats/i.test(text(n)) || (n.matches('.comma-separated.content') &&
        /selected seats/i.test(text(n.previousElementSibling))));
    for(const label of labels){
      const value=label.querySelector('h6.text-success') || label.parentElement.querySelector('h6.text-success') ||
        (label.matches('.comma-separated.content') ? label : null);
      const raw=text(value) || text(label).split(/selected seats\s*:?\s*/i)[1] || '';
      const names=raw.replace(/\s*\(\d+\)\s*$/,'').split(/[,:\s]+/).filter(s=>/^[A-Z]{1,4}-?\d{1,3}[A-Z]?$/i.test(s));
      if(names.length)return [...new Set(names)].join(', ');
    }
    return '';
  }
  let lastSeats='';
  document.addEventListener('click',event=>{
    const b=event.target.closest('button.btn_pop_spacing');
    if(!event.isTrusted || !b || b.matches(':disabled,.inactive,.loader-text') ||
      !/^confirm$/i.test(text(b)) || !b.parentElement.querySelector('#termsCheckbox:checked'))return;
    const box=b.closest('.modal') || b.parentElement;
    sessionStorage.setItem(draftKey,JSON.stringify({at:Date.now(),seats:selectedSeats()||lastSeats,
      price:text(box.querySelector('.seat-picker-row.total>div:nth-child(2) p')),
      title:text(document.querySelector('.booking_flow_container .movie_info_title')),
      poster:safePoster(document.querySelector('.booking_flow_container .movie-img img')?.src)}));
  },true);

  let observedPath='',observedUntil=0,lastSeconds;
  function recordHold(path){
    const clocks=Array.from(document.querySelectorAll('.userDetailsAccordian p,.inner_pages_header .time p,.fs-14 p'))
      .filter(p=>/^Time Remaining\s*:/i.test(text(p)));
    const clock=clocks.find(p=>p.getClientRects().length && getComputedStyle(p).visibility==='visible') || clocks[0];
    const match=text(clock).match(/Time Remaining\s*:\s*(\d{1,2}):([0-5]\d)/i);
    if(!match)return;
    const seconds=Number(match[1])*60+Number(match[2]);
    if(!seconds || seconds>600){
      if(!seconds && observedPath===path)clearCheckout(path);
      return;
    }
    if(path===observedPath && !observedUntil)return;
    const summary=document.querySelector('.payment_details_new.movie_info_wrapper');
    const lines=Array.from(summary?.querySelectorAll('.booking_para')||[],text);
    const price=text(document.querySelector('.movie-bottom-checkout .chek_text:last-child')) ||
      text(summary?.querySelector('.payment_details_total h4'));
    const data=holds();
    const old=data.find(h=>h.path===path);
    if(old?.releasing && !sessionStorage.getItem(draftKey))return;
    const recovering=recovery?.path===path;
    if(recovering){
      if(!old || old.releasing || old.until!==recovery.until || old.until<=Date.now())return;
      const currentTitle=text(summary?.querySelector('.movie_info_title'));
      const venue=lines.slice(1).filter(Boolean).join(' · ');
      const currentSeats=selectedSeats();
      if(!old.title || currentTitle!==old.title || !old.date || lines[0]!==old.date ||
        (old.venue && venue!==old.venue) || !old.price || price!==old.price ||
        (currentSeats && old.seats && currentSeats!==old.seats) ||
        Date.now()+seconds*1000>old.until+3000)return;
    }
    let draft;
    try{draft=JSON.parse(sessionStorage.getItem(draftKey))}catch{}
    const selected=draft && Date.now()-draft.at<120000 ? draft : {};
    const title=text(summary?.querySelector('.movie_info_title')) || old?.title || selected.title;
    const seats=selected.seats || old?.seats || selectedSeats();
    if(!title && !seats)return;
    // Anchor each new reading once. A repeated DOM update is not a timer tick.
    const until=recovering ? Math.min(old.until,Date.now()+seconds*1000) :
      path===observedPath && seconds===lastSeconds ? observedUntil :
      !selected.at && old?.seconds===seconds ? old.until : Date.now()+seconds*1000;
    if(until<=Date.now())return;
    lastSeconds=seconds;
    observedPath=path;
    observedUntil=until;
    const entry={path,until,seconds,page:window.qfxPageId,title,seats,price:price||old?.price||selected.price,
      poster:safePoster(summary?.querySelector('.movie-img img,img.movie-img')?.src)||old?.poster||selected.poster,
      date:lines[0]||old?.date,venue:lines.slice(1).filter(Boolean).join(' · ')||old?.venue};
    // One WebView can only return to its most recent checkout.
    save([entry,...data.filter(h=>h.path!==path).map(h=>
      entry.page && h.page===entry.page ? {...h,page:null} : h)]);
    sessionStorage.setItem(lastKey,path);
    sessionStorage.removeItem(draftKey);
    if(recovering){
      const requested=recovery.requested;
      recovery=null;
      if(Date.now()-requested<30000)window.qfxResumeEpay?.();
    }
  }
  function clearCheckout(path){
    if(path===observedPath)observedUntil=0;
    if(path)save(holds().filter(h=>h.path!==path));
    sessionStorage.removeItem(lastKey);
    sessionStorage.removeItem(draftKey);
  }
  function ticketLink(){
    const link=element('a','qfx-open-tickets','My Tickets');
    link.href='/user-profile?transactions=Y';
    return link;
  }
  window.qfxActiveHold=()=>!!window.qfxPageId && payment.test(location.pathname) &&
    holds().some(h=>h.path===location.pathname && h.page===window.qfxPageId && !h.releasing);
  window.qfxReleaseHold=()=>{
    if(!payment.test(location.pathname) || document.querySelector('.payment-success') ||
      !holds().some(h=>h.path===location.pathname && h.page===window.qfxPageId && h.releasing))return false;
    const buttons=Array.from(document.querySelectorAll('button,a')).filter(b=>
      /^(release (?:my )?(?:seats?|reservation)|cancel reservation)$/i.test(text(b)) &&
      !b.matches(':disabled,[aria-disabled=true]') && b.getClientRects().length);
    if(buttons.length!==1)return false;
    buttons[0].click();
    return true;
  };
  function releaseControls(h,live){
    const area=element('div','');
    const ask=element('button','hold-action','Release reservation');
    ask.type='button';
    ask.onclick=()=>{
      const note=element('div','hold-status','Release '+(h.seats || 'these seats')+' for '+(h.title || 'this show')+
        '? This ends checkout. QFX may hold the seats until the timer ends. Paid tickets are unaffected.');
      const actions=element('div','hold-actions');
      const keep=element('button','hold-action keep','Keep seats');
      keep.type='button';
      keep.onclick=()=>{area.replaceChildren(ask);ask.focus()};
      const release=element(live?'a':'button','hold-action',live?'Release seats':'Let hold expire');
      if(live)release.href='qfx-release://'+h.page;
      release.onclick=e=>{
        const data=holds();
        const item=data.find(v=>v.path===h.path && v.page===h.page && v.until===h.until);
        if(!e.isTrusted || !item || item.releasing){e.preventDefault();schedule();return}
        item.releasing=true;
        save(data);
        schedule();
      };
      actions.append(keep,release);
      area.replaceChildren(note,actions);
      keep.focus();
    };
    area.append(ask);
    return area;
  }
  function holdCard(h){
    const card=element('article','reservation-card');
    const timer=element('div','hold-timer',h.releasing?'Awaiting expiry':'Unpaid · Time remaining');
    timer.appendChild(element('time',''));
    const top=element('div','show-info');
    const art=element('div','artwork',String(h.title||'Q').slice(0,1));
    if(safePoster(h.poster)){
      const img=element('img','');
      img.alt='';img.onload=()=>art.replaceChildren(img);img.src=safePoster(h.poster);
    }
    const info=element('div','');
    const [day,time]=String(h.date||'').split(/\s*\|\s*/);
    info.append(element('h2','film',h.title||'Seat reservation'),
      element('div','show-day',[showDay(day),time].filter(Boolean).join(' · ')),
      element('div','venue',h.venue));
    top.append(art,info);
    const facts=element('div','booking-facts');
    for(const [label,value,cls] of [['Seats',h.seats||'Not shown by QFX',''],['Total',h.price,'amount']]){
      if(!value)continue;
      const part=element('div',cls);
      part.append(element('small','',label),element('span','',value));
      if(label==='Seats' && h.seats){
        const tags=element('div','seat-tags');
        tags.append(element('span','',h.seats));
        part.lastChild.replaceWith(tags);
      }
      facts.appendChild(part);
    }
    const live=h.page && h.page===window.qfxSavedId;
    const resume=element('a','open-ticket','Checkout');
    resume.href=live?'qfx-resume://'+h.page:h.path;
    resume.onclick=e=>{
      const item=holds().find(v=>v.path===h.path && v.page===h.page && !v.releasing);
      if(!e.isTrusted || !item || resume.hasAttribute('aria-disabled')){
        e.preventDefault();
        schedule();
        return;
      }
      if(!live){
        sessionStorage.setItem(recoveryKey,JSON.stringify({path:item.path,until:item.until,requested:Date.now()}));
        resume.setAttribute('aria-disabled','true');
        resume.textContent='Checking with QFX…';
        setTimeout(()=>{resume.removeAttribute('aria-disabled');resume.textContent='Checkout'},5000);
      }
    };
    card.append(timer,top,facts);
    if(h.releasing)card.append(element('div','hold-status','Immediate release is unconfirmed. This entry disappears when the QFX countdown ends.'));
    else {
      if(!live)card.append(element('div','hold-status','QFX will check whether these seats are still held. If you already paid, check My Tickets first.'));
      card.append(resume,releaseControls(h,live));
    }
    return card;
  }
  function showHolds(){
    let panel=document.getElementById('qfx-holds');
    const open=window.qfxLocal || (location.hash==='#my-reservations' && /^\/(now-showing|upcoming)?\/?$/.test(location.pathname));
    document.body.toggleAttribute('data-holds-open',open);
    if(!open){panel?.remove();return}
    const data=holds();
    if(!panel){
      panel=element('section','');
      panel.id='qfx-holds';
      panel.setAttribute('aria-label','My Reservations');
      const top=element('div','hold-top');
      const back=element('a','hold-link',window.qfxLocal?'Home':'Back');
      back.href=window.qfxLocal?'/now-showing':location.pathname+location.search+'#';
      top.append(element('h1','','My Reservations'),back);
      panel.append(top,element('div','reservation-list'),element('div','hold-note'),ticketLink());
      document.body.appendChild(panel);
    }
    const list=panel.querySelector('.reservation-list');
    const version=JSON.stringify(data);
    if(list.dataset.version!==version){
      list.dataset.version=version;
      list.replaceChildren(...data.map(holdCard));
      panel.querySelector('.hold-note').textContent=data.length?
        'Based on the last QFX countdown. Check My Tickets before retrying a payment.':
        'No active seat holds recorded on this phone. Purchased tickets appear in My Tickets.';
    }
    list.querySelectorAll('time').forEach((clock,i)=>{
      const seconds=Math.max(0,Math.ceil((data[i].until-Date.now())/1000));
      const value=String(Math.floor(seconds/60)).padStart(2,'0')+':'+String(seconds%60).padStart(2,'0');
      if(clock.textContent!==value)clock.textContent=value;
    });
  }
  function updateBookingState(){
    const path=location.pathname;
    if(document.querySelector('.booking_accordion,.booking_flow_container'))lastSeats=selectedSeats()||lastSeats;
    else lastSeats='';
    if(document.querySelector('.login-popup.show,.otp-popup.show')){
      localStorage.removeItem(holdsKey);
      sessionStorage.removeItem(draftKey);
      sessionStorage.removeItem(lastKey);
    }
    const success=Array.from(document.querySelectorAll('.payment-success')).find(e=>e.getClientRects().length);
    const ticket=path.startsWith('/final-ticket/') && document.querySelector('.ticket-content.payment_details_new .movie_info_title')?.closest('.ticket-content');
    const latest=sessionStorage.getItem(lastKey);
    if(success || ticket){
      if(success && payment.test(path))clearCheckout(path);
      else if(latest)clearCheckout(latest);
      const target=success || ticket;
      if(!target.querySelector('.qfx-open-tickets'))target.appendChild(ticketLink());
    }else if(payment.test(path)){
      if(Array.from(document.querySelectorAll('.modal.show,[role=alert],.payment-page .error')).some(e=>/session expired|reservation (?:has )?expired|time is up|seats?.{0,30}released/i.test(text(e))))clearCheckout(path);
      else recordHold(path);
    }else if(/^\/(guest-)?user-profile/.test(path)){
      sessionStorage.removeItem(lastKey);
    }
    if(!payment.test(path)){observedPath='';lastSeconds=undefined;recovery=null}
    showHolds();
  }
  window.addEventListener('hashchange',schedule);
  document.addEventListener('visibilitychange',schedule);
  setInterval(()=>{
    if(!document.hidden && (window.qfxLocal || location.hash==='#my-reservations'|| payment.test(location.pathname)))schedule();
  },1000);

  function update() {
    updateBookingState();
    const profile=document.querySelector('[data-live-profile]');
    const table=profile?.querySelector('table.user-history-table');
    const active=!!table?.parentElement.getClientRects().length;
    const title=profile?.querySelector('.profile-top h1');
    const heading=active?'My Tickets':'My Profile';
    if (title && text(title)!==heading) title.textContent=heading;
    if (!active) return dispose();
    const filter=text(profile.querySelector('.user-history-filters-selected'));
    const rows=Array.from(table.querySelectorAll('tbody tr'));
    if (!filter || !rows.length || rows.some(r=>r.cells.length<7 || !text(r.cells[1]))) return dispose();
    const signature=JSON.stringify(rows.map(r=>Array.from(r.cells,text)));
    if (current?.table===table && current.filter===filter && current.signature===signature &&
        current.items.every((i,n)=>i.row===rows[n])) return;
    dispose();
    const list=element('div','reservation-list');
    const items=rows.map(r=>makeCard(r,filter));
    const observer=new IntersectionObserver(entries=>{
      if (current?.list!==list) return;
      for(const entry of entries){
        const item=items.find(i=>i.card===entry.target);
        if (item) item.visible=entry.isIntersecting;
      }
      populate(current);
    },{rootMargin:'100px'});
    current={table,filter,signature,list,items,observer};
    for(const item of items){list.appendChild(item.card);observer.observe(item.card)}
    table.before(list);
  }
  let pending=false;
  function schedule(){
    if(pending)return;
    pending=true;
    requestAnimationFrame(()=>{pending=false;update()});
  }
  window.qfxReservations=new MutationObserver(schedule);
  window.qfxReservations.observe(document.body,{subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:['class','data-live-profile']});
  window.addEventListener('pagehide',dispose);
  window.addEventListener('pageshow',schedule);
  schedule();
})();
