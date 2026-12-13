package nanoimagen.editor;

import java.util.Arrays;
import java.util.List;

import nanoimagen.model.Layer;
import nanoimagen.model.Pix;
import nanoimagen.model.Project;

/** Selección (máscara en {@code ed.sel}): crear, vaciar y mover su contenido. */
public final class Selection {
    private final Editor ed;
    // píxeles levantados mientras se mueve la selección
    private int[] mvX, mvY, mvC, base;

    public Selection(Editor ed) { this.ed = ed; }

    /** Fase de las hormigas marchantes del borde (0..7). */
    public int antPhase() { return (int) (System.currentTimeMillis() / 120 % 8); }

    public void selectAll() {
        ed.modMode = false;
        Project p = ed.proj;
        boolean[] m = new boolean[p.ww * p.wh];
        for (int y = 0; y < p.h; y++) Arrays.fill(m, (y + p.fy) * p.ww + p.fx, (y + p.fy) * p.ww + p.fx + p.w, true);
        ed.sel = m;
        ed.need();
    }

    public void deselect() {
        ed.modMode = false;
        ed.sel = null;
        ed.need();
    }

    /** Selecciona el rectángulo entre dos esquinas (coordenadas del marco; puede salirse de él). {@code op}: 0 reemplaza, 1 suma, 2 resta. */
    public void selectRect(int x0, int y0, int x1, int y1, int op) {
        if (x0 == x1 && y0 == y1) { if (op == 0) ed.sel = null; return; }
        Project p = ed.proj;
        boolean[] m = new boolean[p.ww * p.wh];
        for (int y = Math.max(-p.fy, Math.min(y0, y1)); y <= Math.min(p.wh - 1 - p.fy, Math.max(y0, y1)); y++) {
            for (int x = Math.max(-p.fx, Math.min(x0, x1)); x <= Math.min(p.ww - 1 - p.fx, Math.max(x0, x1)); x++) {
                m[(y + p.fy) * p.ww + x + p.fx] = true;
            }
        }
        ed.sel = Raster.combine(ed.sel, m, op);
    }

    /** Selecciona el polígono trazado a mano alzada. */
    public void selectPolygon(List<int[]> points, int op) {
        if (points.size() < 3) { if (op == 0) ed.sel = null; return; }
        Project p = ed.proj;
        ed.sel = Raster.combine(ed.sel, Raster.polygon(points, p.ww, p.wh, p.fx, p.fy), op);
    }

    /** Vacía los píxeles seleccionados (con el color de borrar). */
    public void clear() {
        if (ed.sel == null) return;
        if (!ed.layer().visible) { ed.toast("La capa está oculta"); return; }
        ed.history.beginPaint();
        int ec = ed.eraseColor();
        int[] p = ed.layer().px;
        for (int i = 0; i < p.length; i++) if (ed.sel[i]) p[i] = ec;
        ed.history.endPaint();
        ed.painter.changed();
    }

    // ---------- mover ----------

    /** El mundo creció mientras se movía algo: lo guardado se recoloca. */
    void onGrow(Project.Grow g) {
        if (base != null) base = g.px(base, ed.eraseColor());
    }

    /** Levanta los píxeles seleccionados para arrastrarlos. */
    public void lift() {
        Layer l = ed.layer();
        Project p = ed.proj;
        boolean[] sel = ed.sel;
        ed.history.beginPaint();
        int n = 0;
        for (boolean b : sel) if (b) n++;
        mvX = new int[n];
        mvY = new int[n];
        mvC = new int[n];
        int k = 0, ec = ed.eraseColor();
        for (int i = 0; i < sel.length; i++) {
            if (!sel[i]) continue;
            mvX[k] = i % p.ww - p.fx;
            mvY[k] = i / p.ww - p.fy;
            mvC[k] = l.px[i];
            k++;
            l.px[i] = ec;
        }
        base = l.px.clone();
    }

