/**
 * MACROCAD 2D — Lógica del editor paramétrico de teclado macro
 */
const PITCH_MM = 19.05; // Estándar Cherry MX 1u en milímetros

const MCU_CATALOG = {
  'xiao-rp2040': {
    nombre: 'XIAO RP2040',
    pcbLabel: '17.8×17.5 mm · Paso 2.54 mm',
    pinesPorLado: 7,
    celdasLargo: 1
  },
  'rp2040-zero': {
    nombre: 'RP2040-Zero',
    pcbLabel: '18.0×23.5 mm · Paso 2.54 mm',
    pinesPorLado: 9,
    celdasLargo: 2
  },
  'pro-micro': {
    nombre: 'Pro Micro',
    pcbLabel: '18.0×33.0 mm · Paso 2.54 mm',
    pinesPorLado: 12,
    celdasLargo: 2
  },
  'nice-nano': {
    nombre: 'Nice!Nano v2',
    pcbLabel: '18.0×33.0 mm · Paso 2.54 mm',
    pinesPorLado: 12,
    celdasLargo: 2
  }
};

const state = {
  cells: new Set(),
  mcu: {
    x: 1,
    y: 0,
    rotation: 0,
    modelo: 'xiao-rp2040',
    tipoEncaje: 'plano' // 'plano' | 'pines'
  },
  moveMcuMode: false,
  history: []
};

const dom = {
  gridBoard: document.getElementById('grid-board'),
  dimWidthLabel: document.getElementById('dim-width-label'),
  dimHeightLabel: document.getElementById('dim-height-label'),
  statGrid: document.getElementById('stat-grid'),
  statModules: document.getElementById('stat-modules'),
  statWidth: document.getElementById('stat-width'),
  statHeight: document.getElementById('stat-height'),
  mcuCoords: document.getElementById('mcu-coords'),
  selectMcuModel: document.getElementById('select-mcu-model'),
  mcuSpecInfo: document.getElementById('mcu-spec-info'),
  mountCards: document.querySelectorAll('.mount-card'),
  btnMoveMcu: document.getElementById('btn-move-mcu'),
  btnRotateStep: document.getElementById('btn-rotate-step'),
  btnUndo: document.getElementById('btn-undo'),
  btnReset: document.getElementById('btn-reset'),
  btnDownloadMalla: document.getElementById('btn-download-malla'),
  btnDownloadBase: document.getElementById('btn-download-base'),
  statusBar: document.getElementById('status-bar'),
  rotButtons: document.querySelectorAll('.rot-btn'),
  dpadButtons: document.querySelectorAll('.dpad-btn'),
  presetButtons: document.querySelectorAll('[data-preset]')
};

const keyOf = (x, y) => `${x},${y}`;
const parseKey = (str) => str.split(',').map(Number);

function saveHistory() {
  state.history.push({
    cells: new Set(state.cells),
    mcu: { ...state.mcu }
  });
  if (state.history.length > 30) state.history.shift();
  if (dom.btnUndo) dom.btnUndo.disabled = false;
}

function undo() {
  if (!state.history.length) return;
  const prev = state.history.pop();
  state.cells = prev.cells;
  state.mcu = prev.mcu;
  if (dom.btnUndo) dom.btnUndo.disabled = state.history.length === 0;
  setStatus('Última acción deshecha.');
  render();
}

function setStatus(htmlText) {
  if (dom.statusBar) dom.statusBar.innerHTML = htmlText;
}

function getMcuSpec() {
  return MCU_CATALOG[state.mcu.modelo] || MCU_CATALOG['xiao-rp2040'];
}

/**
 * Devuelve las celdas ocupadas por el MCU: { anchorKey, secondaryKey | null }
 */
function getMcuOccupiedCells() {
  const spec = getMcuSpec();
  const anchorKey = keyOf(state.mcu.x, state.mcu.y);

  if (spec.celdasLargo <= 1) {
    return { anchorKey, secondaryKey: null };
  }

  const dirOffsets = {
    0:   [0, 1],
    90:  [-1, 0],
    180: [0, -1],
    270: [1, 0]
  };
  const [dx, dy] = dirOffsets[state.mcu.rotation] || [0, 1];
  const secKey = keyOf(state.mcu.x + dx, state.mcu.y + dy);

  return {
    anchorKey,
    secondaryKey: state.cells.has(secKey) ? secKey : null
  };
}

