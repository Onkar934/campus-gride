'use strict';
const cfg = $('#cfg').dataset;
const params = new URLSearchParams(location.search);
let view = null;
let entries = [];
let drag = null;

if (params.get('tt')) $('#tt').value = params.get('tt');
$$('#views button').forEach(b => b.onclick = () => setView(b.dataset.view));
['section', 'faculty', 'room'].forEach(v => {
  const s = $(`#l-${v} select`);
  if (cfg[v] && [...s.options].some(o => o.value === cfg[v])) s.value = cfg[v];
  s.onchange = load;
});
$('#tt').onchange = load;

const editable = e => cfg.edit === 'true' && $('#tt').selectedOptions[0]?.dataset.status !== 'ARCHIVED'
  && (!cfg.dept || String(e.sectionDeptId) === cfg.dept);

function setView(v) {
  view = v;
  $$('#views button').forEach(b => b.setAttribute('aria-pressed', b.dataset.view === v));
  ['section', 'faculty', 'room'].forEach(x => $(`#l-${x}`).hidden = x !== v);
  load();
}

async function load() {
  const id = $(`#l-${view} select`).value;
  const tt = $('#tt').value;
  if ($('#csv')) $('#csv').href = `${CTX}/servlet/export?view=${view}&id=${id}&tt=${tt}`;
  if (!tt) { $('#grid').innerHTML = '<p class="empty">No timetable is published yet.</p>'; return; }
  await attempt(async () => { entries = await api('GET', `/api/timetable/${view}/${id}?tt=${tt}`); draw(); });
}

const clock = t => { const [h, m] = t.split(':').map(Number); return `${h % 12 || 12}.${String(m).padStart(2, '0')} ${h < 12 ? 'AM' : 'PM'}`; };

function heading() {
  const o = $(`#l-${view} select`).selectedOptions[0];
  if (view === 'section') return [`Program: ${o.dataset.program}`, `Sem: ${o.dataset.sem}`, `Div: ${o.dataset.div}`];
  return [`${view === 'faculty' ? 'Faculty' : 'Room'}: ${o.textContent}`];
}

/** Laid out like the printed college sheet: start times on top, breaks merged down the whole week. */
function draw() {
  const cols = PERIODS.map(p => `<col>${p.brk ? '<col class="brk">' : ''}`).join('');
  const heads = PERIODS.map(p => `<th scope="col">${clock(p.start)}</th>${p.brk ? `<th scope="col">${clock(p.end)}</th>` : ''}`).join('');
  const rows = DAYS.map((name, d) => {
    const today = entries.filter(e => e.day === d);
    let tds = '';
    for (let p = 0; p < PERIODS.length; p++) {
      const here = today.filter(e => e.period === p); // several when batches or electives run side by side
      const len = here.length ? Math.max(...here.map(e => e.length)) : 1;
      const halfDayOff = today.length && !here.length && (p >= lunchAt ? !today.some(e => e.period >= lunchAt) : !today.some(e => e.period < lunchAt));
      tds += `<td data-d="${d}" data-p="${p}" colspan="${len}" class="${halfDayOff ? 'off' : ''}">${here.length ? block(here) : ''}</td>`;
      p += len - 1;
      if (PERIODS[p]?.brk && d === 0) tds += `<td class="brk" rowspan="${DAYS.length}"><span>${[...PERIODS[p].brk].map(c => `<i>${c === ' ' ? '&nbsp;' : esc(c)}</i>`).join('')}</span></td>`;
    }
    return `<tr><th scope="row">${name}</th>${tds}</tr>`;
  }).join('');
  $('#grid').innerHTML = `<div class="sheet-head">${heading().map(h => `<span>${esc(h)}</span>`).join('')}</div>
    <table class="tt"><colgroup><col class="day">${cols}</colgroup><thead><tr><th class="corner">Day/Time</th>${heads}</tr></thead><tbody>${rows}</tbody></table>`;
  $$('.cls').forEach(wire);
}
/** Index of the first period after the last break of the day (lunch). */
const lunchAt = PERIODS.reduce((at, p, i) => p.brk ? i + 1 : at, 0);

function block(list) {
  const parts = [...list].sort((a, b) => (a.batch || '').localeCompare(b.batch || ''));
  return `<div class="cell" style="background:${esc(fillOf(parts[0]))}">${parts.map(e => {
    const who = { section: e.faculty, faculty: e.section, room: `${e.section}, ${e.faculty}` }[view];
    return `<button type="button" class="cls" data-id="${e.id}" draggable="${editable(e)}" title="${esc(e.courseName)}"><b>${esc(titleOf(e))}${view === 'room' ? '' : ` ${esc(e.room)}`}</b><small>${esc(who)}</small></button>`;
  }).join('')}</div>`;
}


