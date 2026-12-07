'use strict';
$$('[data-perm]').forEach(box => box.onchange = async () => {
  const mine = $$(`[data-role="${box.dataset.role}"]`);
  const ok = await attempt(() => api('PUT', `/api/roles/${box.dataset.role}`, { perm: mine.filter(x => x.checked).map(x => x.dataset.perm) }));
  if (ok) toast('Permission saved'); else box.checked = !box.checked;
});