/**
 * Si se elige un MCU largo (1x2u) y en la orientación actual no cabe dentro de las celdas
 * activas, intenta girarlo automáticamente a una orientación válida o añade el módulo necesario.
 */
function asegurarEspacioMcu() {
  const spec = getMcuSpec();
  if (spec.celdasLargo <= 1) return;

  const { secondaryKey } = getMcuOccupiedCells();
  if (secondaryKey) return;

  const rotaciones = [0, 90, 180, 270];
  for (const rot of rotaciones) {
    const offsets = { 0: [0, 1], 90: [-1, 0], 180: [0, -1], 270: [1, 0] };
    const [dx, dy] = offsets[rot];
    const cand = keyOf(state.mcu.x + dx, state.mcu.y + dy);
    if (state.cells.has(cand)) {
      state.mcu.rotation = rot;
      return;
    }
  }

  // Si la cuadrícula es muy pequeña (p. ej. 1x2), añadimos el módulo necesario en dirección opuesta al USB
  const offsets = { 0: [0, 1], 90: [-1, 0], 180: [0, -1], 270: [1, 0] };
  const [dx, dy] = offsets[state.mcu.rotation] || [0, 1];
  state.cells.add(keyOf(state.mcu.x + dx, state.mcu.y + dy));
}

function loadPreset(type, recordHistory = true) {
  if (recordHistory) saveHistory();
  state.cells.clear();

  if (type === '3x3') {
    for (let y = 0; y < 3; y++) {
      for (let x = 0; x < 3; x++) state.cells.add(keyOf(x, y));
    }
    state.mcu.x = 1;
    state.mcu.y = 0;
    state.mcu.rotation = 0;
  } else if (type === '4x3') {
    for (let y = 0; y < 3; y++) {
      for (let x = 0; x < 4; x++) state.cells.add(keyOf(x, y));
    }
    state.mcu.x = 0;
    state.mcu.y = 0;
    state.mcu.rotation = 0;
  } else if (type === 'l-pad') {
    const coords = [
      [0, 0], [1, 0], [2, 0],
      [0, 1], [1, 1], [2, 1],
      [0, 2], [1, 2],
      [0, 3], [1, 3]
    ];
    coords.forEach(([x, y]) => state.cells.add(keyOf(x, y)));
    state.mcu.x = 2;
    state.mcu.y = 0;
    state.mcu.rotation = 90;
  }

  asegurarEspacioMcu();
  render();
}

function getBounds() {
  let minX = Infinity, maxX = -Infinity;
  let minY = Infinity, maxY = -Infinity;

  state.cells.forEach((k) => {
    const [x, y] = parseKey(k);
    if (x < minX) minX = x;
    if (x > maxX) maxX = x;
    if (y < minY) minY = y;
    if (y > maxY) maxY = y;
  });

  return {
    minX,
    maxX,
    minY,
    maxY,
    cols: maxX - minX + 1,
    rows: maxY - minY + 1
  };
}

function remainsConnected(candidateCells) {
  if (candidateCells.size === 0) return false;
  const start = candidateCells.values().next().value;
  const visited = new Set([start]);
  const queue = [start];

  while (queue.length > 0) {
    const curr = queue.shift();
    const [cx, cy] = parseKey(curr);
    const neighbors = [
      keyOf(cx + 1, cy),
      keyOf(cx - 1, cy),
      keyOf(cx, cy + 1),
      keyOf(cx, cy - 1)
    ];

    for (const n of neighbors) {
      if (candidateCells.has(n) && !visited.has(n)) {
        visited.add(n);
        queue.push(n);
      }
    }
  }

  return visited.size === candidateCells.size;
}