function wire(el) {
  const e = entries.find(x => x.id === +el.dataset.id);
  el.onclick = () => openDialog(e);
  if (!editable(e)) return;
  el.ondragstart = ev => {
    ev.dataTransfer.effectAllowed = 'move';
    ev.dataTransfer.setData('text/plain', e.id);
    const mine = drag = { entry: e, options: null };
    api('GET', `/api/entries/${e.id}/options`).then(o => { if (drag === mine) { mine.options = o; paint(); } }).catch(x => toast(x.message, true));
  };
  el.ondragend = () => { drag = null; $$('td').forEach(td => td.classList.remove('can', 'cannot', 'over')); };
}

function paint() {
  $$('td[data-d]').forEach(td => {
    const o = drag.options.find(x => x.day === +td.dataset.d && x.period === +td.dataset.p);
    td.classList.toggle('can', o.reasons.length === 0);
    td.classList.toggle('cannot', o.reasons.length > 0);
    td.title = o.reasons.join('. ');
  });
}

const grid = $('#grid');
grid.addEventListener('dragover', ev => {
  const td = ev.target.closest('td[data-d]');
  $$('td.over').forEach(x => x !== td && x.classList.remove('over'));
  if (!td || !drag) return;
  ev.preventDefault();
  if (td.classList.contains('can')) td.classList.add('over');
});
grid.addEventListener('drop', ev => {
  const td = ev.target.closest('td[data-d]');
  if (!td || !drag) return;
  ev.preventDefault();
  move(drag.entry, +td.dataset.d, +td.dataset.p, null);
});

async function move(e, day, period, roomId) {
  if (day === e.day && period === e.period && !roomId) return;
  const ok = await attempt(async () => {
    const m = await api('POST', `/api/entries/${e.id}/move`, { day, period, roomId });
    toast(`${titleOf(m)} is now ${DAYS[m.day]} ${PERIODS[m.period].label}, room ${m.room}`);
  });
  if (ok) load();
}

async function openDialog(e) {
  const dlg = $('#dlg');
  const last = PERIODS[e.period + e.length - 1];
  dlg.innerHTML = `<h2>${esc(e.courseName)}</h2>
    <p>${esc(e.courseCode)}, ${DAYS[e.day]} ${PERIODS[e.period].start} to ${last.end}<br>${esc(e.section)}${e.batch ? ` (${esc(e.batch)})` : ""} with ${esc(e.faculty)}<br>Room ${esc(e.room)}, ${esc(e.place)}</p>${e.parallelGroup ? "<p class=\"muted\">Held in parallel: the classes beside it move with it.</p>" : ""}
    <form></form><div class="row" style="margin-top:14px"><button class="btn soft" type="button" data-close>Close</button></div>`;
  dlg.showModal();
  if (!editable(e)) return;
  await attempt(async () => {
    const options = (await api('GET', `/api/entries/${e.id}/options`)).filter(o => o.reasons.length === 0);
    const form = $('form', dlg);
    form.innerHTML = `<label>Move to<select name="slot">${options.map((o, i) => `<option value="${i}" ${o.day === e.day && o.period === e.period ? 'selected' : ''}>${DAYS[o.day]} ${esc(PERIODS[o.period].label)} (${PERIODS[o.period].start})</option>`).join('')}</select></label>
      <label>Room<select name="room"></select></label><div class="row"><button class="btn go">Move class</button></div>`;
    const rooms = () => {
      form.room.innerHTML = options[form.slot.value].rooms.map(r => `<option value="${r.id}" ${r.id === e.roomId ? 'selected' : ''}>${esc(r.code)} (${r.capacity} seats)</option>`).join('');
    };
    form.slot.onchange = rooms;
    rooms();
    form.onsubmit = ev => {
      ev.preventDefault();
      const o = options[form.slot.value];
      dlg.close();
      move(e, o.day, o.period, +form.room.value);
    };
  });
}

const first = cfg.faculty && $('#views [data-view=faculty]') ? 'faculty' : $('#views button')?.dataset.view;
if (first) setView(first);
else grid.innerHTML = '<p class="empty">Your account is not linked to a section or faculty member. Ask an administrator to link it.</p>';
