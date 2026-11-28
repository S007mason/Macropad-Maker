/**
 * MACROCAD 2D — Lógica del editor paramétrico de teclado macro
 */
const PITCH_MM = 19.05; // Estándar Cherry MX 1u en milímetros

const state = {
  cells: new Set(),       // Coordenadas "x,y" de los módulos activos
  mcu: { x: 1, y: 0, rotation: 0 },
  moveMcuMode: false,
  history: []
};

// Referencias al DOM
const dom = {
  gridBoard: document.getElementById('grid-board'),
  rulerTop: document.getElementById('ruler-top'),
  rulerLeft: document.getElementById('ruler-left'),
  dimWidthLabel: document.getElementById('dim-width-label'),
  dimHeightLabel: document.getElementById('dim-height-label'),
  statGrid: document.getElementById('stat-grid'),
  statModules: document.getElementById('stat-modules'),
  statWidth: document.getElementById('stat-width'),
  statHeight: document.getElementById('stat-height'),
  mcuCoords: document.getElementById('mcu-coords'),
  btnMoveMcu: document.getElementById('btn-move-mcu'),
  btnRotateStep: document.getElementById('btn-rotate-step'),
  btnUndo: document.getElementById('btn-undo'),
  btnReset: document.getElementById('btn-reset'),
  statusBar: document.getElementById('status-bar'),
  rotButtons: document.querySelectorAll('.rot-btn'),
  dpadButtons: document.querySelectorAll('.dpad-btn'),
  presetButtons: document.querySelectorAll('[data-preset]')
};

const keyOf = (x, y) => `${x},${y}`;
const parseKey = (str) => str.split(',').map(Number);

/**
 * Guarda una instantánea del estado actual para permitir deshacer
 */
function saveHistory() {
  state.history.push({
    cells: new Set(state.cells),
    mcu: { ...state.mcu }
  });
  if (state.history.length > 30) state.history.shift();
  dom.btnUndo.disabled = false;
}

function undo() {
  if (!state.history.length) return;
  const prev = state.history.pop();
  state.cells = prev.cells;
  state.mcu = prev.mcu;
  dom.btnUndo.disabled = state.history.length === 0;
  setStatus('Última acción deshecha.');
  render();
}

function setStatus(htmlText) {
  dom.statusBar.innerHTML = htmlText;
}

/**
 * Carga una distribución predefinida
 */
function loadPreset(type, recordHistory = true) {
  if (recordHistory) saveHistory();
  state.cells.clear();

  if (type === '3x3') {
    for (let y = 0; y < 3; y++) {
      for (let x = 0; x < 3; x++) state.cells.add(keyOf(x, y));
    }
    state.mcu = { x: 1, y: 0, rotation: 0 };
  } else if (type === '4x3') {
    for (let y = 0; y < 3; y++) {
      for (let x = 0; x < 4; x++) state.cells.add(keyOf(x, y));
    }
    state.mcu = { x: 0, y: 0, rotation: 0 };
  } else if (type === 'l-pad') {
    const coords = [
      [0, 0], [1, 0], [2, 0],
      [0, 1], [1, 1], [2, 1],
      [0, 2], [1, 2],
      [0, 3], [1, 3]
    ];
    coords.forEach(([x, y]) => state.cells.add(keyOf(x, y)));
    state.mcu = { x: 2, y: 0, rotation: 90 };
  }

  render();
}

/**
 * Calcula los límites de las celdas activas
 */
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

/**
 * Verifica mediante BFS que todos los módulos sigan formando una única pieza continua
 */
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

/**
 * Añade un módulo individual en una celda adyacente
 */
function addModule(x, y) {
  const k = keyOf(x, y);
  if (state.cells.has(k)) return;
  saveHistory();
  state.cells.add(k);
  setStatus(`Módulo añadido en <strong>(${x}, ${y})</strong>.`);
  render();
}

/**
 * Elimina un módulo individual si no es el MCU y mantiene la continuidad
 */