function addModule(x, y) {
  const k = keyOf(x, y);
  if (state.cells.has(k)) return;
  saveHistory();
  state.cells.add(k);
  setStatus(`Módulo añadido en <strong>(${x}, ${y})</strong>.`);
  render();
}

function removeModule(x, y) {
  const k = keyOf(x, y);
  const { anchorKey, secondaryKey } = getMcuOccupiedCells();

  if (k === anchorKey || k === secondaryKey) {
    setStatus('No puedes eliminar una celda ocupada por el <strong>MCU</strong>. Muévelo primero.');
    return;
  }

  if (!state.cells.has(k) || state.cells.size <= 2) return;

  const nextCells = new Set(state.cells);
  nextCells.delete(k);

  if (!remainsConnected(nextCells)) {
    setStatus('Acción bloqueada: todos los módulos deben permanecer conectados.');
    return;
  }

  saveHistory();
  state.cells = nextCells;
  setStatus(`Módulo eliminado en <strong>(${x}, ${y})</strong>.`);
  render();
}

function expandDirection(dir) {
  const { minX, maxX, minY, maxY } = getBounds();
  saveHistory();

  if (dir === 'up') {
    for (let x = minX; x <= maxX; x++) {
      if (state.cells.has(keyOf(x, minY))) state.cells.add(keyOf(x, minY - 1));
    }
  } else if (dir === 'down') {
    for (let x = minX; x <= maxX; x++) {
      if (state.cells.has(keyOf(x, maxY))) state.cells.add(keyOf(x, maxY + 1));
    }
  } else if (dir === 'left') {
    for (let y = minY; y <= maxY; y++) {
      if (state.cells.has(keyOf(minX, y))) state.cells.add(keyOf(minX - 1, y));
    }
  } else if (dir === 'right') {
    for (let y = minY; y <= maxY; y++) {
      if (state.cells.has(keyOf(maxX, y))) state.cells.add(keyOf(maxX + 1, y));
    }
  }

  const labels = { up: 'arriba', down: 'abajo', left: 'la izquierda', right: 'la derecha' };
  setStatus(`Estructura expandida hacia <strong>${labels[dir]}</strong>.`);
  render();
}

function moveMcuTo(x, y) {
  if (!state.cells.has(keyOf(x, y))) return;
  if (state.mcu.x === x && state.mcu.y === y) return;

  saveHistory();
  state.mcu.x = x;
  state.mcu.y = y;
  asegurarEspacioMcu();

  if (state.moveMcuMode) {
    toggleMoveMcuMode(false);
  }

  setStatus(`Microcontrolador reubicado en <strong>(${x}, ${y})</strong>.`);
  render();
}

function setMcuRotation(deg) {
  const normalized = ((deg % 360) + 360) % 360;
  if (state.mcu.rotation === normalized) return;

  const spec = getMcuSpec();
  if (spec.celdasLargo > 1) {
    const offsets = { 0: [0, 1], 90: [-1, 0], 180: [0, -1], 270: [1, 0] };
    const [dx, dy] = offsets[normalized];
    if (!state.cells.has(keyOf(state.mcu.x + dx, state.mcu.y + dy))) {
      setStatus(`No hay módulo detrás para alojar el cuerpo de 2u en <strong>${normalized}°</strong>.`);
      return;
    }
  }

  saveHistory();
  state.mcu.rotation = normalized;
  setStatus(`Orientación del MCU actualizada a <strong>${normalized}°</strong>.`);
  render();
}

function setMcuModel(modelo) {
  if (!MCU_CATALOG[modelo] || state.mcu.modelo === modelo) return;
  saveHistory();
  state.mcu.modelo = modelo;
  asegurarEspacioMcu();
  const spec = getMcuSpec();
  setStatus(`Placa seleccionada: <strong>${spec.nombre}</strong> (${spec.pinesPorLado * 2} pines).`);
  render();
}

