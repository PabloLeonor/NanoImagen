package nanoimagen.editor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

import nanoimagen.model.Pix;

/**
 * Algoritmos de dibujo sobre un array de píxeles, respetando la selección (si existe).
 * Las coordenadas que recibe son del marco del dibujo (pueden ser negativas o pasar del ancho: se dibuja también fuera
 * del marco, dentro del mundo); {@code w, h} son las medidas del array (el mundo) y {@code fx, fy} dónde está el marco.
 */
public final class Raster {
    public int[] px;
    public int w, h;
    /** Posición y tamaño del marco: la simetría y el mosaico se calculan respecto a él. */
    public int fx, fy, fw, fh;
    public boolean[] sel;
    /** Grosor del pincel / de las líneas y contornos. */
    public int size = 1;

    public Raster bind(int[] px, nanoimagen.model.Project p, boolean[] sel) {
        this.px = px;
        this.w = p.ww;
        this.h = p.wh;
        this.fx = p.fx;
        this.fy = p.fy;
        this.fw = p.w;
        this.fh = p.h;
        this.sel = sel;
        return this;
    }

    /** Atajo para un array cuyo mundo es justo el marco (w x h). */
    public Raster bind(int[] px, int w, int h, boolean[] sel) {
        return bind(px, new nanoimagen.model.Project(w, h, 0, false), sel);
    }

    /** Límites (en coordenadas del marco) de lo que se puede pintar: todo el mundo. */
    private int minX() { return -fx; }
    private int minY() { return -fy; }
    private int maxX() { return w - 1 - fx; }
    private int maxY() { return h - 1 - fy; }

    /** Simetría (espejo respecto al centro del lienzo) y tramado: 0 ninguno, 1 = 50 %, 2 = 25 %, 3 = 75 %. */
    public boolean symX, symY, wrap;
    public int dither;

    private boolean dithered(int x, int y) {
        switch (dither) {
            case 1: return ((x + y) & 1) != 0;
            case 2: return !((x & 1) == 0 && (y & 1) == 0);
            case 3: return (x & 1) == 1 && (y & 1) == 1;
            default: return false;
        }
    }

    private void put(int x, int y, int c) {
        if (wrap) {
            x = Math.floorMod(x, fw);
            y = Math.floorMod(y, fh);
        }
        int a = x + fx, b = y + fy;
        if (a < 0 || b < 0 || a >= w || b >= h) return;
        int i = b * w + a;
        if (sel != null && !sel[i]) return;
        if (dither != 0 && dithered(x, y)) return;
        px[i] = c;
    }

    public void plot(int x, int y, int c) {
        put(x, y, c);
        if (symX) put(fw - 1 - x, y, c);
        if (symY) put(x, fh - 1 - y, c);
        if (symX && symY) put(fw - 1 - x, fh - 1 - y, c);
    }

    /** Sello del pincel centrado en (cx,cy): cuadrado hasta 2, redondo desde 3. */
    public void stamp(int cx, int cy, int c) {
        if (size <= 1) {
            plot(cx, cy, c);
            return;
        }
        int lo = -(size - 1) / 2, hi = lo + size - 1;
        double ctr = (lo + hi) / 2.0, rr = size * size / 4.0 - 0.5;
        for (int dy = lo; dy <= hi; dy++) {
            for (int dx = lo; dx <= hi; dx++) {
                if (size >= 3) {
                    double ex = dx - ctr, ey = dy - ctr;
                    if (ex * ex + ey * ey > rr) continue;
                }
                plot(cx + dx, cy + dy, c);
            }
        }
    }