    /** Coloca lo levantado desplazado (dx, dy) respecto a su origen. El mundo crece si hace falta para que nada se pierda. */
    public void moveTo(int dx, int dy) {
        if (mvX.length > 0) {
            int x0 = Integer.MAX_VALUE, y0 = x0, x1 = Integer.MIN_VALUE, y1 = x1;
            for (int k = 0; k < mvX.length; k++) {
                x0 = Math.min(x0, mvX[k] + dx); x1 = Math.max(x1, mvX[k] + dx);
                y0 = Math.min(y0, mvY[k] + dy); y1 = Math.max(y1, mvY[k] + dy);
            }
            ed.growTo(x0, y0, x1, y1);
        }
        Project p = ed.proj;
        Layer l = ed.layer();
        System.arraycopy(base, 0, l.px, 0, base.length);
        boolean[] ns = new boolean[p.ww * p.wh];
        for (int k = 0; k < mvX.length; k++) {
            int i = p.widx(mvX[k] + dx, mvY[k] + dy);
            if (i < 0) continue;
            l.px[i] = Pix.over(l.px[i], mvC[k]);
            ns[i] = true;
        }
        ed.sel = ns;
        ed.painter.changed();
    }

    // ---------- girar ----------

    /** Centro de la caja de la selección, en coordenadas continuas del marco (o null si no hay selección). */
    public double[] center() {
        if (ed.sel == null) return null;
        Project p = ed.proj;
        int x0 = Integer.MAX_VALUE, y0 = x0, x1 = Integer.MIN_VALUE, y1 = x1;
        for (int i = 0; i < ed.sel.length; i++) {
            if (!ed.sel[i]) continue;
            int x = i % p.ww - p.fx, y = i / p.ww - p.fy;
            x0 = Math.min(x0, x); x1 = Math.max(x1, x);
            y0 = Math.min(y0, y); y1 = Math.max(y1, y);
        }
        return x1 < x0 ? null : new double[]{(x0 + x1 + 1) / 2.0, (y0 + y1 + 1) / 2.0};
    }

    /** Entra en el modo modificar (escalar y girar) con el punto de giro en el centro de la selección. */
    public void enterModify() {
        double[] c = center();
        if (c == null) return;
        ed.modMode = true;
        ed.pivX = c[0];
        ed.pivY = c[1];
        ed.rotAngle = 0;
        ed.toast("Cuadritos: escalar (Mayús = proporcional) · Clic derecho: girar · Clic en la selección: salir");
        ed.need();
    }

    public void leaveModify() {
        ed.modMode = false;
        ed.toast("Modo mover: arrastra la selección. Clic sobre ella: escalar y girar");
        ed.need();
    }

    private boolean[] boxFor;
    private int[] boxVal;

    /** Caja de la selección en coordenadas del marco: {x0, y0, x1, y1} con x1,y1 EXCLUIDOS (bordes de píxel); null si no hay. */
    public int[] box() {
        if (ed.sel == null) return null;
        if (ed.sel == boxFor) return boxVal;
        Project p = ed.proj;
        int x0 = Integer.MAX_VALUE, y0 = x0, x1 = Integer.MIN_VALUE, y1 = x1;
        for (int i = 0; i < ed.sel.length; i++) {
            if (!ed.sel[i]) continue;
            int x = i % p.ww - p.fx, y = i / p.ww - p.fy;
            x0 = Math.min(x0, x); x1 = Math.max(x1, x);
            y0 = Math.min(y0, y); y1 = Math.max(y1, y);
        }
        boxFor = ed.sel;
        boxVal = x1 < x0 ? null : new int[]{x0, y0, x1 + 1, y1 + 1};
        return boxVal;
    }

    /** Pone lo levantado girado {@code ang} radianes alrededor de (px, py). En múltiplos de 90° el giro es exacto. */
    public void rotateTo(double ang, double px, double py) {
        double cs = Math.cos(ang), sn = Math.sin(ang);
        double q = Math.rint(ang / (Math.PI / 2));
        if (Math.abs(ang - q * Math.PI / 2) < 1e-9) {          // múltiplo de 90°: valores exactos
            int k = (int) (((long) q % 4 + 4) % 4);
            cs = k == 0 ? 1 : k == 2 ? -1 : 0;
            sn = k == 1 ? 1 : k == 3 ? -1 : 0;
        }
        transformTo(cs, -sn, px - (cs * px - sn * py), sn, cs, py - (sn * px + cs * py));
    }

    /** Pone lo levantado escalado (sx, sy; negativo = volteado) manteniendo fijo el punto (ax, ay). */
    public void scaleTo(double sx, double sy, double ax, double ay) {
        transformTo(sx, 0, ax * (1 - sx), 0, sy, ay * (1 - sy));
    }

