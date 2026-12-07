'use strict';
const form = $('#gen');
if (form) form.onsubmit = async ev => {
  ev.preventDefault();
  const btn = $('button', form);
  btn.disabled = true;
  btn.textContent = 'Generating...';
  await attempt(async () => {
    const r = await api('POST', '/api/generate', { name: form.name.value });
    const list = a => `<ul>${a.map(x => `<li>${esc(x)}</li>`).join('')}</ul>`;
    const html = `<div class="note ${r.unplaced.length ? 'bad' : 'good'}">Placed ${r.placed} of ${r.total} classes in ${(r.tookMs / 1000).toFixed(1)} s, quality ${r.quality} out of 100.
      ${r.unplaced.length ? `<br>Could not place:${list(r.unplaced)}` : ''}${r.warnings.length ? `<br>Check these:${list(r.warnings)}` : ''}</div>`;
    try { sessionStorage.setItem('report', html); } catch { /* the version list still shows the result */ }
    location.reload();
  });
  btn.disabled = false;
  btn.textContent = 'Generate draft';
};
try {
  $('#report').innerHTML = sessionStorage.getItem('report') || '';
  sessionStorage.removeItem('report');
} catch { /* storage unavailable */ }

$$('[data-publish]').forEach(b => b.onclick = async () => {
  if (!confirm('Publish this timetable? Everyone will see it, and the current one is archived.')) return;
  if (await attempt(() => api('POST', `/api/drafts/${b.dataset.publish}/publish`))) location.reload();
});
$$('[data-delete]').forEach(b => b.onclick = async () => {
  if (!confirm('Delete this version? This cannot be undone.')) return;
  if (await attempt(() => api('DELETE', `/api/drafts/${b.dataset.delete}`))) location.reload();
});
