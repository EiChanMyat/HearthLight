/* Chat between coordinators and donors or requesters. Loaded after shared.js.
   A donor or requester has one chat, with the coordinators. A coordinator sees a list of everyone and picks one. */
const chat = { lastId: 0, peer: null, gen: 0, poll: null, threads: [] };

/** A quiet GET for background refreshes: no error pop-ups if the network drops for a moment. */
async function quiet(path) {
  try {
    const r = await fetch(path, { headers: { Authorization: 'Bearer ' + Auth.token } });
    return r.ok ? await r.json() : null;
  } catch (e) { return null; }
}

const chatBase = () => isCoord ? `/api/admin/chat/${chat.peer}` : '/api/chat';
const chatWhen = iso => new Date(iso).toLocaleString([], { dateStyle: 'short', timeStyle: 'short' });

function chatBubble(m) {
  const side = m.fromCoordinator === isCoord ? 'me' : 'them'; // my side of the conversation sits on the right
  const auto = m.senderId == null && m.fromCoordinator;       // an automatic update from Hearthlight, not a person
  const who = auto ? 'Hearthlight (automatic update)'
    : m.senderId === ME.id ? 'You' : esc(m.senderName) + (m.fromCoordinator ? ' (coordinator)' : '');
  return `<div class="cmsg ${side}${auto ? ' auto' : ''}"><div class="bubble">${esc(m.body)}</div><div class="when">${who} &middot; ${chatWhen(m.createdAt)}</div></div>`;
}

async function chatLoad(reset) {
  if (isCoord && !chat.peer) return;
  const log = $('chatLog');
  if (reset) { chat.gen++; chat.lastId = 0; log.innerHTML = ''; }
  const gen = chat.gen;
  const list = await quiet(`${chatBase()}/messages?after=${chat.lastId}`);
  if (!list || gen !== chat.gen) return; // failed, or the person switched to another conversation meanwhile
  if (!list.length) {
    if (reset) log.innerHTML = `<div class="empty">No messages yet. ${isCoord ? 'Write the first one below.' : 'Ask a question or share an update, and a coordinator will reply here.'}</div>`;
    return;
  }
  const nearEnd = log.scrollHeight - log.scrollTop - log.clientHeight < 80;
  const empty = log.querySelector('.empty'); if (empty) empty.remove();
  log.insertAdjacentHTML('beforeend', list.map(chatBubble).join(''));
  chat.lastId = list[list.length - 1].id;
  if (reset || nearEnd) log.scrollTop = log.scrollHeight;
  chatBadge();
}

async function chatSend(btn) {
  const box = $('chatText'), text = box.value.trim();
  if (!text || (isCoord && !chat.peer)) return;
  await withBusy(btn, async () => { await post(`${chatBase()}/messages`, { text }); box.value = ''; });
  await chatLoad(false);
  box.focus();
}

/** Coordinators: the list of donors and requesters, newest conversation first. */
async function chatThreads() {
  const list = await quiet('/api/admin/chat/threads');
  if (!list) return;
  chat.threads = list;
  $('threadList').innerHTML = list.map(t => `<button type="button" class="thread" aria-current="${t.userId === chat.peer}" onclick="chatPick(${t.userId})">
    <span class="thread-top"><b>${esc(t.name)}</b><span class="chip">${esc(cap(t.role))}</span>${t.unread ? `<span class="nav-badge">${t.unread}</span>` : ''}</span>
    <span class="thread-last">${t.lastText ? esc(t.lastText) : 'No messages yet'}</span></button>`).join('')
    || '<div class="empty">No donors or requesters have signed up yet.</div>';
}

async function chatPick(id) {
  chat.peer = id;
  if (!chat.threads.some(x => x.userId === id)) await chatThreads(); // opened from a details panel before the list was loaded
  const t = chat.threads.find(x => x.userId === id);
  $('chatHead').textContent = t ? `${t.name} (${cap(t.role)})` : 'Conversation';
  $('chatForm').hidden = false;
  await chatLoad(true);
  chatThreads();
  $('chatText').focus();
}

/** The red dot on the Messages button: how many messages are waiting to be read. */
async function chatBadge() {
  const el = $('chatBadge');
  const r = el && await quiet(isCoord ? '/api/admin/chat/unread' : '/api/chat/unread');
  if (!r) return;
  el.textContent = r.unread > 99 ? '99+' : r.unread;
  el.hidden = !r.unread;
}

function chatStop() { clearInterval(chat.poll); chat.poll = null; }

/** Called by the page whenever the person switches section. */
function chatTab(name) {
  chatStop();
  if (name === 'chat') {
    if (isCoord) { chatThreads(); if (chat.peer) chatLoad(true); } else chatLoad(true);
    chat.poll = setInterval(() => {
      if (document.hidden) return;
      chatLoad(false);
      if (isCoord) chatThreads();
    }, 4000);
  }
  chatBadge();
}

// Enter sends, Shift+Enter makes a new line (and Enter while typing with an input method is left alone).
document.addEventListener('keydown', e => {
  if (e.target.id === 'chatText' && e.key === 'Enter' && !e.shiftKey && !e.isComposing) { e.preventDefault(); $('chatSend').click(); }
});
chatBadge();
setInterval(() => { if (tab !== 'chat') chatBadge(); }, 15000);