function setMcuMountType(tipoEncaje) {
  if (state.mcu.tipoEncaje === tipoEncaje) return;
  saveHistory();
  state.mcu.tipoEncaje = tipoEncaje;
  const desc = tipoEncaje === 'pines'
    ? 'Encaje a medida con cuna PCB y mini agujeros de 1.30 mm'
    : 'Hueco plano estándar';
  setStatus(`Tipo de encaje: <strong>${desc}</strong>.`);
  render();
}

function toggleMoveMcuMode(forceState) {
  state.moveMcuMode = typeof forceState === 'boolean' ? forceState : !state.moveMcuMode;
  dom.btnMoveMcu?.classList.toggle('active', state.moveMcuMode);
  dom.gridBoard?.classList.toggle('move-mcu-mode', state.moveMcuMode);

  if (state.moveMcuMode) {
    setStatus('Modo reubicación: haz clic en cualquier módulo para colocar el <strong>MCU</strong>.');
  }
}

function getGhostSlots() {
  const ghosts = new Set();
  state.cells.forEach((k) => {
    const [x, y] = parseKey(k);
    const neighbors = [
      [x + 1, y],
      [x - 1, y],
      [x, y + 1],
      [x, y - 1]
    ];
    for (const [nx, ny] of neighbors) {
      const nk = keyOf(nx, ny);
      if (!state.cells.has(nk)) ghosts.add(nk);
    }
  });
  return ghosts;
}

function serializarDisenoActual() {
  const bounds = getBounds();
  const modulosNormalizados = Array.from(state.cells).map((k) => {
    const [x, y] = parseKey(k);
    return {
      x: x - bounds.minX,
      y: y - bounds.minY
    };
  });

  return {
    filas: bounds.rows,
    columnas: bounds.cols,
    numeroHuecos: state.cells.size,
    mcu: {
      x: state.mcu.x - bounds.minX,
      y: state.mcu.y - bounds.minY,
      rotacion: state.mcu.rotation,
      modelo: state.mcu.modelo,
      tipoEncaje: state.mcu.tipoEncaje
    },
    modulos: modulosNormalizados
  };
}

async function handleDescargarParteStl(parte) {
  if (typeof MacropadAPI === 'undefined') {
    setStatus('Error: <strong>api.js</strong> no se ha cargado correctamente.');
    return;
  }

  if (dom.btnDownloadMalla) dom.btnDownloadMalla.disabled = true;
  if (dom.btnDownloadBase) dom.btnDownloadBase.disabled = true;

  const etiqueta = parte === 'base' ? 'la Base con desnivel (20 mm)' : 'la Malla superior';
  setStatus(`Generando STL de <strong>${etiqueta}</strong> en Java...`);

  try {
    const payload = serializarDisenoActual();
    const archivo = await MacropadAPI.descargarStl(payload, parte);
    setStatus(`Descargado: <strong>${archivo}</strong>`);
  } catch (error) {
    console.error(error);
    setStatus('Error al conectar con Java (8080). Verifica que <strong>Main.java</strong> esté ejecutándose.');
  } finally {
    if (dom.btnDownloadMalla) dom.btnDownloadMalla.disabled = false;
    if (dom.btnDownloadBase) dom.btnDownloadBase.disabled = false;
  }
}

function crearHtmlMiniAgujeros(cantidadPinesPorFila, horizontal) {
  const holes = Array.from({ length: cantidadPinesPorFila }, () => '<span class="mcu-pin-hole"></span>').join('');
  return `
    <div class="mcu-pin-grid ${horizontal ? 'horizontal' : ''}">
      <div class="mcu-pin-row">${holes}</div>
      <div class="mcu-pin-row">${holes}</div>
    </div>
  `;
}

