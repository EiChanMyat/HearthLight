/* Admin only: the details panel for one request or donation.
   Shows who is behind it (name, phone, email), everything about the item, and the contact checks.
   Every important value has a Copy button so a coordinator can carry on outside the website (calls, chat apps, spreadsheets). */
const sheetEl = $('sheet');
const copyVals = {};      // what each Copy button copies, kept out of the HTML so odd characters can never break it
let current = null;       // { kind: 'request' | 'donation', id, d: the data from the server }

const COPY_LABEL = { name: 'name', phone: 'phone number', email: 'email', address: 'address', all: 'all details' };
const OUTCOME_LABEL = { CONFIRMED: 'Confirmed by phone', NO_ANSWER: 'No answer', SUSPICIOUS: 'Looks suspicious', NOTE: 'Note' };
const OUTCOME_CLASS = { CONFIRMED: 'st-DELIVERED', NO_ANSWER: 'st-SUBMITTED', SUSPICIOUS: 'st-REJECTED', NOTE: 'st-SUBMITTED' };

const fmtDate = s => s ? new Date(s).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' }) : 'Not recorded';
const addressText = o => [o.address, o.addressNote].filter(Boolean).join(', ');
const soft = t => `<span class="soft">${t}</span>`;
const apiPath = (kind, id) => `/api/admin/${kind === 'request' ? 'requests' : 'donations'}/${id}`;

async function copyText(text, phrase) {
  if (!text) return toast('There is nothing to copy here.');
  try {
    await navigator.clipboard.writeText(text);
  } catch (e) {
    // Clipboard blocked or unavailable: fall back to a hidden text box inside the open panel.
    const box = document.createElement('textarea');
    box.value = text;
    box.style.cssText = 'position:fixed;opacity:0;left:0;top:0';
    (sheetEl.open ? sheetEl : document.body).appendChild(box);
    box.select();
    let ok = false;
    try { ok = document.execCommand('copy'); } catch (err) { ok = false; }
    box.remove();
    if (!ok) return toast('Could not copy. Select the text and copy it by hand.');
  }
  toast(`Copied ${phrase}.`);
}
const copyField = key => copyText(copyVals[key], key === 'all' ? 'all the details' : `the ${COPY_LABEL[key]}`);

async function openDetail(kind, id) {
  const wasOpen = sheetEl.open;
  const d = await api(apiPath(kind, id));
  current = { kind, id, d };
  renderDetail();
  if (!wasOpen) sheetEl.showModal();
  sheetEl.querySelector('.sheet-body').scrollTop = 0;
  map.flyTo([d.item.lat, d.item.lng], Math.max(map.getZoom(), 14));
}

/** Loads the same item again (after saving a note or changing a status) without jumping back to the top. */
async function reloadDetail() {
  if (!current) return;
  const keep = sheetEl.querySelector('.sheet-body').scrollTop;
  current.d = await api(apiPath(current.kind, current.id));
  renderDetail();
  sheetEl.querySelector('.sheet-body').scrollTop = keep;
}

function afterAct(id, kind = 'request') { // called by act() in shared.js, and after sending aid or confirming a donation
  if (sheetEl.open && current && current.kind === kind && current.id === id) reloadDetail();
}

