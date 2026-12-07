'use strict';
// One screen for every kind of academic data, described by this schema.
const type = $('#cfg').dataset.type;
const roomTypes = onlyTeaching => [...$('#roomTypes').options].filter(o => !onlyTeaching || o.dataset.teaching === 'true').map(o => ({ id: o.value, label: o.textContent }));
const T = (key, label, max) => ({ key, label, kind: 'text', max });
const N = (key, label, min, max, def) => ({ key, label, kind: 'number', min, max, def });
const R = (key, label, from) => ({ key, label, kind: 'ref', from });
const SCHEMA = {
  departments: ['Departments', [T('code', 'Code', 10), T('name', 'Name', 80), { key: 'color', label: 'Colour', kind: 'color' }]],
  buildings: ['Buildings', [T('code', 'Code', 10), T('name', 'Name', 80)]],
  floors: ['Floors', [R('building', 'Building', 'buildings'), N('level', 'Level', 0, 50, 0), T('name', 'Name', 60)]],
  rooms: ['Rooms', [T('code', 'Code', 20), T('name', 'Name', 60), { key: 'type', label: 'Type', kind: 'list', options: roomTypes(false) }, N('capacity', 'Seats', 0, 2000, 60), R('floor', 'Floor', 'floors')]],
  faculty: ['Faculty', [T('code', 'Code', 20), T('name', 'Name', 80), R('department', 'Department', 'departments'), N('maxPerDay', 'Max periods a day', 1, 12, 5), N('maxPerWeek', 'Max periods a week', 1, 60, 18)]],
  sections: ['Sections', [T('name', 'Name', 20), R('department', 'Department', 'departments'), N('semester', 'Semester', 1, 12, 1), { key: 'division', label: 'Division', kind: 'text', max: 10, optional: true }, N('strength', 'Students', 1, 1000, 60)]],
  courses: ['Courses', [T('code', 'Code', 15), T('name', 'Name', 80), T('shortName', 'Short name', 30), { key: 'color', label: 'Colour', kind: 'color' }, R('department', 'Department', 'departments'), N('sessionsPerWeek', 'Classes a week', 1, 10, 3), N('blockLength', 'Periods per class', 1, 4, 1), { key: 'roomType', label: 'Room type', kind: 'list', options: roomTypes(true) }]],
  offerings: ['Teaching assignments', [R('section', 'Section', 'sections'), R('course', 'Course', 'courses'), R('faculty', 'Faculty', 'faculty'),
    { key: 'batch', label: 'Batch or option', kind: 'text', max: 10, optional: true }, { ...N('groupSize', 'Students (empty = all)', 1, 1000), optional: true },
    { key: 'parallelGroup', label: 'Held together with (same label)', kind: 'text', max: 30, optional: true }]],
  periods: ['Periods', [T('label', 'Label', 10), { key: 'startTime', label: 'Starts', kind: 'time' }, { key: 'endTime', label: 'Ends', kind: 'time' }, { key: 'breakAfter', label: 'Break afterwards', kind: 'text', max: 30, optional: true }]],
};
const [, fields] = SCHEMA[type];
let rows = [];

$('#tabs').innerHTML = Object.entries(SCHEMA).map(([k, [label]]) => `<button type="button" data-k="${k}" aria-pressed="${k === type}">${label}</button>`).join('');
$$('#tabs button').forEach(b => b.onclick = () => location = `${CTX}/manage/${b.dataset.k}`);
$('#new').hidden = type === 'periods';
$('#new').onclick = () => edit(null);

async function load() {
  await attempt(async () => {
    const refs = fields.filter(f => f.kind === 'ref');
    const [list, ...options] = await Promise.all([api('GET', `/api/master/${type}`), ...refs.map(f => api('GET', `/api/master/${f.from}`))]);
    refs.forEach((f, i) => f.options = options[i].map(o => ({ id: o.id, label: o.label || (o.code && f.from === 'courses' ? `${o.code} ${o.name}` : o.name) })));
    rows = list;
    draw();
  });
}

function show(f, v) {
  if (f.kind === 'color') return `<span class="swatch" style="background:${esc(v)}"></span>${esc(v)}`;
  if (f.options) return esc(f.options.find(o => String(o.id) === String(v))?.label ?? v);
  return esc(v);
}

function draw() {
  if (!rows.length) { $('#list').innerHTML = '<p class="empty">Nothing here yet. Use Add to create the first one.</p>'; return; }
  $('#list').innerHTML = `<table class="list"><thead><tr>${fields.map(f => `<th>${f.label}</th>`).join('')}<th></th></tr></thead><tbody>${rows.map(r =>
    `<tr>${fields.map(f => `<td class="${f.kind === 'number' ? 'num' : ''}">${show(f, r[f.key])}</td>`).join('')}<td class="act">
      <button class="btn soft sm" data-edit="${r.id}">Edit</button>${type === 'periods' ? '' : ` <button class="btn danger sm" data-del="${r.id}">Delete</button>`}</td></tr>`).join('')}</tbody></table>`;
  $$('[data-edit]').forEach(b => b.onclick = () => edit(rows.find(r => r.id === +b.dataset.edit)));
  $$('[data-del]').forEach(b => b.onclick = async () => {
    if (!confirm('Delete this record? This cannot be undone.')) return;
    if (await attempt(() => api('DELETE', `/api/master/${type}/${b.dataset.del}`))) { toast('Deleted'); load(); }
  });
}

function input(f, v) {
  const req = f.optional ? '' : 'required';
  if (f.options) return `<select name="${f.key}" ${req}>${f.options.map(o => `<option value="${esc(o.id)}" ${String(o.id) === String(v) ? 'selected' : ''}>${esc(o.label)}</option>`).join('')}</select>`;
  const val = v ?? f.def ?? (f.kind === 'color' ? '#8a1f3d' : '');
  const limits = f.kind === 'number' ? `min="${f.min}" max="${f.max}"` : f.max ? `maxlength="${f.max}"` : '';
  return `<input name="${f.key}" type="${f.kind}" value="${esc(val)}" ${limits} ${req}>`;
}

function edit(r) {
  const dlg = $('#dlg');
  dlg.innerHTML = `<form><h2>${r ? 'Edit' : 'Add'}</h2>${fields.map(f => `<label>${f.label}${input(f, r?.[f.key])}</label>`).join('')}
    <div class="row"><button class="btn soft" type="button" data-close>Cancel</button><button class="btn">Save</button></div></form>`;
  $('form', dlg).onsubmit = async ev => {
    ev.preventDefault();
    const body = formData(ev.target);
    if (await attempt(() => api(r ? 'PUT' : 'POST', `/api/master/${type}${r ? `/${r.id}` : ''}`, body))) { dlg.close(); toast('Saved'); load(); }
  };
  dlg.showModal();
}
load();
