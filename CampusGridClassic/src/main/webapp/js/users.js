'use strict';
const dlg = $('#dlg');
const form = $('#form');
const label = (name, id) => id == null ? '' : [...form[name].options].find(o => o.value === String(id))?.textContent ?? '';
let users = [];
let current = null;

async function load() {
  await attempt(async () => {
    users = await api('GET', '/api/users');
    $('#list').innerHTML = `<table class="list"><thead><tr><th>Name</th><th>Username</th><th>Role</th><th>Linked to</th><th>Sign-in</th><th></th></tr></thead><tbody>${users.map(u => {
      const opt = [...form.role.options].find(o => o.value === String(u.role));
      return `<tr><td><strong>${esc(u.fullName)}</strong></td><td>${esc(u.username)}</td><td><span class="chip" style="--c:${esc(opt.dataset.color)}">${esc(opt.textContent)}</span></td>
        <td>${esc([label('department', u.department), label('faculty', u.faculty), label('section', u.section)].filter(Boolean).join(', '))}</td>
        <td>${u.enabled ? 'Allowed' : 'Disabled'}</td><td class="act"><button class="btn soft sm" data-id="${u.id}">Edit</button></td></tr>`;
    }).join('')}</tbody></table>`;
    $$('#list [data-id]').forEach(b => b.onclick = () => open(users.find(u => u.id === +b.dataset.id)));
  });
}
function open(u) {
  current = u;
  form.reset();
  $('h2', form).textContent = u ? 'Edit user' : 'Add user';
  form.password.required = !u;
  form.password.placeholder = u ? 'Leave empty to keep the current one' : '';
  if (u) {
    ['username', 'fullName', 'role', 'department', 'faculty', 'section'].forEach(k => form[k].value = u[k] ?? '');
    form.enabled.checked = u.enabled;
  }
  dlg.showModal();
}
$('#new').onclick = () => open(null);
form.onsubmit = async ev => {
  ev.preventDefault();
  const f = formData(form);
  const id = v => v ? +v : null;
  const body = { username: f.username, fullName: f.fullName, password: f.password, enabled: form.enabled.checked, role: id(f.role), department: id(f.department), faculty: id(f.faculty), section: id(f.section) };
  if (await attempt(() => api(current ? 'PUT' : 'POST', `/api/users${current ? `/${current.id}` : ''}`, body))) { dlg.close(); toast('Saved'); load(); }
};
load();