function renderDetail() {
  const { kind, d } = current;
  const it = d.item, c = d.contact, s = d.signals, isReq = kind === 'request';
  const mapLink = `https://www.google.com/maps?q=${it.lat},${it.lng}`;

  Object.keys(copyVals).forEach(k => delete copyVals[k]);
  copyVals.name = c.name || '';
  copyVals.phone = c.phone || '';
  copyVals.email = c.email || '';
  copyVals.address = addressText(it);
  copyVals.all = [
    `Hearthlight ${isReq ? 'request' : 'donation'} #${it.id}`,
    `Category: ${cap(it.category)}`,
    isReq ? `Quantity needed: ${it.quantity}`
      : `Quantity offered: ${it.quantityAvailable}` + (it.quantityReceived != null ? `, received: ${it.quantityReceived}` : ''),
    isReq ? `Urgency: ${it.urgency} of 5` : null,
    isReq ? `Situation: ${cap(it.situation || 'OTHER')}` : null,
    isReq ? `People affected: ${it.peopleAffected || 1}` : null,
    isReq ? `Status: ${stLabel(it.status)}` : null,
    isReq ? `Sent so far: ${it.quantitySent || 0} of ${it.quantity}` : null,
    isReq ? null : `Donation status: ${DON_LABEL[it.status || 'OFFERED']}`,
    `Name: ${c.name || 'unknown'}`,
    `Phone: ${c.phone || 'none on file'}`,
    `Email: ${c.email || 'none on file'}`,
    `Address: ${addressText(it) || 'none given'}`,
    `Map: ${mapLink}`
  ].filter(Boolean).join('\n');

  const kv = (label, valueHtml, copyKey) => `<div class="kv"><span class="k">${label}</span><span class="v">${valueHtml}</span>${
    copyKey && copyVals[copyKey]
      ? `<button class="btn quiet small" onclick="copyField('${copyKey}')" aria-label="Copy ${COPY_LABEL[copyKey]}">Copy</button>`
      : '<span></span>'}</div>`;

  $('sheetTitle').textContent = `${isReq ? 'Request' : 'Donation'} #${it.id}`;
  $('sheetSub').textContent = cap(it.category);

  const contact = `<h3 class="panel-title">Who to contact</h3>
    ${kv('Name', esc(c.name) || soft('Unknown'), 'name')}
    ${kv('Phone', c.phone ? `<a href="tel:${esc(c.phone.replace(/[^\d+]/g, ''))}">${esc(c.phone)}</a>` : soft('No phone on file'), 'phone')}
    ${kv('Email', esc(c.email) || soft('Unknown'), 'email')}
    <div class="row"><button class="btn primary" onclick="copyField('all')">Copy all details</button>
    ${c.userId ? '<button class="btn" onclick="messagePerson()">Message this person</button>' : ''}
    <button class="btn" onclick="showOnMap()">Show on map</button></div>`;

  const details = `<h3 class="panel-title">${isReq ? 'The request' : 'The donation'}</h3>
    ${kv('Category', esc(cap(it.category)))}
    ${isReq ? kv('Needed', String(it.quantity))
      : kv('Offered', String(it.quantityAvailable))}
    ${isReq ? kv('Sent so far', `${it.quantitySent || 0} of ${it.quantity}`) : kv('Status', `<span class="badge don-${it.status || 'OFFERED'}">${DON_LABEL[it.status || 'OFFERED']}</span>`)}
    ${!isReq && it.quantityReceived != null ? kv('Received', String(it.quantityReceived)) : ''}
    ${isReq ? kv('Urgency', `${pips(it.urgency)} ${it.urgency} of 5`) : ''}
    ${isReq ? kv('Situation', esc(cap(it.situation || 'OTHER'))) : ''}
    ${isReq ? kv('People affected', String(it.peopleAffected || 1)) : ''}
    ${isReq ? kv('Status', `<span class="badge st-${it.status}">${stLabel(it.status)}</span>`) : ''}
    ${kv(isReq ? 'Requested' : 'Offered', fmtDate(it.createdAt))}
    ${kv('Address', esc(addressText(it)) || soft('No address given'), 'address')}
    ${kv('Location', `<a href="${mapLink}" target="_blank" rel="noopener">Open in Google Maps</a><br>${soft((+it.lat).toFixed(5) + ', ' + (+it.lng).toFixed(5))}`)}`;

  let signals = '';
  if (s) {
    const chip = (t, warn) => `<span class="chip ${warn ? 'warn' : ''}">${t}</span>`;
    signals = `<h3 class="panel-title">Worth knowing</h3><div>
      ${chip(`Account created ${fmtDate(s.accountCreatedAt)}`)}
      ${chip(`Requests by this person: ${s.requestsTotal} (${s.requestsDelivered} delivered, ${s.requestsCancelled} cancelled, ${s.requestsRejected} rejected)`)}
      ${chip(`Donations by this person: ${s.donationsTotal}`)}
      ${c.phone ? '' : chip('No phone number on file', true)}
      ${s.accountsWithSamePhone > 0 ? chip(`Same phone number on ${s.accountsWithSamePhone} other account${s.accountsWithSamePhone > 1 ? 's' : ''}`, true) : ''}
      ${s.requestsCancelled + s.requestsRejected >= 2 ? chip('Several requests cancelled or rejected', true) : ''}
    </div>`;
  }

  const notes = d.notes.length
    ? d.notes.map(n => `<article class="card plain"><div class="top"><span class="badge ${OUTCOME_CLASS[n.outcome] || 'st-SUBMITTED'}">${esc(OUTCOME_LABEL[n.outcome] || n.outcome)}</span>
        <span class="qty">${esc(n.authorName || 'Coordinator')}, ${fmtDate(n.createdAt)}</span></div>${n.note ? `<div class="addr">${esc(n.note)}</div>` : ''}</article>`).join('')
    : '<div class="empty">No contact checks recorded yet.</div>';
  const checks = `<h3 class="panel-title">Contact checks</h3>
    <p class="hint">After you call, record what happened. Verifying a request or confirming a donation with no confirmed check will ask you first.</p>
    <div id="notes">${notes}</div>
    <div class="field"><label for="noteOutcome">What happened?</label>
      <select id="noteOutcome"><option value="CONFIRMED">Confirmed by phone</option><option value="NO_ANSWER">No answer</option>
      <option value="SUSPICIOUS">Looks suspicious</option><option value="NOTE">Just a note</option></select></div>
    <div class="field"><label for="noteText">Note (optional)</label>
      <textarea id="noteText" maxlength="500" rows="3" placeholder="e.g. Spoke to them. Family of five, address confirmed."></textarea></div>
    <div class="row"><button class="btn primary" onclick="saveNote(this)">Save check</button></div>`;

  const nextButtons = isReq ? buttons(it, false)
    : donationActions(it);
  const next = nextButtons ? `<h3 class="panel-title">Next step</h3><div class="row">${nextButtons}</div>` : '';

  const shipped = isReq
    ? (d.shipments.length
      ? d.shipments.map(a => `<div class="kv"><span class="k">${a.quantity < 0 ? 'Returned' : 'Sent'}</span>
        <span class="v">${Math.abs(a.quantity)} ${esc(cap(a.category).toLowerCase())}, ${fmtDate(a.createdAt)}</span><span></span></div>`).join('')
      : '<div class="empty">Nothing sent yet.</div>')
    : '<div class="empty">Donations go into the shared stock (see the Inventory tab), not to one request.</div>';
  const shippedBlock = `<h3 class="panel-title">${isReq ? 'Aid sent' : 'Where it goes'}</h3>${shipped}`;

  $('sheetBody').innerHTML = contact + details + signals + checks + next + shippedBlock;
}

async function saveNote(btn) {
  const { kind, id } = current;
  await withBusy(btn, () => post(apiPath(kind, id) + '/notes', { outcome: $('noteOutcome').value, note: $('noteText').value.trim() }));
  toast('Contact check saved.');
  await reloadDetail();
}

/** Closes the panel and opens the chat with the person behind this request or donation. */
function messagePerson() {
  const c = current.d.contact;
  if (!c || !c.userId) return;
  sheetEl.close();
  show('chat');
  chatPick(c.userId);
}

function showOnMap() {
  const it = current.d.item;
  sheetEl.close();
  if (typeof setMapHidden === 'function') setMapHidden(false);
  map.flyTo([it.lat, it.lng], Math.max(map.getZoom(), 15));
}

sheetEl.addEventListener('click', e => { if (e.target === sheetEl) sheetEl.close(); }); // click on the dimmed area closes it
