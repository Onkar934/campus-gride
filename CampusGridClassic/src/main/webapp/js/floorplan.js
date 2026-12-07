'use strict';
const W = 1000, H = 560, SNAP = 10, MIN = 30;
const cfg = $('#cfg').dataset;
const svg = $('#svg');
const state = { floor: null, day: +cfg.day, period: +cfg.period, rooms: [], busy: {}, selected: null, editing: false, dirty: false };

const NEUTRAL = { LIBRARY: '#e8ecf6', OFFICE: '#ececf4', SEMINAR: '#f0eaf6', CAFETERIA: '#f6efe4', WASHROOM: '#e6eff3', STAIRS: '#e2e2ec', CORRIDOR: '#f6f6fb' };

function buttons(box, labels, key) {
  box.innerHTML = labels.map((l, i) => `<button type="button" data-i="${i}" title="${esc(l.title || '')}">${esc(l.text)}</button>`).join('');
  $$('button', box).forEach(b => b.onclick = () => { state[key] = +b.dataset.i; refresh(); });
}
buttons($('#days'), DAYS.map(d => ({ text: d.slice(0, 3), title: d })), 'day');
buttons($('#slots'), PERIODS.map(p => ({ text: p.label, title: `${p.start}-${p.end}` })), 'period');
$('#tt').onchange = () => refresh();
$('#now').onclick = () => { state.day = +cfg.day; state.period = +cfg.period; refresh(); };
if (cfg.live !== 'true') $('#now').textContent = 'Next slot today';

$$('#lift [data-floor]').forEach(b => b.onclick = () => {
  if (state.dirty && !confirm('Leave without saving the layout?')) return;
  setEditing(false);
  openFloor(b.dataset.floor);
});

async function openFloor(id) {
  state.floor = id;
  state.selected = null;
  $$('#lift [data-floor]').forEach(b => b.setAttribute('aria-pressed', b.dataset.floor === String(id)));
  $('#detail').innerHTML = '<h2>Room details</h2><p class="muted">Select a room on the plan.</p>';
  await attempt(async () => { state.rooms = await api('GET', `/api/floors/${id}/rooms`); state.dirty = false; });
  await refresh();
}

let ticket = 0;
async function refresh() {
  [['#days', state.day], ['#slots', state.period]].forEach(([box, n]) => $$(`${box} button`).forEach((b, i) => b.setAttribute('aria-pressed', i === n)));
  const mine = ++ticket;
  await attempt(async () => {
    const tt = $('#tt').value;
    const busy = await api('GET', `/servlet/occupancy?day=${state.day}&period=${state.period}${tt ? `&tt=${tt}` : ''}`);
    if (mine === ticket) state.busy = busy; // ignore an answer that a newer click has overtaken
  });
  if (mine !== ticket) return;
  draw();
  if (state.selected && !state.editing) showRoom(state.selected);
}

const fit = (s, width, size) => { const max = Math.max(3, Math.floor(width / (size * 0.56))); return s.length > max ? s.slice(0, max - 1) + '…' : s; };

