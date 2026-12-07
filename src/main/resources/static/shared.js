/* Shared by the three working pages: admin.html, request.html and donate.html.
   Each page loads auth.js, Leaflet, then this file, then its own small script. */
const $ = id => document.getElementById(id);
const ME = Auth.user || { role: '', name: '' };
const isCoord = ME.role === 'COORDINATOR';
const SELECTABLE = document.body.hasAttribute('data-select'); // only the admin page selects requests for matching
const ROLE_LABEL = { REQUESTER: 'Needs help', DONOR: 'Giving', COORDINATOR: 'Coordinator' };
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const cap = s => s ? s[0] + s.slice(1).toLowerCase().replace(/_/g, ' ') : ''; // IN_TRANSIT -> In transit
const URG = ['', '#5B9A6B', '#9AA64A', '#D49A1F', '#E0762E', '#D13B50'];
const FINISHED = ['DELIVERED', 'CANCELLED', 'REJECTED'];
const stLabel = s => s === 'MATCHED' ? 'Aid sent' : cap(s); // MATCHED now means: the aid has been taken out of stock
const DON_LABEL = { OFFERED: 'Offered', CONFIRMED: 'Confirmed', REJECTED: 'Rejected', RECEIVED: 'Received', NOT_RECEIVED: 'Not received' };
/** What a donor reads on their donation while it moves along. */
const DON_WAITING = { OFFERED: 'Waiting for a coordinator to check your donation.', CONFIRMED: 'Confirmed. A coordinator will mark it received when it arrives.',
  REJECTED: 'Not accepted. Message a coordinator if you think this is a mistake.' };
/** The buttons a coordinator sees for a donation: first check it is real, then confirm the goods arrived. */
const donationActions = d => {
  const st = d.status || 'OFFERED';
  if (st === 'OFFERED') return `<button class="btn next" onclick="confirmDonation(${d.id}, this)">Confirm donation</button><button class="btn danger" onclick="rejectDonation(${d.id}, this)">Reject</button>`;
  if (st === 'CONFIRMED') return `<button class="btn next" onclick="receiveDonation(${d.id})">Confirm arrival</button>`;
  return '';
};
const DONE_TEXT = { VERIFIED: 'verified', REJECTED: 'rejected', CANCELLED: 'cancelled', IN_TRANSIT: 'on its way', DELIVERED: 'marked delivered' };
const COUNTRY = 'mm'; // limit address search to this country (ISO code). Use '' to search worldwide.

const map = L.map('map').setView([16.8409, 96.1735], 11);
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '&copy; OpenStreetMap contributors' }).addTo(map);
const layer = L.layerGroup().addTo(map);
let pin = null, selectedId = null, tab = '', TABS = [], searchResults = [], revTimer = null, revSeq = 0;
let state = { reqs: [], queue: [], dons: [], stock: {} };
const stockOf = cat => (state.stock && state.stock[cat]) || 0; // coordinator pages only: items in stock for a category

/* ---------- basics ---------- */
function toast(msg) {
  const t = $('toast');
  // An open dialog sits above everything else on the page, so the message has to be shown inside it.
  const host = [...document.querySelectorAll('dialog[open]')].pop() || document.body; // the top-most one
  if (t.parentNode !== host) host.appendChild(t);
  t.textContent = msg;
  t.classList.add('show');
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => t.classList.remove('show'), 4500);
}

async function api(path, opts = {}) {
  opts.headers = { ...(opts.headers || {}), Authorization: 'Bearer ' + Auth.token };
  let res;
  try {
    res = await fetch(path, opts);
  } catch (e) {
    toast('We could not reach the server. Check your connection and try again.');
    throw e;
  }
  if (res.status === 401) { Auth.logout(); throw new Error('Please sign in again.'); }
  if (!res.ok) {
    let msg = await res.text();
    if (res.status === 400) msg = 'Please check the form values (quantity and people at least 1, urgency 1 to 5).';
    toast(msg || 'Error ' + res.status);
    throw new Error(msg);
  }
  return (res.headers.get('content-type') || '').includes('json') ? res.json() : res.text();
}
const post = (path, body) => api(path, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });

/** Disables a button while its action runs, so a double tap cannot send the same thing twice. */
async function withBusy(btn, fn) {
  if (btn) btn.disabled = true;
  try { await fn(); } finally { if (btn) btn.disabled = false; }
}

function showWho() {
  $('whoName').textContent = ME.name;
  $('whoRole').textContent = ROLE_LABEL[ME.role] || ME.role;
  if ($('whoInitial')) $('whoInitial').textContent = (ME.name || '?').trim().charAt(0).toUpperCase();
}

function renderStats(pairs) {
  $('stats').innerHTML = pairs.map(([k, v]) => `<span class="stat"><b>${v}</b>${k}</span>`).join('');
}

