import { FIELDS, PITCH } from '../models/defaults.js';
import { getPath, setPath, esc } from '../utils/path.js';

/** Panel izquierdo: genera el formulario desde FIELDS y mantiene el estado en `state.params`. */
export function renderForm(root, state, { onChange, catalog }) {
  const p = state.params;
  const ctrl = FIELDS.find((f) => f.path === 'electronics.controller');
  ctrl.options = Object.entries(catalog?.controllers || { esp32_devkit_v1_30: { name: 'ESP32 DevKit V1 (30 pines)' } })
    .map(([k, v]) => [k, v.name]);
  const sections = [...new Set(FIELDS.map((f) => f.section))];
  const html = sections.map((s) => `
    <details class="sect" open><summary>${esc(s)}</summary>
      ${s === 'Teclas' ? layoutHead(p) : ''}
      ${FIELDS.filter((f) => f.section === s && visible(f, p)).map((f) => field(f, p)).join('')}
      ${s === 'Teclas' ? layoutExtra(p) : ''}
    </details>`).join('');
  root.innerHTML = html;
  bind(root, state, onChange);
}

function visible(f, p) {
  if (f.grid && p.layout.mode !== 'grid') return false;
  if (f.only === 'internal' || f.only === 'copper') return p.wiring.system === f.only;
  if (f.only === 'custom') return p.electronics.controller === 'custom';
  return true;
}

function field(f, p) {
  const v = getPath(p, f.path);
  const id = `f_${f.path.replace(/\./g, '_')}`;
  if (f.type === 'checkbox')
    return `<label class="row check"><input type="checkbox" id="${id}" data-path="${f.path}" ${v ? 'checked' : ''}/> ${esc(f.label)}</label>`;
  if (f.type === 'select')
    return `<label class="row" for="${id}"><span>${esc(f.label)}</span><select id="${id}" data-path="${f.path}">${
      f.options.map(([k, l]) => `<option value="${esc(k)}" ${k === v ? 'selected' : ''}>${esc(l)}</option>`).join('')}</select></label>`;
  return `<label class="row" for="${id}"><span>${esc(f.label)}</span><input id="${id}" type="number" data-path="${f.path}"
    data-nullable="${!!f.nullable}" min="${f.min}" max="${f.max}" step="${f.step}" value="${v ?? ''}"/></label>`;
}

function layoutHead(p) {
  return `<label class="row" for="f_mode"><span>Distribución</span><select id="f_mode" data-path="layout.mode">
    <option value="grid" ${p.layout.mode === 'grid' ? 'selected' : ''}>Cuadrícula</option>
    <option value="custom" ${p.layout.mode === 'custom' ? 'selected' : ''}>Personalizada</option></select></label>`;
}

function layoutExtra(p) {
  const L = p.layout;
  if (L.mode === 'grid') {
    const off = new Set(L.disabled.map((d) => d.join(',')));
    let cells = '';
    for (let r = 0; r < L.rows; r++)
      for (let c = 0; c < L.cols; c++)
        cells += `<button type="button" class="cell ${off.has(`${r},${c}`) ? 'off' : ''}" data-cell="${r},${c}"
          aria-pressed="${!off.has(`${r},${c}`)}" title="Tecla ${r},${c}">${r},${c}</button>`;
    return `<p class="hint">Pulsa una posición para dejarla vacía. Activas: ${L.rows * L.cols - L.disabled.length}</p>
      <div class="cells" style="grid-template-columns:repeat(${L.cols},1fr)">${cells}</div>
      <button type="button" class="ghost" data-act2="to-custom">Convertir en distribución personalizada</button>`;
  }
  const rows = L.keys.map((k, i) => `<tr>${['row', 'col', 'x', 'y'].map((n) =>
    `<td><input type="number" aria-label="${n} tecla ${i + 1}" data-key="${i}" data-k="${n}" value="${k[n]}" step="${n === 'x' || n === 'y' ? 0.05 : 1}"/></td>`).join('')}
    <td><button type="button" class="ghost" data-delkey="${i}" aria-label="Eliminar tecla ${i + 1}">✕</button></td></tr>`).join('');
  return `<table class="keys"><thead><tr><th>fila</th><th>col</th><th>x mm</th><th>y mm</th><th></th></tr></thead><tbody>${rows}</tbody></table>
    <button type="button" class="ghost" data-act2="add-key">Añadir tecla</button>
    <button type="button" class="ghost" data-act2="to-grid">Volver a cuadrícula</button>`;
}

const STRUCTURAL = ['layout.mode', 'layout.rows', 'layout.cols', 'wiring.system', 'electronics.controller'];

function bind(root, state, onChange) {
  const p = state.params;
  const rerender = () => { onChange(true); };
  root.oninput = (e) => {
    const t = e.target;
    if (t.dataset.key !== undefined) {
      const n = Number(t.value);
      if (!Number.isNaN(n)) p.layout.keys[+t.dataset.key][t.dataset.k] = n;
      return onChange(false);
    }
    if (!t.dataset.path) return;
    let v = t.type === 'checkbox' ? t.checked : t.type === 'number' ? (t.value === '' && t.dataset.nullable === 'true' ? null : Number(t.value)) : t.value;
    if (typeof v === 'number' && Number.isNaN(v)) return;
    setPath(p, t.dataset.path, v);
    if (t.dataset.path === 'layout.rows' || t.dataset.path === 'layout.cols')
      p.layout.disabled = p.layout.disabled.filter(([r, c]) => r < p.layout.rows && c < p.layout.cols);
    onChange(false);
  };
  root.onchange = (e) => {   // cambios que alteran los campos visibles se aplican al confirmar
    if (STRUCTURAL.includes(e.target.dataset?.path)) onChange(true);
  };
  root.onclick = (e) => {
    const b = e.target.closest('button');
    if (!b) return;
    if (b.dataset.cell) {
      const [r, c] = b.dataset.cell.split(',').map(Number);
      const i = p.layout.disabled.findIndex(([a, bb]) => a === r && bb === c);
      i >= 0 ? p.layout.disabled.splice(i, 1) : p.layout.disabled.push([r, c]);
      rerender();
    } else if (b.dataset.act2 === 'to-custom') {
      const off = new Set(p.layout.disabled.map((d) => d.join(',')));
      const px = PITCH + p.layout.gap_x, py = PITCH + p.layout.gap_y;
      p.layout.keys = [];
      for (let r = 0; r < p.layout.rows; r++)
        for (let c = 0; c < p.layout.cols; c++)
          if (!off.has(`${r},${c}`)) p.layout.keys.push({ row: r, col: c, x: +(c * px).toFixed(2), y: +(-r * py).toFixed(2) });
      p.layout.mode = 'custom';
      rerender();
    } else if (b.dataset.act2 === 'to-grid') { p.layout.mode = 'grid'; rerender(); }
    else if (b.dataset.act2 === 'add-key') {
      const last = p.layout.keys.at(-1) || { row: 0, col: -1, x: -PITCH, y: 0 };
      p.layout.keys.push({ row: last.row, col: last.col + 1, x: +(last.x + PITCH).toFixed(2), y: last.y });
      rerender();
    } else if (b.dataset.delkey !== undefined) { p.layout.keys.splice(+b.dataset.delkey, 1); rerender(); }
  };
}