function draw() {
  svg.classList.toggle('editing', state.editing);
  // circulation first so that classrooms are drawn, and clicked, on top of it
  const order = [...state.rooms].sort((a, b) => (a.type === 'CORRIDOR' ? 0 : 1) - (b.type === 'CORRIDOR' ? 0 : 1));
  svg.innerHTML = order.map(r => {
    const e = state.busy[r.id];
    const fill = e ? fillOf(e) : r.teaching ? '#c9f2df' : NEUTRAL[r.type] || '#ececf4';
    const label = `${r.code} ${r.name}, ${r.typeLabel}${r.teaching ? e ? `, in use by ${e.section} for ${e.courseName}` : ', free' : ''}`;
    const x = r.x + 14;
    const w = r.w - 24;
    const lines = [];
    const put = (cls, size, text, y) => { if (y < r.y + r.h - 4) lines.push(`<text class="${cls}" x="${x}" y="${y}">${esc(fit(text, w, size))}</text>`); };
    if (r.type === 'CORRIDOR') put('sub', 20, r.name, r.y + r.h / 2 + 5);
    else {
      put('code', 25, r.teaching ? r.code : r.name, r.y + 34);
      if (r.teaching) {
        put('sub', 20, r.name, r.y + 60); put('sub', 20, `${r.capacity} seats`, r.y + 84);
        put('state', 21, e ? titleOf(e) : 'Free', r.y + 122);
        if (e) { put('sub', 20, e.section, r.y + 148); put('sub', 20, e.faculty, r.y + 173); }
      } else if (r.capacity) put('sub', 20, `${r.capacity} seats`, r.y + 62);
    }
    return `<g class="rm ${state.selected === r.id ? 'sel' : ''}" data-id="${r.id}" tabindex="0" role="button" aria-label="${esc(label)}"><title>${esc(label)}</title>
      <rect class="body" x="${r.x}" y="${r.y}" width="${r.w}" height="${r.h}" fill="${fill}"/>
      ${e ? `<rect x="${r.x + 1}" y="${r.y + 6}" width="7" height="${Math.max(0, r.h - 12)}" style="fill:${edgeOf(e)}"/>` : ''}
      ${lines.join('')}${state.editing ? `<rect class="grip" x="${r.x + r.w - 18}" y="${r.y + r.h - 18}" width="18" height="18"/>` : ''}</g>`;
  }).join('');
}

const roomById = id => state.rooms.find(r => r.id === id);
svg.addEventListener('click', ev => { const g = ev.target.closest('.rm'); if (g) select(+g.dataset.id); });
svg.addEventListener('keydown', ev => {
  const g = ev.target.closest('.rm');
  if (!g) return;
  if (ev.key === 'Enter' || ev.key === ' ') { ev.preventDefault(); select(+g.dataset.id); }
  const step = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[ev.key];
  if (state.editing && step) { // keyboard alternative to dragging; Shift resizes
    ev.preventDefault();
    const r = roomById(+g.dataset.id);
    if (ev.shiftKey) size(r, r.w + step[0] * SNAP, r.h + step[1] * SNAP); else place(r, r.x + step[0] * SNAP, r.y + step[1] * SNAP);
    draw();
    $(`.rm[data-id="${r.id}"]`).focus();
  }
});

function select(id) {
  state.selected = id;
  $$('.rm').forEach(g => g.classList.toggle('sel', +g.dataset.id === id));
  showRoom(id);
}

async function showRoom(id) {
  const r = roomById(id);
  if (!r) return;
  const box = $('#detail');
  const head = `<h2>${esc(r.code)}</h2><p>${esc(r.name)}<br>${esc(r.typeLabel)}${r.capacity ? `, ${r.capacity} seats` : ''}</p>`;
  if (state.editing) {
    box.innerHTML = `${head}<button class="btn danger sm" type="button" id="del">Delete room</button>`;
    $('#del').onclick = async () => {
      if (!confirm(`Delete room ${r.code}? This cannot be undone.`)) return;
      if (await attempt(() => api('DELETE', `/api/floors/rooms/${id}`))) {
        state.rooms = state.rooms.filter(x => x.id !== id);
        state.selected = null;
        box.innerHTML = '<h2>Room details</h2><p class="muted">Select a room on the plan.</p>';
        draw();
      }
    };
    return;
  }
  if (!r.teaching) { box.innerHTML = head; return; }
  await attempt(async () => {
    const tt = $('#tt').value;
    const day = state.day;
    const list = (await api('GET', `/api/floors/rooms/${id}/schedule${tt ? `?tt=${tt}` : ''}`)).filter(e => e.day === day);
    if (state.selected !== id || state.day !== day) return;
    box.innerHTML = `${head}<h3>${DAYS[day]}</h3><div class="slots">${list.map(e => `<div style="${colourStyle(e)}"><strong>${esc(titleOf(e))}</strong>, ${esc(e.courseName)}<br>${PERIODS[e.period].start} to ${PERIODS[e.period + e.length - 1].end}<br>${esc(e.section)}, ${esc(e.faculty)}</div>`).join('') || '<p class="muted">Free all day.</p>'}</div>`;
  });
}