/* ---------- tabs ---------- */
function initTabs(names) {
  TABS = names;
  tab = names[0];
  document.querySelector('.tabs').addEventListener('keydown', e => {
    const fwd = e.key === 'ArrowRight' || e.key === 'ArrowDown', back = e.key === 'ArrowLeft' || e.key === 'ArrowUp';
    if (!fwd && !back) return;
    e.preventDefault();
    const next = TABS[(TABS.indexOf(tab) + (fwd ? 1 : TABS.length - 1)) % TABS.length];
    show(next);
    document.querySelector(`[data-tab="${next}"]`).focus();
  });
}

function show(name) {
  tab = name;
  TABS.forEach(t => {
    $('tab-' + t).hidden = t !== name;
    const b = document.querySelector(`[data-tab="${t}"]`);
    b.setAttribute('aria-selected', String(t === name));
    b.tabIndex = t === name ? 0 : -1;
  });
  requestAnimationFrame(() => map.invalidateSize());
  if (typeof onTab === 'function') onTab(name);
}

/* ---------- choosing a location (request and donate pages) ---------- */
function setPoint(lat, lng, zoom) {
  $('lat').value = (+lat).toFixed(5);
  $('lng').value = (+lng).toFixed(5);
  $('coords').textContent = $('lat').value + ', ' + $('lng').value;
  const ll = L.latLng(+lat, +lng);
  if (pin) pin.setLatLng(ll); else pin = L.marker(ll).addTo(map);
  if (zoom) map.setView(ll, zoom);
  clearTimeout(revTimer);
  revTimer = setTimeout(reverseGeocode, 600); // be gentle with the free geocoding service
}

// The map only picks a spot while the form is the visible tab.
map.on('click', e => {
  const field = $('lat');
  if (field && $('tab-' + tab).contains(field)) setPoint(e.latlng.lat, e.latlng.lng);
});

function useMyLocation() {
  if (!navigator.geolocation) return toast('This browser cannot share its location. Use the search box or click the map.');
  navigator.geolocation.getCurrentPosition(
    p => setPoint(p.coords.latitude, p.coords.longitude, 16),
    err => toast('Could not get your location (' + err.message + '). Allow location access, or use search or the map.'),
    { enableHighAccuracy: true, timeout: 10000 });
}

async function searchAddress() {
  const q = $('search').value.trim();
  if (!q) return;
  const box = $('results');
  box.innerHTML = '<div class="empty" style="margin-top:8px">Searching...</div>';
  try {
    let url = 'https://nominatim.openstreetmap.org/search?format=json&limit=5&q=' + encodeURIComponent(q);
    if (COUNTRY) url += '&countrycodes=' + COUNTRY;
    searchResults = await (await fetch(url)).json();
    box.innerHTML = searchResults.length
      ? searchResults.map((p, i) => `<button type="button" class="result" onclick="pickResult(${i})">${esc(p.display_name)}</button>`).join('')
      : '<div class="empty" style="margin-top:8px">No match found. Try a nearby landmark, or click the map.</div>';
  } catch (e) {
    box.innerHTML = '<div class="empty" style="margin-top:8px">Search failed (are you online?). Click the map instead.</div>';
  }
}

function pickResult(i) {
  const p = searchResults[i];
  setPoint(p.lat, p.lon, 17);
  $('results').innerHTML = '';
}

async function reverseGeocode() {
  if (!$('lat').value) return;
  const box = $('addrAuto'), seq = ++revSeq;
  box.value = '';
  box.placeholder = 'Finding address...';
  try {
    const url = `https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=18&addressdetails=1&accept-language=${$('lang').value}&lat=${$('lat').value}&lon=${$('lng').value}`;
    const d = await (await fetch(url)).json();
    if (seq !== revSeq) return;
    const a = d.address || {};
    const parts = [a.road || a.pedestrian || a.neighbourhood, a.suburb || a.quarter || a.city_district,
      a.township || a.county || a.state_district, a.city || a.town || a.village || a.state].filter(Boolean);
    box.value = [...new Set(parts)].join(', ') || d.display_name || '';
    box.placeholder = box.value ? '' : 'No address found here. Type it yourself.';
  } catch (e) {
    if (seq === revSeq) box.placeholder = 'Could not look up the address (offline?). Type it yourself.';
  }
}

/** The fields both forms share. Returns null (and tells the person why) when no location is chosen yet. */
function place() {
  if (!$('lat').value) { toast('Choose a location first: use my location, search an address, or click the map.'); return null; }
  return { category: $('cat').value, lat: +$('lat').value, lng: +$('lng').value,
    address: $('addrAuto').value.trim(), addressNote: $('addrNote').value.trim() };
}

