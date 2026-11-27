import * as THREE from 'three';
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js';
import { STLLoader } from 'three/examples/jsm/loaders/STLLoader.js';

export const PIECES = {
  plate: { label: 'Placa superior', color: '#4f8fc0' },
  middle: { label: 'Capa intermedia', color: '#c9a35b' },
  base: { label: 'Base inferior', color: '#7a8794' },
  esp: { label: 'ESP32', color: '#2f7d4f' },
  tracks: { label: 'Pistas / canales', color: '#d2622a' },
};

export class Viewer {
  constructor(el) {
    this.el = el;
    this.scene = new THREE.Scene();
    this.scene.background = new THREE.Color('#dfe5ea');
    this.camera = new THREE.PerspectiveCamera(40, 1, 0.5, 3000);
    this.camera.up.set(0, 0, 1);
    this.renderer = new THREE.WebGLRenderer({ antialias: true });
    this.renderer.setPixelRatio(Math.min(devicePixelRatio, 2));
    el.appendChild(this.renderer.domElement);
    this.controls = new OrbitControls(this.camera, this.renderer.domElement);
    this.controls.enableDamping = true;

    this.scene.add(new THREE.HemisphereLight(0xffffff, 0x8a96a0, 1.0));
    const sun = new THREE.DirectionalLight(0xffffff, 1.6);
    sun.position.set(120, -160, 260);
    this.scene.add(sun);
    const grid = new THREE.GridHelper(600, 60, 0x9aa7b2, 0xc3ccd3);
    grid.rotation.x = Math.PI / 2;
    this.scene.add(grid);

    this.root = new THREE.Group();
    this.scene.add(this.root);
    this.groups = {};
    this.colors = Object.fromEntries(Object.entries(PIECES).map(([k, v]) => [k, v.color]));
    this.visible = Object.fromEntries(Object.keys(PIECES).map((k) => [k, true]));
    this.explode = 0;
    this.meta = null;
    this.loader = new STLLoader();

    new ResizeObserver(() => this.resize()).observe(el);
    this.resize();
    this.renderer.setAnimationLoop(() => { this.controls.update(); this.renderer.render(this.scene, this.camera); });
    this.setView('iso');
  }

  resize() {
    const { clientWidth: w, clientHeight: h } = this.el;
    if (!w || !h) return;
    this.renderer.setSize(w, h);
    this.camera.aspect = w / h;
    this.camera.updateProjectionMatrix();
  }

  clear() {
    this.root.traverse((o) => { o.geometry?.dispose(); o.material?.dispose?.(); });
    this.root.clear();
    this.groups = {};
  }

  /** buffers: {plate, middle, base, esp} → ArrayBuffer STL generados por el motor CAD. */
  load(meta, buffers) {
    this.clear();
    this.meta = meta;
    const { w, d, h } = meta.outer;
    this.root.position.set(-w / 2, -d / 2, -h / 2);
    const z = { plate: meta.z.plate, middle: meta.z.middle, base: meta.z.base, esp: 0 };
    for (const name of ['base', 'middle', 'plate', 'esp']) {
      const g = new THREE.Group();
      g.userData.z0 = z[name];
      const mesh = new THREE.Mesh(this.loader.parse(buffers[name]),
        new THREE.MeshStandardMaterial({ color: this.colors[name], roughness: 0.55, metalness: 0.05 }));
      g.add(mesh);
      g.userData.mesh = mesh;
      this.groups[name] = g;
      this.root.add(g);
    }
    this.buildTracks(meta);
    this.applyState();
    this.fit();
  }

  buildTracks(meta) {
    const g = new THREE.Group();
    const t = meta.thickness.middle;
    const copper = meta.wiring === 'copper';
    const mat = new THREE.MeshStandardMaterial({ color: this.colors.tracks, roughness: 0.35, metalness: copper ? 0.8 : 0.05,
      transparent: !copper, opacity: copper ? 1 : 0.45 });
    for (const tr of meta.tracks) {
      for (let i = 0; i < tr.pts.length - 1; i++) {
        const [x1, y1] = tr.pts[i], [x2, y2] = tr.pts[i + 1];
        const len = Math.hypot(x2 - x1, y2 - y1) + tr.width;
        const hgt = copper ? 0.25 : t - 1.2;
        const zc = copper ? (tr.face === 'top' ? t - 0.2 : 0.2) : hgt / 2;
        const m = new THREE.Mesh(new THREE.BoxGeometry(len, tr.width, hgt), mat);
        m.position.set((x1 + x2) / 2, (y1 + y2) / 2, zc);
        m.rotation.z = Math.atan2(y2 - y1, x2 - x1);
        g.add(m);
      }
    }
    this.groups.middle.add(g);
    this.groups.tracks = g;
    g.userData.mat = mat;
  }

  applyState() {
    const f = this.explode;
    const off = { base: 0, middle: f, plate: 2 * f, esp: 0.45 * f };
    for (const name of ['base', 'middle', 'plate', 'esp']) {
      const g = this.groups[name];
      if (!g) continue;
      g.position.z = g.userData.z0 + off[name];
      g.visible = this.visible[name];
      g.userData.mesh.material.color.set(this.colors[name]);
    }
    if (this.groups.tracks) {
      this.groups.tracks.visible = this.visible.tracks;
      this.groups.tracks.userData.mat.color.set(this.colors.tracks);
    }
  }

  setVisible(name, v) { this.visible[name] = v; this.applyState(); }
  setColor(name, c) { this.colors[name] = c; this.applyState(); }
  setExplode(mm) { this.explode = mm; this.applyState(); }

  fit() {
    const m = this.meta;
    const size = m ? Math.max(m.outer.w, m.outer.d, m.outer.h + 40) : 120;
    this._dist = size * 1.9;
    this.setView(this._view || 'iso');
  }

  setView(v) {
    this._view = v;
    const d = this._dist || 220;
    const pos = { front: [0, -d, 0], top: [0, -d * 0.02, d], side: [d, 0, 0], iso: [d * 0.75, -d * 0.85, d * 0.7] }[v];
    this.camera.position.set(...pos);
    this.controls.target.set(0, 0, 0);
    this.controls.update();
  }
}
