'use strict';
// Shared helpers: fetch, toasts, escaping, colours.
const $ = (s, root = document) => root.querySelector(s);
const $$ = (s, root = document) => [...root.querySelectorAll(s)];
const meta = n => $(`meta[name=${n}]`).content;
const CTX = meta('ctx');

/** Reads are GET. Writes are sent as a form (POST, with the real verb in _method); lists repeat the field name. */
async function api(method, path, body) {
  const options = { headers: { 'X-Requested-With': 'fetch' } };
  if (method !== 'GET') {
    const form = new URLSearchParams();
    if (method !== 'POST') form.set('_method', method);
    for (const [key, value] of Object.entries(body || {})) {
      if (value === null || value === undefined) continue;
      (Array.isArray(value) ? value : [value]).forEach(v => form.append(key, v));
    }
    options.method = 'POST';
    options.body = form;
  }
  const res = await fetch(CTX + path, options);
  if (res.status === 401 || res.redirected && res.url.includes('/login')) { location = CTX + '/login'; throw new Error('Please sign in again'); }
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { /* not JSON */ }
  if (!res.ok) throw new Error(data?.error && data.error !== 'Forbidden' ? data.error : res.status === 403 ? 'You do not have permission for this' : `Request failed (${res.status})`);
  return data;
}

function toast(msg, bad) {
  const d = document.createElement('div');
  d.textContent = msg;
  if (bad) d.className = 'bad';
  $('#toast').append(d);
  setTimeout(() => d.remove(), bad ? 7000 : 3500);
}
/** Runs an async action, shows its failure, and reports whether it worked. */
async function attempt(fn) {
  try { await fn(); return true; } catch (e) { toast(e.message, true); return false; }
}
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);

// A class is filled with its course colour (set under Academic data); ink stays dark on every fill.
const fillOf = e => e.color || "#e6deff";
const edgeOf = e => `color-mix(in srgb, ${fillOf(e)} 60%, #1c1a3a)`;
const colourStyle = e => `--fill:${esc(fillOf(e))};--edge:${esc(edgeOf(e))}`;
const titleOf = e => `${e.shortName}${e.batch && !e.shortName.startsWith(e.batch) && /^B\d/.test(e.batch) ? ` ${e.batch}` : ""}`;

const PERIODS = $$('#periods li').map(li => ({ ...li.dataset }));
const DAYS = ($('#cfg')?.dataset.days || '').split(',');
const formData = f => Object.fromEntries(new FormData(f));

document.addEventListener('click', e => { if (e.target.matches('[data-close]')) e.target.closest('dialog').close(); });
$$('[data-color]:not(option)').forEach(el => el.style.cssText += colourStyle({ color: el.dataset.color }));