/* ---------- cards ---------- */
function buttons(r, withDetails = true) {
  if (!isCoord) return (r.status === 'SUBMITTED' || r.status === 'VERIFIED')
    ? `<button class="btn danger" onclick="act(event,${r.id},'CANCELLED')">Cancel request</button>` : '';
  const b = (to, label, cls = '') => `<button class="btn ${cls}" onclick="act(event,${r.id},'${to}')">${label}</button>`;
  let html = '';
  switch (r.status) {
    case 'SUBMITTED': html = b('VERIFIED', 'Verify', 'next') + b('REJECTED', 'Reject', 'danger'); break;
    case 'VERIFIED': html = `<button class="btn next" onclick="sendAid(${r.id})">Send aid</button>` + b('CANCELLED', 'Cancel', 'danger'); break;
    case 'MATCHED': html = b('IN_TRANSIT', 'Start delivery', 'next'); break;
    case 'IN_TRANSIT': html = b('DELIVERED', 'Mark delivered', 'next'); break;
  }
  return html + (withDetails ? `<button class="btn quiet" onclick="openDetail('request',${r.id})">Details</button>` : '');
}

function addressHtml(o) {
  const t = [o.address, o.addressNote].filter(Boolean).map(esc).join('<br>');
  return t ? `<div class="addr">${t}</div>` : '';
}

const peopleText = n => { n = n || 1; return n === 1 ? '1 person' : n + ' people'; }; // old requests have no number: count as 1

function pips(u) {
  return `<span class="pips" role="img" aria-label="Urgency ${u} of 5">${[1, 2, 3, 4, 5]
    .map(i => i <= u ? `<i class="on" style="background:${URG[u]}"></i>` : '<i></i>').join('')}</span>`;
}

/** "Sent 30 of 80", plus what is in stock when a coordinator is about to send aid. */
function sentLine(r) {
  const parts = [];
  if (r.quantitySent > 0) parts.push(`Sent ${r.quantitySent} of ${r.quantity}`);
  if (isCoord && r.status === 'VERIFIED') parts.push(`In stock: ${stockOf(r.category)}`);
  return parts.length ? `<div class="meta"><b>${parts.join(' · ')}</b></div>` : '';
}

function card(r) {
  const when = new Date(r.createdAt).toLocaleString([], { dateStyle: 'short', timeStyle: 'short' });
  const sel = r.id === selectedId;
  const title = `#${r.id} ${esc(cap(r.category))}`;
  return `<article class="card ${sel ? 'sel' : ''}" data-id="${r.id}" style="--urg:${URG[r.urgency]}">
    <div class="top">${SELECTABLE ? `<button type="button" class="pick" aria-pressed="${sel}">${title}</button>` : `<b>${title}</b>`}<span class="qty">&times;${r.quantity}</span><span class="badge st-${r.status}">${stLabel(r.status)}</span></div>
    <div class="meta">${pips(r.urgency)}<span>Requested ${when}</span></div>
    ${sentLine(r)}
    <div class="tags"><span class="chip">${esc(cap(r.situation || 'OTHER'))}</span><span class="chip">${peopleText(r.peopleAffected)}</span></div>
    ${addressHtml(r)}
    <div class="row">${buttons(r)}</div></article>`;
}

function donationCard(d) {
  const st = d.status || 'OFFERED'; // older rows have no status: they count as offered
  const qty = st === 'RECEIVED' ? (d.quantityReceived ?? d.quantityAvailable) : d.quantityAvailable;
  const waiting = !isCoord && DON_WAITING[st] ? `<div class="meta">${DON_WAITING[st]}</div>` : '';
  const received = st === 'RECEIVED' && d.quantityReceived != null && d.quantityReceived !== d.quantityAvailable
    ? `<div class="meta">${d.quantityAvailable} offered, ${d.quantityReceived} arrived.</div>` : '';
  const row = isCoord ? `<div class="row">${donationActions(d)}`
    + `<button class="btn quiet" onclick="openDetail('donation',${d.id})">Details</button></div>` : '';
  return `<article class="card plain"><div class="top"><b>Donation #${d.id}</b><span class="qty">${esc(cap(d.category))} &times;${qty}</span>
    <span class="badge don-${st}">${DON_LABEL[st]}</span></div>${waiting}${received}${addressHtml(d)}${row}</article>`;
}

// One click handler for every request card: the whole card selects, the buttons inside keep their own jobs.
// (Donation cards do nothing when clicked. Their Details button opens the panel.)
document.addEventListener('click', e => {
  if (e.target.closest('.btn')) return;
  const c = e.target.closest('.panel .card[data-id]');
  if (c && SELECTABLE) return select(+c.dataset.id);
});