function removeModule(x, y) {
  if (state.mcu.x === x && state.mcu.y === y) {
    setStatus('No puedes eliminar el hueco del <strong>MCU</strong>. Muévelo primero.');
    return;
  }

  const k = keyOf(x, y);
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

/**
 * Expande el teclado añadiendo módulos en una de las 4 direcciones
 */
function expandDirection(dir) {
  const { minX, maxX, minY, maxY } = getBounds();
  saveHistory();

  if (dir === 'up') {
    for (let x = minX; x <= maxX; x++) {
      if (state.cells.has(keyOf(x, minY))) {
        state.cells.add(keyOf(x, minY - 1));
      }
    }
  } else if (dir === 'down') {
    for (let x = minX; x <= maxX; x++) {
      if (state.cells.has(keyOf(x, maxY))) {
        state.cells.add(keyOf(x, maxY + 1));
      }
    }
  } else if (dir === 'left') {
    for (let y = minY; y <= maxY; y++) {
      if (state.cells.has(keyOf(minX, y))) {
        state.cells.add(keyOf(minX - 1, y));
      }
    }
  } else if (dir === 'right') {
    for (let y = minY; y <= maxY; y++) {
      if (state.cells.has(keyOf(maxX, y))) {
        state.cells.add(keyOf(maxX + 1, y));
      }
    }
  }

  const labels = { up: 'arriba', down: 'abajo', left: 'la izquierda', right: 'la derecha' };
  setStatus(`Estructura expandida hacia <strong>${labels[dir]}</strong>.`);
  render();
}

/**
 * Mueve el hueco del microcontrolador a una nueva celda activa
 */
function moveMcuTo(x, y) {
  if (!state.cells.has(keyOf(x, y))) return;
  if (state.mcu.x === x && state.mcu.y === y) return;

  saveHistory();
  state.mcu.x = x;
  state.mcu.y = y;

  if (state.moveMcuMode) {
    toggleMoveMcuMode(false);
  }

  setStatus(`Microcontrolador reubicado en <strong>(${x}, ${y})</strong>.`);
  render();
}

/**
 * Rota el microcontrolador en intervalos de 90°
 */
function setMcuRotation(deg) {
  const normalized = ((deg % 360) + 360) % 360;
  if (state.mcu.rotation === normalized) return;
  saveHistory();
  state.mcu.rotation = normalized;
  setStatus(`Orientación del MCU actualizada a <strong>${normalized}°</strong>.`);
  render();
}

function toggleMoveMcuMode(forceState) {
  state.moveMcuMode = typeof forceState === 'boolean' ? forceState : !state.moveMcuMode;
  dom.btnMoveMcu.classList.toggle('active', state.moveMcuMode);
  dom.gridBoard.classList.toggle('move-mcu-mode', state.moveMcuMode);

  if (state.moveMcuMode) {
    setStatus('Modo reubicación: haz clic en cualquier módulo para colocar el <strong>MCU</strong>.');
  }
}

/**
 * Calcula las ranuras adyacentes vacías donde el usuario puede añadir módulos
 */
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

/**
 * Renderiza la cuadrícula CAD, las cotas y el panel lateral
 */
function render() {
  const bounds = getBounds();
  const ghosts = getGhostSlots();

  // Incluimos un anillo exterior de 1 celda para los botones fantasma (+)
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
        const isMcu = state.mcu.x === x && state.mcu.y === y;

        if (isMcu) {
          const mcuEl = document.createElement('div');
          mcuEl.className = 'module-mcu';
          mcuEl.dataset.rotation = String(state.mcu.rotation);
          mcuEl.draggable = true;
          mcuEl.title = `Microcontrolador (${state.mcu.rotation}°) — Arrastra para mover o haz clic para rotar`;

          mcuEl.innerHTML = `
            <div class="mcu-usb" title="Puerto USB"></div>
            <div class="mcu-chip">
              <span class="mcu-chip-title">MCU</span>
              <span class="mcu-chip-deg">${state.mcu.rotation}°</span>
            </div>
          `;

          // Clic rápido en el MCU rota +90°
          mcuEl.addEventListener('click', () => {
            setMcuRotation(state.mcu.rotation + 90);
          });

          // Soporte Drag & Drop nativo
          mcuEl.addEventListener('dragstart', (e) => {
            e.dataTransfer.setData('text/plain', 'mcu');
            e.dataTransfer.effectAllowed = 'move';
          });

          cellWrapper.appendChild(mcuEl);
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

          // Eventos para recibir el MCU arrastrado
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

  updateMetrics(bounds);
}

/**
 * Actualiza cotas visuales y métricas numéricas del panel lateral
 */
function updateMetrics(bounds) {
  const widthMm = (bounds.cols * PITCH_MM).toFixed(1);
  const heightMm = (bounds.rows * PITCH_MM).toFixed(1);

  dom.dimWidthLabel.textContent = `${bounds.cols}u (${widthMm} mm)`;
  dom.dimHeightLabel.textContent = `${bounds.rows}u (${heightMm} mm)`;

  dom.statGrid.textContent = `${bounds.rows} × ${bounds.cols}`;
  dom.statModules.textContent = `${state.cells.size} uds`;
  dom.statWidth.textContent = `${widthMm} mm`;
  dom.statHeight.textContent = `${heightMm} mm`;

  // Coordenadas relativas al origen superior izquierdo actual (0-indexado)
  const relX = state.mcu.x - bounds.minX;
  const relY = state.mcu.y - bounds.minY;
  dom.mcuCoords.textContent = `X:${relX} Y:${relY}`;

  // Estado activo de los botones de rotación
  dom.rotButtons.forEach((btn) => {
    const deg = Number(btn.dataset.deg);
    btn.classList.toggle('active', deg === state.mcu.rotation);
  });
}

/**
 * Inicialización de eventos
 */
function init() {
  dom.dpadButtons.forEach((btn) => {
    btn.addEventListener('click', () => expandDirection(btn.dataset.dir));
  });

  dom.rotButtons.forEach((btn) => {
    btn.addEventListener('click', () => setMcuRotation(Number(btn.dataset.deg)));
  });

  dom.btnRotateStep.addEventListener('click', () => {
    setMcuRotation(state.mcu.rotation + 90);
  });

  dom.btnMoveMcu.addEventListener('click', () => toggleMoveMcuMode());
  dom.btnUndo.addEventListener('click', undo);
  dom.btnReset.addEventListener('click', () => {
    loadPreset('3x3', true);
    setStatus('Diseño reiniciado a cuadrícula base 3×3.');
  });

  dom.presetButtons.forEach((btn) => {
    btn.addEventListener('click', () => {
      loadPreset(btn.dataset.preset, true);
      setStatus(`Plantilla <strong>${btn.textContent}</strong> cargada.`);
    });
  });

  // Atajos de teclado (R para rotar MCU, Ctrl+Z para deshacer)
  document.addEventListener('keydown', (e) => {
    if (e.key.toLowerCase() === 'r' && !e.ctrlKey && !e.metaKey) {
      setMcuRotation(state.mcu.rotation + 90);
    } else if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'z') {
      e.preventDefault();
      undo();
    }
  });

  loadPreset('3x3', false);
}

init();