    /** Bresenham con el sello del pincel. */
    public void line(int x0, int y0, int x1, int y1, int c) {
        int dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        while (true) {
            stamp(x0, y0, c);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x0 += sx; }
            if (e2 <= dx) { err += dx; y0 += sy; }
        }
    }

    // mode: 0 = solo contorno (c1), 1 = relleno sólido (c1), 2 = contorno (c1) + relleno (c2)

    public void rect(int x0, int y0, int x1, int y1, int mode, int c1, int c2) {
        int t = size;
        for (int y = Math.max(minY(), y0); y <= Math.min(maxY(), y1); y++) {
            for (int x = Math.max(minX(), x0); x <= Math.min(maxX(), x1); x++) {
                boolean inner = x >= x0 + t && x <= x1 - t && y >= y0 + t && y <= y1 - t;
                put(x, y, mode, inner, c1, c2);
            }
        }
    }

    public void ellipse(int x0, int y0, int x1, int y1, int mode, int c1, int c2) {
        double rx = (x1 - x0 + 1) / 2.0, ry = (y1 - y0 + 1) / 2.0;
        double cx = x0 + rx, cy = y0 + ry;
        double irx = rx - size, iry = ry - size;
        for (int y = Math.max(minY(), y0); y <= Math.min(maxY(), y1); y++) {
            for (int x = Math.max(minX(), x0); x <= Math.min(maxX(), x1); x++) {
                double dx = x + 0.5 - cx, dy = y + 0.5 - cy;
                if ((dx / rx) * (dx / rx) + (dy / ry) * (dy / ry) > 1) continue;
                boolean inner = irx > 0 && iry > 0 && (dx / irx) * (dx / irx) + (dy / iry) * (dy / iry) <= 1;
                put(x, y, mode, inner, c1, c2);
            }
        }
    }

    /** Triángulo isósceles inscrito en el rectángulo (vértice arriba, base abajo). */
    public void triangle(int x0, int y0, int x1, int y1, int mode, int c1, int c2) {
        // Por filas: la fila i mide (i+1)/alto del ancho total, así el vértice siempre ocupa al menos un píxel.
        double bw = x1 - x0 + 1, bh = y1 - y0 + 1, cx = (x0 + x1 + 1) / 2.0;
        double slope = (bw / 2) / bh, k = Math.sqrt(1 + slope * slope); // k: grosor horizontal de un borde inclinado
        for (int y = Math.max(minY(), y0); y <= Math.min(maxY(), y1); y++) {
            double half = (bw / 2) * (y - y0 + 1) / bh, left = cx - half, right = cx + half;
            for (int x = Math.max(minX(), x0); x <= Math.min(maxX(), x1); x++) {
                double c = x + 0.5;
                if (c < left - 1e-9 || c > right + 1e-9) continue;
                boolean inner = y > y0 && y <= y1 - size && c >= left + size * k && c <= right - size * k;
                put(x, y, mode, inner, c1, c2);
            }
        }
    }

    private void put(int x, int y, int mode, boolean inner, int c1, int c2) {
        if (mode == 1) plot(x, y, c1);
        else if (!inner) plot(x, y, c1);
        else if (mode == 2) plot(x, y, c2);
    }

    public void spray(int cx, int cy, int c, Random rnd) {
        double rad = size * 2 + 3;
        int n = Math.max(4, (int) (rad * rad * 0.4));
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = Math.sqrt(rnd.nextDouble()) * rad;
            plot(cx + (int) Math.round(Math.cos(a) * d), cy + (int) Math.round(Math.sin(a) * d), c);
        }
    }

    /** Cubo de pintura (relleno contiguo de color exacto). La selección actúa de barrera. */
    public void fill(int sx, int sy, int color) {
        int ax = sx + fx, ay = sy + fy;
        if (ax < 0 || ay < 0 || ax >= w || ay >= h) return;
        int start = ay * w + ax;
        if (sel != null && !sel[start]) return;
        final int target = px[start];
        if (target == color && dither == 0) return;
        if (dither == 0) {
            flood(w, h, ax, ay, i -> px[i] == target && (sel == null || sel[i]), i -> px[i] = color);
            return;
        }
        // relleno tramado: primero se marca la región y luego se pintan solo los píxeles que toca
        final boolean[] m = new boolean[w * h];
        flood(w, h, ax, ay, i -> !m[i] && px[i] == target && (sel == null || sel[i]), i -> m[i] = true);
        for (int i = 0; i < m.length; i++) if (m[i] && !dithered(i % w - fx, i / w - fy)) px[i] = color;
    }

    /** Cambia por {@code to} todos los píxeles parecidos a {@code from} (tol 0..100). Devuelve cuántos cambió. */
    public int replace(int from, int to, int tol) {
        int n = 0, thr = tol * 255 / 100;
        for (int i = 0; i < px.length; i++) {
            if (sel != null && !sel[i]) continue;
            if (px[i] != to && Pix.dist(px[i], from) <= thr) { px[i] = to; n++; }
        }
        return n;
    }

    /** Varita mágica: máscara de la región contigua parecida al color pulsado (tol 0..100). */
    public static boolean[] wand(int[] src, int w, int h, int sx, int sy, int tol) {
        boolean[] m = new boolean[w * h];
        if (sx < 0 || sy < 0 || sx >= w || sy >= h) return m;
        final int seed = src[sy * w + sx], thr = tol * 255 / 100;
        flood(w, h, sx, sy, i -> !m[i] && Pix.dist(src[i], seed) <= thr, i -> m[i] = true);
        return m;
    }

    /** Relleno por líneas. ok(i) debe dejar de cumplirse tras set(i). */
    private static void flood(int w, int h, int sx, int sy, IntPredicate ok, IntConsumer set) {
        int[] st = new int[1024];
        int sp = 0;
        st[sp++] = sx;
        st[sp++] = sy;
        while (sp > 0) {
            int y = st[--sp], x = st[--sp];
            int row = y * w;
            if (!ok.test(row + x)) continue;
            int l = x, r = x;
            while (l > 0 && ok.test(row + l - 1)) l--;
            while (r < w - 1 && ok.test(row + r + 1)) r++;
            for (int k = l; k <= r; k++) set.accept(row + k);
            for (int dy = -1; dy <= 1; dy += 2) {
                int yy = y + dy;
                if (yy < 0 || yy >= h) continue;
                boolean in = false;
                for (int k = l; k <= r; k++) {
                    boolean m = ok.test(yy * w + k);
                    if (m && !in) {
                        if (sp + 2 > st.length) st = Arrays.copyOf(st, st.length * 2);
                        st[sp++] = k;
                        st[sp++] = yy;
                        in = true;
                    } else if (!m) in = false;
                }
            }
        }
    }

    /** Máscara de un polígono (par-impar) con vértices en coordenadas de píxel. */
    public static boolean[] polygon(List<int[]> pts, int w, int h, int fx, int fy) {
        boolean[] m = new boolean[w * h];
        int n = pts.size();
        for (int[] q : pts) {
            int qx = q[0] + fx, qy = q[1] + fy;
            if (qx >= 0 && qy >= 0 && qx < w && qy < h) m[qy * w + qx] = true;
        }
        if (n < 3) return m;
        List<Double> xs = new ArrayList<>();
        for (int y = 0; y < h; y++) {
            double yc = y + 0.5;
            xs.clear();
            for (int i = 0; i < n; i++) {
                int[] a = pts.get(i), b = pts.get((i + 1) % n);
                double ay = a[1] + fy + 0.5, by = b[1] + fy + 0.5;
                if ((ay <= yc && by > yc) || (by <= yc && ay > yc)) {
                    xs.add(a[0] + fx + 0.5 + (yc - ay) / (by - ay) * (b[0] - a[0]));
                }
            }
            xs.sort(null);
            for (int k = 0; k + 1 < xs.size(); k += 2) {
                int xa = (int) Math.ceil(xs.get(k) - 0.5), xb = (int) Math.floor(xs.get(k + 1) - 0.5);
                for (int x = Math.max(0, xa); x <= Math.min(w - 1, xb); x++) m[y * w + x] = true;
            }
        }
        return m;
    }

    /** Combina máscaras: op 0 = reemplazar, 1 = añadir, 2 = restar. Devuelve null si queda vacía. */
    public static boolean[] combine(boolean[] cur, boolean[] add, int op) {
        boolean[] out;
        if (op == 0 || cur == null) {
            out = op == 2 ? null : add.clone();
        } else {
            out = cur.clone();
            for (int i = 0; i < out.length; i++) {
                if (op == 1) out[i] |= add[i];
                else if (add[i]) out[i] = false;
            }
        }
        if (out == null) return null;
        for (boolean b : out) if (b) return out;
        return null;
    }
}