function render() {
  if (!dom.gridBoard) return;

  const bounds = getBounds();
  const ghosts = getGhostSlots();
  const spec = getMcuSpec();
  const { anchorKey, secondaryKey } = getMcuOccupiedCells();
  const horizontal = state.mcu.rotation === 90 || state.mcu.rotation === 270;

  const renderMinX = bounds.minX - 1;
  const renderMaxX = bounds.maxX + 1;
  const renderMinY = bounds.minY - 1;
  const renderMaxY = bounds.maxY + 1;

  const totalRenderCols = renderMaxX - renderMinX + 1;
  dom.gridBoard.style.gridTemplateColumns = `repeat(${totalRenderCols}, var(--cell-size))`;
  dom.gridBoard.innerHTML = '';

  for (let y = renderMinY; y <= renderMaxY; y++) {
    for (let x = renderMinX; x <= renderMaxX; x++) {
      const cellWrapper = document.createElement('div');
      cellWrapper.className = 'grid-cell';
      const k = keyOf(x, y);

      if (state.cells.has(k)) {
        if (k === anchorKey) {
          const mcuEl = document.createElement('div');
          mcuEl.className = 'module-mcu';
          mcuEl.dataset.rotation = String(state.mcu.rotation);
          mcuEl.draggable = true;
          mcuEl.title = `${spec.nombre} (${state.mcu.rotation}°) — Arrastra para mover o haz clic para rotar`;

          const pinesPorCelda = secondaryKey ? Math.ceil(spec.pinesPorLado / 2) : spec.pinesPorLado;
          const pinHtml = state.mcu.tipoEncaje === 'pines'
            ? crearHtmlMiniAgujeros(pinesPorCelda, horizontal)
            : '';

          mcuEl.innerHTML = `
            <div class="mcu-usb" title="Puerto USB"></div>
            ${pinHtml}
            <div class="mcu-chip">
              <span class="mcu-chip-title">${spec.nombre.split(' ')[0]}</span>
              <span class="mcu-chip-deg">${state.mcu.rotation}°</span>
            </div>
          `;

          mcuEl.addEventListener('click', () => setMcuRotation(state.mcu.rotation + 90));
          mcuEl.addEventListener('dragstart', (e) => {
            e.dataTransfer.setData('text/plain', 'mcu');
            e.dataTransfer.effectAllowed = 'move';
          });

          cellWrapper.appendChild(mcuEl);
        } else if (k === secondaryKey) {
          const mcuSecEl = document.createElement('div');
          mcuSecEl.className = 'module-mcu mcu-secondary';
          mcuSecEl.dataset.rotation = String(state.mcu.rotation);
          mcuSecEl.title = `Extensión 2u de ${spec.nombre}`;

          const pinesRestantes = Math.floor(spec.pinesPorLado / 2);
          const pinHtml = state.mcu.tipoEncaje === 'pines'
            ? crearHtmlMiniAgujeros(pinesRestantes, horizontal)
            : '';

          mcuSecEl.innerHTML = `
            ${pinHtml}
            <div class="mcu-chip">
              <span class="mcu-chip-title">2u</span>
              <span class="mcu-chip-deg">${state.mcu.tipoEncaje === 'pines' ? 'PIN' : 'MCU'}</span>
            </div>
          `;
          mcuSecEl.addEventListener('click', () => setMcuRotation(state.mcu.rotation + 90));
          cellWrapper.appendChild(mcuSecEl);
        } else {
          const keyEl = document.createElement('div');
          keyEl.className = 'module-key';
          keyEl.title = state.moveMcuMode
            ? `Colocar MCU en (${x}, ${y})`
            : `Módulo (${x}, ${y}) — Clic para eliminar`;

          keyEl.addEventListener('click', () => {
            if (state.moveMcuMode) {
              moveMcuTo(x, y);
            } else {
              removeModule(x, y);
            }
          });

          keyEl.addEventListener('dragover', (e) => {
            e.preventDefault();
            keyEl.classList.add('drop-target');
          });

          keyEl.addEventListener('dragleave', () => {
            keyEl.classList.remove('drop-target');
          });

          keyEl.addEventListener('drop', (e) => {
            e.preventDefault();
            keyEl.classList.remove('drop-target');
            if (e.dataTransfer.getData('text/plain') === 'mcu') {
              moveMcuTo(x, y);
            }
          });

          cellWrapper.appendChild(keyEl);
        }
      } else if (ghosts.has(k)) {
        const ghostBtn = document.createElement('button');
        ghostBtn.type = 'button';
        ghostBtn.className = 'module-ghost';
        ghostBtn.textContent = '+';
        ghostBtn.title = `Añadir módulo en (${x}, ${y})`;
        ghostBtn.addEventListener('click', () => addModule(x, y));
        cellWrapper.appendChild(ghostBtn);
      }

      dom.gridBoard.appendChild(cellWrapper);
    }
  }

  updateMetrics(bounds, spec, secondaryKey !== null);
}

