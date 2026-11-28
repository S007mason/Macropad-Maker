"""Esquema visual del cableado (PNG) y recorrido de pistas."""
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Rectangle
from ..geometry.plan import Plan
from ..validators.checks import assign_pins


def render_schematic(pl: Plan, path):
    rmap, cmap, *_ = assign_pins(pl)
    fig, ax = plt.subplots(figsize=(9, 9 * pl.D / pl.W + 0.5), dpi=110)
    ax.add_patch(Rectangle((0, 0), pl.W, pl.D, fill=False, lw=1.5, ec="#444"))
    cx, cy, cdx, cdy = pl.comp
    ax.add_patch(Rectangle((cx, cy), cdx, cdy, fc="#e8f1e4", ec="#2e7d32", lw=1))
    ax.text(pl.esp[0], pl.esp[1], f"{pl.ctrl['name']}\n(vista superior)", ha="center", va="center", fontsize=9)
    s = pl.sw["cutout"]
    for k in pl.keys:
        ax.add_patch(Rectangle((k.x - s / 2, k.y - s / 2), s, s, fc="#f5f5f5", ec="#777"))
        ax.text(k.x, k.y, f"{k.row},{k.col}", ha="center", va="center", fontsize=7, color="#555")
    for tr in pl.tracks:
        col = "#c62828" if tr.kind != "col" else "#1565c0"
        ls = "-" if tr.face == "top" else "--"
        xs, ys = zip(*tr.pts)
        ax.plot(xs, ys, color=col, lw=max(tr.width, 1.2), alpha=0.55, ls=ls, solid_capstyle="round")
        if tr.kind != "bus":
            gpio = (cmap if tr.kind == "col" else rmap).get(int(tr.id[1:]))
            if tr.kind == "col":
                ax.text(xs[-1], ys[-1] + 1.0, f"{tr.id}→GPIO{gpio}", fontsize=7, color=col, ha="center")
            elif len(tr.pts) == 3:
                ax.text(xs[-1] + 1.0, ys[-1], f"{tr.id}→GPIO{gpio}", fontsize=7, color=col, va="center")
    ax.set_xlim(-2, pl.W + 2)
    ax.set_ylim(-2, pl.D + 2)
    ax.set_aspect("equal")
    ax.set_title(f"{pl.p.name} — {pl.p.wiring.system} · filas rojas (cara inferior, trazo discontinuo) · columnas azules (cara superior)",
                 fontsize=8)
    ax.axis("off")
    fig.savefig(path, bbox_inches="tight")
    plt.close(fig)