/** Asks before verifying a request that nobody has phoned yet (or that someone marked suspicious). Not a hard block. */
async function safeToVerify(id) {
  const d = await api(`/api/admin/requests/${id}`);
  const last = d.notes.find(n => n.outcome === 'CONFIRMED' || n.outcome === 'SUSPICIOUS'); // newest first
  if (!last) return confirm(`No phone check is recorded for request #${id} yet.\n\nVerify it anyway?`);
  if (last.outcome === 'SUSPICIOUS') return confirm(`Request #${id} was marked as suspicious.\n\nVerify it anyway?`);
  return true;
}

async function act(e, id, to) {
  if (isCoord && to === 'VERIFIED' && !(await safeToVerify(id))) return;
  await post(`/api/requests/${id}/status?to=${to}`);
  toast(`Request #${id} ${DONE_TEXT[to] || 'updated'}.`);
  refresh();
  if (typeof afterAct === 'function') afterAct(id);
}

async function select(id) {
  const fromKeyboard = document.activeElement && document.activeElement.classList.contains('pick');
  selectedId = id;
  const r = state.reqs.find(x => x.id === id);
  if (r) map.flyTo([r.lat, r.lng], Math.max(map.getZoom(), 13));
  if (r && typeof onSelectRequest === 'function') onSelectRequest(r); // the admin page opens the stage this request is in
  show(TABS[0]);
  await refresh();
  if (fromKeyboard) { // the list was redrawn: put keyboard focus back where it was
    const again = document.querySelector(`.panel .card[data-id="${id}"] .pick`);
    if (again) again.focus();
  }
}

/* ---------- map markers ---------- */
function drawMarkers(reqs, dons) {
  layer.clearLayers();
  reqs.filter(r => !FINISHED.includes(r.status)).forEach(r => {
    const sel = r.id === selectedId;
    L.circleMarker([r.lat, r.lng], { radius: 5 + r.urgency * 2, color: sel ? '#F2A93B' : '#A8283C', weight: sel ? 5 : 2,
      fillColor: '#E0566A', fillOpacity: r.status === 'SUBMITTED' ? 0.3 : 0.85 })
      .addTo(layer).bindTooltip(`#${r.id} ${cap(r.category)} x${r.quantity}, ${cap(r.situation || 'OTHER')}, ${peopleText(r.peopleAffected)} (${stLabel(r.status)})`).on('click', () => select(r.id));
  });
  dons.filter(d => d.status !== 'NOT_RECEIVED').forEach(d => L.circleMarker([d.lat, d.lng], { radius: 8, color: '#17483F', fillColor: '#245E53', fillOpacity: d.status === 'RECEIVED' ? 0.9 : 0.4 })
    .addTo(layer).bindTooltip(`Donation #${d.id} ${cap(d.category)} x${d.status === 'RECEIVED' ? (d.quantityReceived ?? d.quantityAvailable) : d.quantityAvailable} (${DON_LABEL[d.status || 'OFFERED']})`));
}

/* ---------- confetti ---------- */
/** A few seconds of falling paper. Skipped for people who ask their device to reduce motion. */
function confetti(duration = 3600) {
  if (window.matchMedia && matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  const host = [...document.querySelectorAll('dialog[open]')].pop() || document.body; // inside the top-most open dialog, or it would be hidden behind it
  const cv = document.createElement('canvas');
  cv.setAttribute('aria-hidden', 'true');
  cv.style.cssText = 'position:fixed;inset:0;width:100%;height:100%;pointer-events:none;z-index:4000';
  host.appendChild(cv);
  const dpr = window.devicePixelRatio || 1, W = cv.width = innerWidth * dpr, H = cv.height = innerHeight * dpr, ctx = cv.getContext('2d');
  const colors = ['#E0566A', '#F2A93B', '#245E53', '#8BD5C0', '#F6B955', '#FFFFFF'];
  const bits = Array.from({ length: 150 }, () => ({
    x: Math.random() * W, y: -Math.random() * H * 0.7, w: (6 + Math.random() * 6) * dpr, h: (9 + Math.random() * 8) * dpr,
    vx: (Math.random() - 0.5) * 2.2 * dpr, vy: (2.2 + Math.random() * 3.6) * dpr,
    rot: Math.random() * 6.28, vr: (Math.random() - 0.5) * 0.3, c: colors[Math.floor(Math.random() * colors.length)] }));
  const start = performance.now();
  (function frame(now) {
    const age = now - start;
    ctx.clearRect(0, 0, W, H);
    ctx.globalAlpha = age > duration - 800 ? Math.max(0, (duration - age) / 800) : 1; // fade out at the end
    for (const b of bits) {
      b.x += b.vx; b.y += b.vy; b.rot += b.vr;
      ctx.save(); ctx.translate(b.x, b.y); ctx.rotate(b.rot); ctx.fillStyle = b.c; ctx.fillRect(-b.w / 2, -b.h / 2, b.w, b.h); ctx.restore();
    }
    if (age < duration) requestAnimationFrame(frame); else cv.remove();
  })(start);
}
