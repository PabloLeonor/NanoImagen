package nanoimagen.editor;

import nanoimagen.i18n.I18n;
import nanoimagen.model.Pix;
import nanoimagen.model.Project;

/** Voltear, girar, escalar y reemplazar color. */
public final class Transforms {
    public static final int FLIP_H = 0, FLIP_V = 1, ROT_CW = 2, ROT_CCW = 3, SCALE_UP = 4, SCALE_DOWN = 5;

    private final Editor ed;

    public Transforms(Editor ed) { this.ed = ed; }

    /**
     * Voltea, gira o escala la selección (o toda la capa si no hay selección), alrededor de su centro. Sin selección se
     * transforma el marco junto con todo lo que haya fuera de él; si el resultado se sale del mundo, este crece.
     */
    public void apply(int kind) {
        if (!ed.layer().visible) { ed.toast("La capa está oculta"); return; }
        Project pr = ed.proj;
        boolean[] src = ed.sel;
        int[] px0 = ed.layer().px;
        // caja de lo que se transforma, en coordenadas del marco
        int x0 = Integer.MAX_VALUE, y0 = x0, x1 = Integer.MIN_VALUE, y1 = x1;
        boolean any = false;
        for (int i = 0; i < px0.length; i++) {
            boolean in = src != null ? src[i] : (px0[i] >>> 24) != 0;
            if (!in) continue;
            int x = i % pr.ww - pr.fx, y = i / pr.ww - pr.fy;
            x0 = Math.min(x0, x); x1 = Math.max(x1, x);
            y0 = Math.min(y0, y); y1 = Math.max(y1, y);
            any = true;
        }
        if (src == null) {
            x0 = any ? Math.min(x0, 0) : 0; y0 = any ? Math.min(y0, 0) : 0;
            x1 = any ? Math.max(x1, pr.w - 1) : pr.w - 1; y1 = any ? Math.max(y1, pr.h - 1) : pr.h - 1;
        } else if (!any) { ed.toast("No hay nada que transformar"); return; }
        int bw = x1 - x0 + 1, bh = y1 - y0 + 1, nw = bw, nh = bh;
        switch (kind) {
            case ROT_CW: case ROT_CCW: nw = bh; nh = bw; break;
            case SCALE_UP: nw = bw * 2; nh = bh * 2; break;
            case SCALE_DOWN: nw = (bw + 1) / 2; nh = (bh + 1) / 2; break;
            default: break;
        }
        int nx0 = x0, ny0 = y0;
        if (kind >= ROT_CW) {
            nx0 = (int) Math.round(x0 + bw / 2.0 - nw / 2.0);
            ny0 = (int) Math.round(y0 + bh / 2.0 - nh / 2.0);
        }
        ed.history.beginPaint();
        ed.growTo(Math.min(x0, nx0), Math.min(y0, ny0), Math.max(x1, nx0 + nw - 1), Math.max(y1, ny0 + nh - 1));
        pr = ed.proj;
        src = ed.sel;
        int[] p = ed.layer().px, copy = p.clone();
        int ec = ed.eraseColor();
        // lo que se transforma: lo seleccionado, o todo lo que cae en la caja si no hay selección
        for (int j = 0; j < bh; j++) {
            for (int i = 0; i < bw; i++) {
                int si = pr.widx(x0 + i, y0 + j);
                if (si >= 0 && (src == null || src[si])) p[si] = ec;
            }
        }
        boolean[] ns = new boolean[pr.ww * pr.wh];
        for (int j = 0; j < nh; j++) {
            for (int i = 0; i < nw; i++) {
                int u, v;
                switch (kind) {
                    case FLIP_H: u = bw - 1 - i; v = j; break;
                    case FLIP_V: u = i; v = bh - 1 - j; break;
                    case ROT_CW: u = j; v = bh - 1 - i; break;
                    case ROT_CCW: u = bw - 1 - j; v = i; break;
                    case SCALE_UP: u = i / 2; v = j / 2; break;
                    default: u = Math.min(bw - 1, 2 * i); v = Math.min(bh - 1, 2 * j); break;
                }
                int si = pr.widx(x0 + u, y0 + v);
                if (si < 0 || (src != null && !src[si])) continue;
                int di = pr.widx(nx0 + i, ny0 + j);
                if (di < 0) continue;
                p[di] = Pix.over(p[di], copy[si]);
                ns[di] = true;
            }
        }
        if (src != null) ed.sel = ns;
        ed.history.endPaint();
        ed.painter.changed();
    }

    /** Cambia el color 1 por el color 2 en la capa (o en la selección), con la tolerancia de la varita. */
    public void replaceColor() {
        if (!ed.layer().visible) { ed.toast("La capa está oculta"); return; }
        ed.history.beginPaint();
        int n = ed.painter.bind().replace(ed.primary, ed.secondary, ed.tol);
        ed.history.endPaint();
        ed.painter.changed();
        ed.toast(n == 0 ? "No hay píxeles de ese color" : I18n.f("Reemplazados {0} píxeles", n));
    }
}
