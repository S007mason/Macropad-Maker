const dlg = () => document.getElementById('dialog');

export function openDialog(html, mount) {
  const d = dlg();
  d.innerHTML = html;
  d.querySelectorAll('[data-close]').forEach((b) => b.addEventListener('click', () => d.close()));
  mount?.(d);
  if (!d.open) d.showModal();
  return d;
}
export const closeDialog = () => dlg().open && dlg().close();

export function toast(msg, kind = 'info') {
  const t = Object.assign(document.createElement('div'), { className: `toast ${kind}`, textContent: msg });
  t.setAttribute('role', 'status');
  document.body.appendChild(t);
  setTimeout(() => t.remove(), 4200);
}
