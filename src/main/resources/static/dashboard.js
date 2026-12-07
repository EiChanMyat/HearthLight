/* Admin only: the Dashboard tab. All the numbers come from one call (/api/admin/dashboard); the charts are plain HTML bars,
   so they work with a screen reader, in dark mode and in print without any chart library. */

/** 2.5 -> "2.5 hours", 0.4 -> "24 minutes", 72 -> "3 days". */
function fmtHours(h) {
  if (h == null) return 'No data yet';
  if (h < 1) return Math.max(1, Math.round(h * 60)) + ' minutes';
  if (h < 48) return (Math.round(h * 10) / 10) + ' hours';
  return (Math.round(h / 2.4) / 10) + ' days';
}

const plural = (n, one, many) => n === 1 ? `1 ${one}` : `${n} ${many}`;
const kpi = (label, value, note) => `<div class="kpi"><div class="kpi-v">${value}</div><div class="kpi-l">${label}</div>${note ? `<div class="kpi-n">${note}</div>` : ''}</div>`;

/** Horizontal bars: rows are [label, value]. Every bar is scaled to the largest value. */
function hbars(rows, max, cls = '') {
  const top = max || Math.max(1, ...rows.map(r => r[1]));
  return `<div class="hbars">${rows.map(([label, v]) => `<div class="hbar"><span class="hb-label">${esc(label)}</span>
    <span class="hb-track"><span class="hb-fill ${cls}" style="width:${Math.round(v / top * 100)}%"></span></span><span class="hb-val">${v}</span></div>`).join('')}</div>`;
}

function stockBars(rows) {
  const top = Math.max(1, ...rows.map(r => r.received));
  return `<div class="hbars">${rows.map(r => `<div class="hbar"><span class="hb-label">${esc(cap(r.category))}</span>
    <span class="hb-track"><span class="hb-fill" style="width:${Math.round(r.inStock / top * 100)}%"></span><span class="hb-fill sent" style="width:${Math.round(r.sent / top * 100)}%"></span></span>
    <span class="hb-val">${r.inStock} / ${r.received}</span></div>`).join('')}</div>
    <div class="legend"><span><i class="lg"></i>In stock</span><span><i class="lg sent"></i>Sent out</span><span class="soft">Numbers: in stock / received</span></div>`;
}

function dayBars(days) {
  const top = Math.max(1, ...days.map(d => d.count));
  const total = days.reduce((n, d) => n + d.count, 0);
  return `<div class="cols" role="img" aria-label="New requests per day over the last ${days.length} days, ${total} in total">${days.map(d => {
    const dt = new Date(d.date + 'T12:00:00');
    return `<div class="col" title="${esc(d.date)}: ${d.count}"><span class="col-v">${d.count || ''}</span>
      <span class="col-bar" style="height:${Math.round(d.count / top * 100)}%"></span><span class="col-l">${dt.getDate()}</span></div>`;
  }).join('')}</div>`;
}

async function loadDashboard() {
  const d = await api('/api/admin/dashboard');
  const t = d.totals, tm = d.timing;
  const kpis = [
    kpi('Open requests', t.open, `${plural(t.requests, 'request', 'requests')} in total`),
    kpi('People waiting', t.peopleWaiting, 'In submitted or verified requests'),
    kpi('People reached', t.peopleReached, `${plural(t.delivered, 'request', 'requests')} delivered`),
    kpi('Items in stock', t.itemsInStock, `${t.itemsReceived} received, ${t.itemsSent} sent out`),
    kpi('Time to first aid', fmtHours(tm.hoursToFirstAid), tm.firstAidCount ? `Average of ${plural(tm.firstAidCount, 'request', 'requests')}` : 'No aid sent yet'),
    kpi('Time to delivery', fmtHours(tm.hoursToDelivered), tm.deliveredCount ? `Average of ${plural(tm.deliveredCount, 'request', 'requests')}` : 'Nothing delivered yet')
  ].join('');
  const sit = Object.entries(d.requestsBySituation).map(([k, v]) => [cap(k), v]);
  const st = Object.entries(d.requestsByStatus).map(([k, v]) => [stLabel(k), v]);
  $('dash').innerHTML = `<div class="kpis">${kpis}</div>
    <div class="charts">
      <section class="chartcard"><h3>Stock by category</h3>${stockBars(d.stock)}</section>
      <section class="chartcard"><h3>Requests by situation</h3>${hbars(sit)}</section>
      <section class="chartcard"><h3>Requests by status</h3>${hbars(st, 0, 'alt')}</section>
      <section class="chartcard"><h3>New requests per day</h3>${dayBars(d.requestsPerDay)}</section>
    </div>`;
}
