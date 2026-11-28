import { api, getToken, setToken, downloadBlob } from './services/api.js';
import { defaultParams } from './models/defaults.js';
import { clone, merge, esc } from './utils/path.js';
import { renderForm } from './editor/form.js';
import { Viewer } from './viewer3d/viewer.js';
import { renderViewBar, renderInfo } from './components/panels.js';
import { openDialog, closeDialog, toast } from './components/dialog.js';

const $ = (s) => document.querySelector(s);
const state = { params: defaultParams(), project: null, generation: null, dirty: false, user: null, catalog: null };
let viewer;

export async function start() {
  state.user = JSON.parse(localStorage.getItem('mm_user') || 'null');
  viewer = new Viewer($('#viewport'));
  renderViewBar($('#viewbar'), viewer);
  $('#actions').addEventListener('click', onAction);
  $('#download').addEventListener('change', onDownloadSelect);
  $('#account').addEventListener('click', onAccount);
  refresh(true);
  if (!getToken()) authDialog();
  else api.catalog().then((c) => { state.catalog = c; refresh(true); }).catch((e) => e.status === 401 && logoutLocal());
}

function refresh(form = false) {
  if (form) renderForm($('#left'), state, { catalog: state.catalog, onChange: (full) => { state.dirty = true; refresh(full); } });
  renderInfo($('#right'), state);
  const g = state.generation;
  $('[data-act=export]').disabled = !g;
  const sel = $('#download');
  sel.disabled = !g;
  sel.innerHTML = '<option value="">Descargar…</option>' + (g?.files || []).filter((f) => !f.name.startsWith('_'))
    .map((f) => `<option value="${esc(f.name)}">${esc(f.name)}</option>`).join('');
  $('#account').innerHTML = state.user
    ? `<span>${esc(state.user.displayName)}</span><button data-acc="logout">Cerrar sesión</button>`
    : '<button data-acc="login">Iniciar sesión</button>';
}

async function guard(fn) {
  try { return await fn(); } catch (e) {
    if (e.status === 401) { logoutLocal(); authDialog(); }
    toast(e.message || 'Error', 'error');
  }
}

function onAction(e) {
  const act = e.target.closest('button')?.dataset.act;
  if (!act) return;
  ({ new: newProject, save: saveProject, load: loadDialog, generate, export: exportZip }[act])?.();
}

function newProject() {
  if (state.dirty && !confirm('Hay cambios sin guardar. ¿Empezar un diseño nuevo?')) return;
  Object.assign(state, { params: defaultParams(), project: null, generation: null, dirty: false });
  refresh(true);
}

function requireLogin() {
  if (getToken()) return true;
  authDialog();
  return false;
}

async function generate() {
  if (!requireLogin()) return;
  const busy = $('#busy');
  busy.hidden = false;
  $('[data-act=generate]').disabled = true;
  await guard(async () => {
    const res = await api.generate({ projectId: state.project?.id ?? null, params: state.params });
    if (!res.ok) {
      state.generation = { checks: res.checks, files: [], meta: null, partial: true };
      refresh();
      return toast('El diseño tiene errores: revisa el panel derecho', 'error');
    }
    const url = (n) => res.files.find((f) => f.name === n).url;
    const [plate, middle, base, esp] = await Promise.all(
      ['placa_superior.stl', 'capa_intermedia.stl', 'base_inferior.stl', '_esp32.stl'].map((n) => api.file(url(n))));
    viewer.load(res.meta, { plate, middle, base, esp });
    state.generation = res;
    state.dirty = false;
    refresh();
    toast('Geometría generada', 'ok');
  });
  busy.hidden = true;
  $('[data-act=generate]').disabled = false;
}

async function exportZip() {
  const f = state.generation?.files?.find((x) => x.name === 'macropad.zip');
  if (f) await guard(async () => downloadBlob(await api.file(f.url), `${state.params.name || 'macropad'}.zip`, 'application/zip'));
}

async function onDownloadSelect(e) {
  const f = state.generation?.files?.find((x) => x.name === e.target.value);
  e.target.value = '';
  if (f) await guard(async () => downloadBlob(await api.file(f.url), f.name, f.contentType));
}

