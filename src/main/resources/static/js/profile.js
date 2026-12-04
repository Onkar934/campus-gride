'use strict';
$('#pw').onsubmit = async ev => {
  ev.preventDefault();
  if (await attempt(() => api('POST', '/api/profile/password', formData(ev.target)))) { ev.target.reset(); toast('Password changed'); }
};
