import { PIECES } from '../viewer3d/viewer.js';
import { esc } from '../utils/path.js';

const ICON = { ok: '✓', warn: '!', error: '✕', info: 'i' };

export function renderViewBar(root, viewer) {
  const views = [['iso', 'Isométrica'], ['front', 'Frontal'], ['top', 'Superior'], ['side', 'Lateral']];
  root.innerHTML = `
    <div class="group" role="group" aria-label="Vistas">${views.map(([k, l]) => `<button data-view="${k}">${l}</button>`).join('')}
      <button data-fit>Ajustar</button></div>
    <div class="group" role="group" aria-label="Piezas">${Object.entries(PIECES).map(([k, v]) => `
      <label class="piece"><input type="checkbox" data-vis="${k}" checked/> ${esc(v.label)}
      <input type="color" data-col="${k}" value="${v.color}" aria-label="Color ${esc(v.label)}"/></label>`).join('')}</div>
    <label class="explode">Vista explosionada <input type="range" min="0" max="60" step="1" value="0" data-explode/></label>`;
  root.onclick = (e) => {
    const b = e.target.closest('button');
    if (b?.dataset.view) viewer.setView(b.dataset.view);
    if (b && 'fit' in b.dataset) viewer.fit();
  };
  root.oninput = (e) => {
    const d = e.target.dataset;
    if (d.vis) viewer.setVisible(d.vis, e.target.checked);
    if (d.col) viewer.setColor(d.col, e.target.value);
    if ('explode' in d) viewer.setExplode(Number(e.target.value));
  };
}

export function renderInfo(root, s) {
  const m = s.generation?.meta;
  const status = !s.generation ? ['Sin generar', 'idle'] : s.dirty ? ['Parámetros modificados: vuelve a generar', 'warn'] : ['Generado', 'ok'];
  const checks = s.generation?.checks || [];
  const order = { error: 0, warn: 1, info: 2, ok: 3 };
  const sorted = [...checks].sort((a, b) => order[a.level] - order[b.level]);
  const nErr = checks.filter((c) => c.level === 'error').length, nWarn = checks.filter((c) => c.level === 'warn').length;
  root.innerHTML = `
    <section><h2>Proyecto</h2>
      <p>${esc(s.project ? s.project.name : 'Sin guardar')}${s.project ? ` · v${s.project.version}` : ''}</p>
      <p class="status ${status[1]}">${status[0]}</p></section>
    ${m ? `<section><h2>Medidas</h2><dl>
      <dt>Exterior</dt><dd>${m.outer.w.toFixed(1)} × ${m.outer.d.toFixed(1)} × ${m.outer.h.toFixed(1)} mm</dd>
      <dt>Teclas</dt><dd>${m.keys.length}</dd>
      <dt>Controlador</dt><dd>${esc(m.controller.name)}</dd>
      <dt>Cableado</dt><dd>${m.wiring === 'copper' ? 'Cinta de cobre' : 'Interno entre capas'}</dd></dl></section>
    <section><h2>Asignación de GPIO</h2><dl>
      ${Object.entries(m.pins.rows).map(([r, g]) => `<dt>Fila ${r}</dt><dd>GPIO${g}</dd>`).join('')}
      ${Object.entries(m.pins.cols).map(([c, g]) => `<dt>Columna ${c}</dt><dd>GPIO${g}</dd>`).join('')}</dl></section>` : ''}
    <section><h2>Comprobaciones${checks.length ? ` <small>${nErr} errores · ${nWarn} avisos</small>` : ''}</h2>
      ${checks.length ? `<ul class="checks">${sorted.map((c) => `<li class="${c.level}"><b aria-hidden="true">${ICON[c.level] || ''}</b>
        <span>${esc(c.message)}</span></li>`).join('')}</ul>` : '<p class="hint">Pulsa Generar para validar dimensiones, solapes, grosores, interferencias y fabricabilidad.</p>'}</section>`;
}