function updateMetrics(bounds, spec, ocupaDosCeldas) {
  const widthMm = (bounds.cols * PITCH_MM).toFixed(1);
  const heightMm = (bounds.rows * PITCH_MM).toFixed(1);
  const celdasMcuCount = ocupaDosCeldas ? 2 : 1;
  const teclasReales = Math.max(0, state.cells.size - celdasMcuCount);

  if (dom.dimWidthLabel) dom.dimWidthLabel.textContent = `${bounds.cols}u (${widthMm} mm)`;
  if (dom.dimHeightLabel) dom.dimHeightLabel.textContent = `${bounds.rows}u (${heightMm} mm)`;

  if (dom.statGrid) dom.statGrid.textContent = `${bounds.rows} × ${bounds.cols}`;
  if (dom.statModules) dom.statModules.textContent = `${state.cells.size}u (${teclasReales} teclas)`;
  if (dom.statWidth) dom.statWidth.textContent = `${widthMm} mm`;
  if (dom.statHeight) dom.statHeight.textContent = `${heightMm} mm`;

  const relX = state.mcu.x - bounds.minX;
  const relY = state.mcu.y - bounds.minY;
  if (dom.mcuCoords) dom.mcuCoords.textContent = `X:${relX} Y:${relY}`;

  if (dom.selectMcuModel) dom.selectMcuModel.value = state.mcu.modelo;
  if (dom.mcuSpecInfo) dom.mcuSpecInfo.textContent = `PCB: ${spec.pcbLabel}`;

  dom.mountCards.forEach((card) => {
    card.classList.toggle('active', card.dataset.mount === state.mcu.tipoEncaje);
  });

  dom.rotButtons.forEach((btn) => {
    const deg = Number(btn.dataset.deg);
    btn.classList.toggle('active', deg === state.mcu.rotation);
  });
}

function init() {
  dom.dpadButtons.forEach((btn) => {
    btn.addEventListener('click', () => expandDirection(btn.dataset.dir));
  });

  dom.rotButtons.forEach((btn) => {
    btn.addEventListener('click', () => setMcuRotation(Number(btn.dataset.deg)));
  });

  dom.selectMcuModel?.addEventListener('change', (e) => {
    setMcuModel(e.target.value);
  });

  dom.mountCards.forEach((card) => {
    card.addEventListener('click', () => setMcuMountType(card.dataset.mount));
  });

  dom.btnRotateStep?.addEventListener('click', () => {
    setMcuRotation(state.mcu.rotation + 90);
  });

  dom.btnMoveMcu?.addEventListener('click', () => toggleMoveMcuMode());
  dom.btnUndo?.addEventListener('click', undo);
  dom.btnReset?.addEventListener('click', () => {
    loadPreset('3x3', true);
    setStatus('Diseño reiniciado a cuadrícula base 3×3.');
  });

  dom.btnDownloadMalla?.addEventListener('click', () => handleDescargarParteStl('malla'));
  dom.btnDownloadBase?.addEventListener('click', () => handleDescargarParteStl('base'));

  dom.presetButtons.forEach((btn) => {
    btn.addEventListener('click', () => {
      loadPreset(btn.dataset.preset, true);
      setStatus(`Plantilla <strong>${btn.textContent}</strong> cargada.`);
    });
  });

  document.addEventListener('keydown', (e) => {
    if (e.key.toLowerCase() === 'r' && !e.ctrlKey && !e.metaKey && document.activeElement?.tagName !== 'SELECT') {
      setMcuRotation(state.mcu.rotation + 90);
    } else if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'z') {
      e.preventDefault();
      undo();
    }
  });

  loadPreset('3x3', false);
}

init();