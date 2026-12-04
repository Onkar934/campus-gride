'use strict';
const fac = $('#fac');
let blocked = new Set();

function draw() {
  $('#grid').innerHTML = `<table class="avail"><thead><tr><th></th>${PERIODS.map(p => `<th>${esc(p.label)}<br><span class="muted">${p.start}</span></th>`).join('')}</tr></thead><tbody>${DAYS.map((n, d) =>
    `<tr><th scope="row">${n}</th>${PERIODS.map((_, p) => { const k = `${d}-${p}`; const b = blocked.has(k); return `<td><button type="button" data-k="${k}" aria-pressed="${b}">${b ? 'Blocked' : 'Available'}</button></td>`; }).join('')}</tr>`).join('')}</tbody></table>`;
  $$('#grid button').forEach(b => b.onclick = () => {
    const on = !blocked.has(b.dataset.k);
    blocked[on ? 'add' : 'delete'](b.dataset.k);
    b.setAttribute('aria-pressed', on);
    b.textContent = on ? 'Blocked' : 'Available';
  });
}
async function load() {
  await attempt(async () => {
    blocked = new Set((await api('GET', `/api/availability/${fac.value}`)).map(s => `${s.day}-${s.period}`));
    draw();
  });
}
if (fac) {
  fac.onchange = load;
  $('#save').onclick = async () => {
    const body = [...blocked].map(k => k.split('-').map(Number)).map(([day, period]) => ({ day, period }));
    if (await attempt(() => api('PUT', `/api/availability/${fac.value}`, body))) toast('Availability saved. It applies to the next draft.');
  };
  load();
}