// ------------------------------------------------------------------ free room finder
$('#find').onsubmit = async ev => {
  ev.preventDefault();
  const q = new URLSearchParams({ day: state.day, period: state.period, capacity: ev.target.capacity.value || 0 });
  if (ev.target.type.value) q.set('type', ev.target.type.value);
  if ($('#tt').value) q.set('tt', $('#tt').value);
  await attempt(async () => {
    const list = await api('GET', `/api/floors/free?${q}`);
    $('#found').innerHTML = `<span class="muted">${list.length} free, ${DAYS[state.day]} ${esc(PERIODS[state.period].label)}</span>` +
      list.map(r => `<button type="button" data-f="${r.floorId}" data-r="${r.id}"><strong>${esc(r.code)}</strong>, ${r.capacity} seats<br>${esc(r.place)}</button>`).join('');
    $$('#found button').forEach(b => b.onclick = async () => {
      if (state.dirty && !confirm('Leave without saving the layout?')) return;
      setEditing(false);
      await openFloor(b.dataset.f);
      select(+b.dataset.r);
    });
  });
};

// ------------------------------------------------------------------ layout editor
const clamp = (v, lo, hi) => Math.max(lo, Math.min(hi, v));
const snap = v => Math.round(v / SNAP) * SNAP;
function place(r, x, y) { r.x = clamp(snap(x), 0, W - r.w); r.y = clamp(snap(y), 0, H - r.h); state.dirty = true; }
function size(r, w, h) { r.w = clamp(snap(w), MIN, W - r.x); r.h = clamp(snap(h), MIN, H - r.y); state.dirty = true; }

function setEditing(on) {
  if (!$('#edit')) return;
  state.editing = on;
  if (!on) state.dirty = false;
  $('#save').hidden = $('#add').hidden = !on;
  $('#edit').textContent = on ? 'Cancel editing' : 'Edit layout';
  draw();
  if (state.selected) showRoom(state.selected); // swaps the delete button for the schedule, or back
}

if ($('#edit')) {
  $('#edit').onclick = async () => {
    if (!state.editing) { setEditing(true); return; }
    if (state.dirty && !confirm('Discard your layout changes?')) return;
    setEditing(false);
    openFloor(state.floor);
  };
  $('#save').onclick = async () => {
    const box = state.rooms.map(({ id, x, y, w, h }) => `${id}:${x}:${y}:${w}:${h}`);
    if (await attempt(() => api('PUT', `/api/floors/${state.floor}/layout`, { box }))) { toast('Layout saved'); setEditing(false); }
  };
  $('#add').onclick = () => { $('#roomForm').reset(); $('#dlg').showModal(); };
  $('#roomForm').onsubmit = async ev => {
    ev.preventDefault();
    const f = formData(ev.target);
    await attempt(async () => {
      const r = await api('POST', `/api/floors/${state.floor}/rooms`, { ...f, capacity: +f.capacity });
      state.rooms.push(r);
      $('#dlg').close();
      draw();
      select(r.id);
      toast('Room added. Drag it into place, then save the layout.');
    });
  };
  const point = ev => new DOMPoint(ev.clientX, ev.clientY).matrixTransform(svg.getScreenCTM().inverse());
  let grab = null;
  svg.addEventListener('pointerdown', ev => {
    const g = ev.target.closest('.rm');
    if (!state.editing || !g) return;
    const r = roomById(+g.dataset.id);
    const p = point(ev);
    grab = { r, resize: ev.target.classList.contains('grip'), p, from: { ...r } };
    select(r.id);
    svg.setPointerCapture(ev.pointerId);
  });
  svg.addEventListener('pointermove', ev => {
    if (!grab) return;
    const p = point(ev);
    const dx = p.x - grab.p.x, dy = p.y - grab.p.y;
    if (grab.resize) size(grab.r, grab.from.w + dx, grab.from.h + dy); else place(grab.r, grab.from.x + dx, grab.from.y + dy);
    draw();
  });
  const drop = () => { grab = null; };
  svg.addEventListener('pointerup', drop);
  svg.addEventListener('pointercancel', drop);
  addEventListener('beforeunload', ev => { if (state.dirty) ev.preventDefault(); });
}

setInterval(() => { if (!state.editing && !document.hidden && state.floor) refresh(); }, 30000);
const firstFloor = $('#lift [data-floor]');
if (firstFloor) openFloor(firstFloor.dataset.floor);