function saveProject() {
  if (!requireLogin()) return;
  const doSave = async (name, description) => guard(async () => {
    state.params.name = name;
    const body = { name, description, params: state.params };
    const saved = state.project ? await api.updateProject(state.project.id, body) : await api.createProject(body);
    state.project = { id: saved.id, name: saved.name, version: saved.version };
    state.dirty = false;
    closeDialog();
    refresh(true);
    toast(`Guardado (v${saved.version})`, 'ok');
  });
  openDialog(`<form method="dialog" class="dlg"><h2>Guardar proyecto</h2>
    <label>Nombre<input name="name" required maxlength="80" value="${esc(state.project?.name || state.params.name)}"/></label>
    <label>Descripción<input name="description" maxlength="500"/></label>
    <div class="btns"><button type="button" data-close>Cancelar</button><button class="primary">Guardar</button></div></form>`,
  (d) => d.querySelector('form').addEventListener('submit', (ev) => {
    ev.preventDefault();
    const fd = new FormData(ev.target);
    doSave(fd.get('name').trim(), fd.get('description'));
  }));
}

async function loadDialog() {
  if (!requireLogin()) return;
  await guard(async () => {
    const list = await api.listProjects();
    openDialog(`<div class="dlg"><h2>Cargar proyecto</h2>
      ${list.length ? `<ul class="plist">${list.map((p) => `<li><button data-open="${p.id}">${esc(p.name)} <small>v${p.version} · ${new Date(p.updatedAt).toLocaleString()}</small></button>
        <button class="ghost" data-del="${p.id}" aria-label="Eliminar ${esc(p.name)}">Eliminar</button></li>`).join('')}</ul>`
        : '<p class="hint">Aún no tienes proyectos guardados.</p>'}
      <label class="file">Importar configuracion.json <input type="file" accept="application/json" data-import/></label>
      <div class="btns"><button data-close>Cerrar</button></div></div>`, (d) => {
      d.onclick = async (ev) => {
        const b = ev.target.closest('button');
        if (b?.dataset.open) await guard(async () => {
          const p = await api.getProject(b.dataset.open);
          Object.assign(state, { params: merge(defaultParams(), p.params), project: { id: p.id, name: p.name, version: p.version }, generation: null, dirty: false });
          closeDialog(); refresh(true);
        });
        if (b?.dataset.del && confirm('¿Eliminar este proyecto y sus archivos?')) {
          await guard(async () => { await api.deleteProject(b.dataset.del); closeDialog(); loadDialog(); });
        }
      };
      d.querySelector('[data-import]').onchange = async (ev) => {
        try {
          const j = JSON.parse(await ev.target.files[0].text());
          state.params = merge(defaultParams(), j.params || j);
          Object.assign(state, { project: null, generation: null, dirty: true });
          closeDialog(); refresh(true);
        } catch { toast('El archivo no es una configuración válida', 'error'); }
      };
    });
  });
}

function authDialog(mode = 'login') {
  const reg = mode === 'register';
  openDialog(`<form class="dlg" method="dialog"><h2>${reg ? 'Crear cuenta' : 'Iniciar sesión'}</h2>
    ${reg ? '<label>Nombre<input name="displayName" required minlength="2" maxlength="80" autocomplete="name"/></label>' : ''}
    <label>Email<input name="email" type="email" required autocomplete="email"/></label>
    <label>Contraseña${reg ? ' (mínimo 10 caracteres)' : ''}<input name="password" type="password" required ${reg ? 'minlength="10"' : ''} autocomplete="${reg ? 'new-password' : 'current-password'}"/></label>
    <p class="err" role="alert"></p>
    <div class="btns"><button type="button" class="ghost" data-switch>${reg ? 'Ya tengo cuenta' : 'Crear cuenta'}</button><button class="primary">${reg ? 'Registrarme' : 'Entrar'}</button></div></form>`,
  (d) => {
    d.querySelector('[data-switch]').onclick = () => authDialog(reg ? 'login' : 'register');
    d.querySelector('form').onsubmit = async (ev) => {
      ev.preventDefault();
      const body = Object.fromEntries(new FormData(ev.target));
      try {
        const r = await (reg ? api.register(body) : api.login(body));
        setToken(r.token);
        state.user = r.user;
        localStorage.setItem('mm_user', JSON.stringify(r.user));
        closeDialog();
        api.catalog().then((c) => { state.catalog = c; refresh(true); }).catch(() => {});
        refresh();
      } catch (e) { d.querySelector('.err').textContent = e.message; }
    };
  });
}

function logoutLocal() {
  setToken(null);
  localStorage.removeItem('mm_user');
  state.user = null;
  refresh();
}

async function onAccount(e) {
  const a = e.target.closest('button')?.dataset.acc;
  if (a === 'login') authDialog();
  if (a === 'logout') {
    try { await api.logout(); } catch { /* el token ya no valía */ }
    logoutLocal();
    toast('Sesión cerrada');
    authDialog();
  }
}