    /**
     * Pone lo levantado transformado por destino = M · origen (M = [m00 m01 m02; m10 m11 m12]). Se parte siempre de lo
     * levantado (no se acumula error) y SIN suavizar: cada píxel de destino copia exactamente un píxel de origen (el que
     * más cae en él, como RotSprite), así que no salen colores ni transparencias nuevas.
     */
    private void transformTo(double m00, double m01, double m02, double m10, double m11, double m12) {
        if (mvX.length == 0) return;
        double det = m00 * m11 - m01 * m10;
        if (Math.abs(det) < 1e-12) return;
        int sx0 = Integer.MAX_VALUE, sy0 = sx0, sx1 = Integer.MIN_VALUE, sy1 = sx1;
        for (int k = 0; k < mvX.length; k++) {
            sx0 = Math.min(sx0, mvX[k]); sx1 = Math.max(sx1, mvX[k]);
            sy0 = Math.min(sy0, mvY[k]); sy1 = Math.max(sy1, mvY[k]);
        }
        int bw = sx1 - sx0 + 1, bh = sy1 - sy0 + 1;
        int[] grid = new int[bw * bh];
        boolean[] has = new boolean[bw * bh];
        for (int k = 0; k < mvX.length; k++) {
            int gi = (mvY[k] - sy0) * bw + mvX[k] - sx0;
            grid[gi] = mvC[k];
            has[gi] = true;
        }
        double[] cx = {sx0, sx1 + 1, sx0, sx1 + 1}, cy = {sy0, sy0, sy1 + 1, sy1 + 1};
        double dx0 = 1e18, dy0 = 1e18, dx1 = -1e18, dy1 = -1e18;
        for (int k = 0; k < 4; k++) {
            double rx = m00 * cx[k] + m01 * cy[k] + m02, ry = m10 * cx[k] + m11 * cy[k] + m12;
            dx0 = Math.min(dx0, rx); dx1 = Math.max(dx1, rx);
            dy0 = Math.min(dy0, ry); dy1 = Math.max(dy1, ry);
        }
        int ix0 = (int) Math.floor(dx0 + 1e-9), iy0 = (int) Math.floor(dy0 + 1e-9), ix1 = (int) Math.ceil(dx1 - 1e-9) - 1, iy1 = (int) Math.ceil(dy1 - 1e-9) - 1;
        ed.growTo(ix0, iy0, ix1, iy1);
        Project p = ed.proj;
        Layer l = ed.layer();
        System.arraycopy(base, 0, l.px, 0, base.length);
        boolean[] ns = new boolean[p.ww * p.wh];
        long area = (long) (ix1 - ix0 + 1) * (iy1 - iy0 + 1);
        int ss = area > 250_000 ? 1 : area > 40_000 ? 3 : 4;
        int[] hit = new int[ss * ss];
        for (int y = iy0; y <= iy1; y++) {
            for (int x = ix0; x <= ix1; x++) {
                int di = p.widx(x, y);
                if (di < 0) continue;
                int n = 0, center = -1;
                for (int j = 0; j < ss; j++) {
                    for (int i = 0; i < ss; i++) {
                        double X = x + (i + 0.5) / ss - m02, Y = y + (j + 0.5) / ss - m12;
                        double u = (m11 * X - m01 * Y) / det, v = (-m10 * X + m00 * Y) / det;     // transformación inversa
                        int gx = (int) Math.floor(u + 1e-9) - sx0, gy = (int) Math.floor(v + 1e-9) - sy0;
                        if (gx < 0 || gy < 0 || gx >= bw || gy >= bh || !has[gy * bw + gx]) continue;
                        hit[n++] = gy * bw + gx;
                        if (i == ss / 2 && j == ss / 2) center = gy * bw + gx;
                    }
                }
                if (n * 2 < ss * ss) continue;                       // menos de la mitad cubierta: queda vacío
                int best = center, bestN = 0;
                for (int k = 0; k < n; k++) {
                    int cnt = 0;
                    for (int m = 0; m < n; m++) if (hit[m] == hit[k]) cnt++;
                    if (cnt > bestN || (cnt == bestN && hit[k] == center)) { bestN = cnt; best = hit[k]; }
                }
                l.px[di] = Pix.over(l.px[di], grid[best]);
                ns[di] = true;
            }
        }
        ed.sel = ns;
        ed.painter.changed();
    }

    /** Suelta lo levantado en su sitio final y lo apunta en el historial. */
    public void drop(int dx, int dy) {
        moveTo(dx, dy);
        ed.history.endPaint();
        base = null;
    }

    /** Suelta lo girado donde está y lo apunta en el historial. */
    public void dropRotate() {
        ed.history.endPaint();
        base = null;
    }
}
