package nanoimagen.ui;

import nanoimagen.i18n.I18n;
import java.util.ArrayList;
import java.util.List;

import nanoimagen.editor.Editor;
import nanoimagen.editor.Pointer;
import nanoimagen.editor.Tool;
import nanoimagen.gfx.Gfx;
import nanoimagen.model.Pix;
import nanoimagen.model.Project;

import static nanoimagen.ui.Layout.*;
import static nanoimagen.ui.Widgets.c;

/** El lienzo: dibujo, fotogramas fantasma, mosaico, referencia, rejillas, selección y tiradores. */
public final class CanvasPanel {
    private final Editor ed;
    private final Widgets ui;

    public CanvasPanel(Editor ed, Widgets ui) {
        this.ed = ed;
        this.ui = ui;
    }

    public void draw(Gfx g) {
        g.clip(CV_X, CV_Y, CV_W, CV_H);
        g.fillRect(CV_X, CV_Y, CV_W, CV_H, c(Theme.CANVAS));
        Project p = ed.proj;
        int z = ed.view.zoom, w = p.w, h = p.h, ox = ed.view.ox, oy = ed.view.oy;
        int[] flat = ed.frame().flat(p);
        // fotogramas fantasma (onion skin): los anteriores en rojo y los siguientes en azul
        List<int[]> ghosts = new ArrayList<>();
        List<int[]> ghostInfo = new ArrayList<>();
        for (int k = 1; k <= ed.onion; k++) {
            for (int dir = -1; dir <= 1; dir += 2) {
                int fi = ed.fi + dir * k;
                if (fi < 0 || fi >= p.frames.size()) continue;
                ghosts.add(p.frames.get(fi).flat(p));
                ghostInfo.add(new int[]{dir < 0 ? 0xFFFF4040 : 0xFF4080FF, k == 1 ? 110 : 60});
            }
        }
        int t0 = ed.tile ? -1 : 0, t1 = ed.tile ? 1 : 0;
        for (int ty = t0; ty <= t1; ty++) {
            for (int tx = t0; tx <= t1; tx++) {
                paintImage(g, flat, ghosts, ghostInfo, ox + tx * w * z, oy + ty * h * z, tx == 0 && ty == 0);
            }
        }
        paintOutside(g, ed.frame().world(p), ox, oy);
        int x0 = Math.max(CV_X, ox), x1 = Math.min(CV_X + CV_W, ox + w * z);
        int y0 = Math.max(CV_Y, oy), y1 = Math.min(CV_Y + CV_H, oy + h * z);
        int gx = Math.max(0, x1 - x0), gy = Math.max(0, y1 - y0);
        if (ed.showPixelGrid && z >= 6) {
            for (int i = 0; i <= w; i++) g.vline(ox + i * z, y0, gy, c(Theme.GRID_PX));
            for (int j = 0; j <= h; j++) g.hline(x0, oy + j * z, gx, c(Theme.GRID_PX));
        }
        if (ed.showBlockGrid) {
            for (int i = 0; i <= w; i += Project.BLOCK) g.vline(ox + i * z, y0, gy, c(Theme.GRID_BLOCK));
            for (int j = 0; j <= h; j += Project.BLOCK) g.hline(x0, oy + j * z, gx, c(Theme.GRID_BLOCK));
        }
        g.rect(ox - 1, oy - 1, w * z + 2, h * z + 2, c(Theme.DIM));
        drawSelection(g);
        drawOverlays(g);
        g.noClip();
    }

    /** Una copia del dibujo en (ox, oy). Las copias del modo mosaico (center = false) salen atenuadas. */
    private void paintImage(Gfx g, int[] flat, List<int[]> ghosts, List<int[]> ghostInfo, int ox, int oy, boolean center) {
        Project p = ed.proj;
        int z = ed.view.zoom, w = p.w, h = p.h;
        boolean refOn = center && ed.ref.px != null && ed.ref.show;
        double rs = refOn ? Math.min((double) w / ed.ref.w, (double) h / ed.ref.h) : 1;
        double rox = refOn ? (w - ed.ref.w * rs) / 2 : 0, roy = refOn ? (h - ed.ref.h * rs) / 2 : 0;
        int x0 = Math.max(CV_X, ox), x1 = Math.min(CV_X + CV_W, ox + w * z);
        int y0 = Math.max(CV_Y, oy), y1 = Math.min(CV_Y + CV_H, oy + h * z);
        int bgc = c(Theme.CANVAS);
        for (int sy = y0; sy < y1; sy++) {
            int iy = (sy - oy) / z, row = iy * w, cy = (sy - oy) >> 3;
            for (int sx = x0; sx < x1; sx++) {
                int ix = (sx - ox) / z;
                int col = flat[row + ix];
                if ((col >>> 24) != 255) {
                    int base = ((((sx - ox) >> 3) + cy) & 1) == 0 ? 0xFFCCCCCC : 0xFF9A9A9A;
                    if (refOn) {
                        int rx = (int) (((sx - ox) / (double) z - rox) / rs), ry = (int) (((sy - oy) / (double) z - roy) / rs);
                        if (rx >= 0 && ry >= 0 && rx < ed.ref.w && ry < ed.ref.h) {
                            base = Pix.blend(base, ed.ref.px[ry * ed.ref.w + rx], 0, ed.ref.opacity);
                        }
                    }
                    for (int k = ghosts.size() - 1; k >= 0; k--) {
                        int gc = ghosts.get(k)[row + ix];
                        if ((gc >>> 24) == 0) continue;
                        int tint = ghostInfo.get(k)[0], al = (gc >>> 24) * ghostInfo.get(k)[1] / 255;
                        base = Pix.over(base, al << 24 | (Pix.lerp(gc | 0xFF000000, tint, 0.5) & 0xFFFFFF));
                    }
                    col = Pix.over(base, col);
                }
                g.set(sx, sy, center ? col : Pix.lerp(col, bgc | 0xFF000000, 0.55));
            }
        }
    }

    /** Lo que hay fuera del marco (dentro del mundo), atenuado: sigue existiendo y se puede tocar. */
    private void paintOutside(Gfx g, int[] world, int ox, int oy) {
        Project p = ed.proj;
        int z = ed.view.zoom, bgc = c(Theme.CANVAS) | 0xFF000000;
        int ix0 = Math.max(-p.fx, ed.view.toX(CV_X)), ix1 = Math.min(p.ww - p.fx - 1, ed.view.toX(CV_X + CV_W - 1));
        int iy0 = Math.max(-p.fy, ed.view.toY(CV_Y)), iy1 = Math.min(p.wh - p.fy - 1, ed.view.toY(CV_Y + CV_H - 1));
        for (int iy = iy0; iy <= iy1; iy++) {
            for (int ix = ix0; ix <= ix1; ix++) {
                if (ix >= 0 && iy >= 0 && ix < p.w && iy < p.h) continue;
                int col = world[(iy + p.fy) * p.ww + ix + p.fx];
                if ((col >>> 24) == 0) continue;
                int shown = Pix.lerp(Pix.over(bgc, col), bgc, 0.45);
                int sx0 = Math.max(CV_X, ox + ix * z), sx1 = Math.min(CV_X + CV_W, ox + (ix + 1) * z);
                int sy0 = Math.max(CV_Y, oy + iy * z), sy1 = Math.min(CV_Y + CV_H, oy + (iy + 1) * z);
                for (int sy = sy0; sy < sy1; sy++) for (int sx = sx0; sx < sx1; sx++) g.set(sx, sy, shown);
            }
        }
    }

    private void drawSelection(Gfx g) {
        boolean[] sel = ed.sel;
        if (sel == null) return;
        Project p = ed.proj;
        if (sel.length != p.ww * p.wh) return;
        int z = ed.view.zoom, w = p.ww, h = p.wh, ph = ed.selection.antPhase();
        int ix0 = Math.max(0, ed.view.toX(CV_X) + p.fx), ix1 = Math.min(w - 1, ed.view.toX(CV_X + CV_W) + p.fx),
                iy0 = Math.max(0, ed.view.toY(CV_Y) + p.fy), iy1 = Math.min(h - 1, ed.view.toY(CV_Y + CV_H) + p.fy);
        for (int iy = iy0; iy <= iy1; iy++) {
            for (int ix = ix0; ix <= ix1; ix++) {
                if (!sel[iy * w + ix]) continue;
                int sx = ed.view.ox + (ix - p.fx) * z, sy = ed.view.oy + (iy - p.fy) * z;
                if (ix == 0 || !sel[iy * w + ix - 1]) ants(g, sx, sy, 0, z, ph, true);
                if (ix == w - 1 || !sel[iy * w + ix + 1]) ants(g, sx + z - 1, sy, 0, z, ph, true);
                if (iy == 0 || !sel[(iy - 1) * w + ix]) ants(g, sx, sy, z, 0, ph, false);
                if (iy == h - 1 || !sel[(iy + 1) * w + ix]) ants(g, sx, sy + z - 1, z, 0, ph, false);
            }
        }
    }

    /** Segmento de "hormigas marchando": vertical si vertical, de longitud len. */
    private void ants(Gfx g, int x, int y, int lenX, int lenY, int phase, boolean vertical) {
        int len = vertical ? lenY : lenX;
        for (int i = 0; i < len; i++) {
            int px = vertical ? x : x + i, py = vertical ? y + i : y;
            g.set(px, py, (((px + py + phase) >> 2) & 1) == 0 ? 0xFFFFFFFF : 0xFF000000);
        }
    }

    private void drawOverlays(Gfx g) {
        int z = ed.view.zoom;
        // vista previa de la selección en curso
        if (ed.pointer.drag == Pointer.PAINT && ed.tool == Tool.SEL_RECT) {
            int x0 = ed.view.ox + Math.min(ed.pointer.sx, ed.pointer.lx) * z, y0 = ed.view.oy + Math.min(ed.pointer.sy, ed.pointer.ly) * z;
            int x1 = ed.view.ox + (Math.max(ed.pointer.sx, ed.pointer.lx) + 1) * z, y1 = ed.view.oy + (Math.max(ed.pointer.sy, ed.pointer.ly) + 1) * z;
            int ph = ed.selection.antPhase();
            ants(g, x0, y0, x1 - x0, 0, ph, false);
            ants(g, x0, y1 - 1, x1 - x0, 0, ph, false);
            ants(g, x0, y0, 0, y1 - y0, ph, true);
            ants(g, x1 - 1, y0, 0, y1 - y0, ph, true);
        } else if (ed.pointer.drag == Pointer.PAINT && ed.tool == Tool.SEL_FREE) {
            int[] prev = null;
            for (int[] pt : ed.pointer.lasso) {
                int sx = ed.view.ox + pt[0] * z + z / 2, sy = ed.view.oy + pt[1] * z + z / 2;
                if (prev != null) lineScreen(g, prev[0], prev[1], sx, sy, 0xFFFFFFFF);
                prev = new int[]{sx, sy};
            }
        }
        if (ed.pointer.drag == Pointer.PAINT && ed.tool == Tool.ZOOM) {
            int ph = ed.selection.antPhase(), x0 = Math.min(ed.pointer.zx, ed.pointer.zx2), y0 = Math.min(ed.pointer.zy, ed.pointer.zy2);
            int ww = Math.abs(ed.pointer.zx2 - ed.pointer.zx) + 1, hh = Math.abs(ed.pointer.zy2 - ed.pointer.zy) + 1;
            ants(g, x0, y0, ww, 0, ph, false);
            ants(g, x0, y0 + hh - 1, ww, 0, ph, false);
            ants(g, x0, y0, 0, hh, ph, true);
            ants(g, x0 + ww - 1, y0, 0, hh, ph, true);
        }
        // modo modificar: caja con tiradores para escalar, punto de giro y ángulo
        if (ed.modifyActive()) {
            int[] bb = ed.selection.box();
            if (bb != null) {
                int ph = ed.selection.antPhase();
                int bx0 = ed.view.ox + bb[0] * z, by0 = ed.view.oy + bb[1] * z, bx1 = ed.view.ox + bb[2] * z, by1 = ed.view.oy + bb[3] * z;
                ants(g, bx0, by0, bx1 - bx0, 0, ph, false);
                ants(g, bx0, by1 - 1, bx1 - bx0, 0, ph, false);
                ants(g, bx0, by0, 0, by1 - by0, ph, true);
                ants(g, bx1 - 1, by0, 0, by1 - by0, ph, true);
                for (int id = 0; id < 8; id++) {
                    int[] h = ed.pointer.handlePos(id);
                    g.fillRect(h[0] - 4, h[1] - 4, 9, 9, 0xFFDDDDE8);
                    g.rect(h[0] - 4, h[1] - 4, 9, 9, 0xFF000000);
                }
                if (ed.scaleW > 0) g.text(bx1 + 10, by1 + 6, ed.scaleW + " x " + ed.scaleH + " px", c(Theme.TEXT));
            }
            int px = ed.view.ox + (int) Math.round(ed.pivX * z), py = ed.view.oy + (int) Math.round(ed.pivY * z);
            if (ed.pointer.drag == Pointer.PAINT && ed.rotAngle != 0) {
                lineScreen(g, px, py, ed.mx, ed.my, 0xFF000000);
                lineScreen(g, px + 1, py, ed.mx + 1, ed.my, 0xFFFFFFFF);
                g.text(ed.mx + 12, ed.my + 12, Math.round(Math.toDegrees(ed.rotAngle)) + "°", c(Theme.TEXT));
            }
            for (int r = -9; r <= 9; r++) {
                for (int t = -1; t <= 1; t++) {
                    g.set(px + r, py + t, Math.abs(t) == 1 ? 0xFF000000 : 0xFFFFFFFF);
                    g.set(px + t, py + r, Math.abs(t) == 1 ? 0xFF000000 : 0xFFFFFFFF);
                }
            }
            g.fillRect(px - 2, py - 2, 5, 5, 0xFFE03030);
            g.rect(px - 3, py - 3, 7, 7, 0xFFFFFFFF);
        }
        // cursor: píxel bajo el ratón
        if (z >= 4 && ed.tool != Tool.ZOOM && ed.pointer.drag == Pointer.NONE
                && ed.mx >= CV_X && ed.my >= CV_Y && ed.mx < CV_X + CV_W && ed.my < CV_Y + CV_H) {
            int sz = (ed.tool == Tool.PENCIL || ed.tool == Tool.ERASER || ed.tool == Tool.SPRAY) ? ed.size : 1;
            int lo = -(sz - 1) / 2;
            g.rect(ed.view.ox + (ed.hx + lo) * z, ed.view.oy + (ed.hy + lo) * z, sz * z, sz * z, 0xE0FFFFFF);
        }
        // tiradores de tamaño
        for (int id = 1; id <= 3; id++) {
            int[] r = ed.view.handleRect(id);
            g.fillRect(r[0], r[1], r[2], r[3], 0xFFDDDDE8);
            g.rect(r[0], r[1], r[2], r[3], 0xFF000000);
        }
        if (ed.pointer.drag == Pointer.RESIZE) {
            int ph = ed.selection.antPhase();
            int x0 = ed.view.ox, y0 = ed.view.oy, ww = ed.pointer.rw * z, hh = ed.pointer.rh * z;
            ants(g, x0, y0, ww, 0, ph, false);
            ants(g, x0, y0 + hh - 1, ww, 0, ph, false);
            ants(g, x0, y0, 0, hh, ph, true);
            ants(g, x0 + ww - 1, y0, 0, hh, ph, true);
            g.text(x0 + 6, y0 + hh + 20, I18n.f("{0} x {1} px ({2} x {3} bloques)", ed.pointer.rw, ed.pointer.rh, ed.pointer.rw / 16, ed.pointer.rh / 16), c(Theme.TEXT));
        }
    }

    private void lineScreen(Gfx g, int x0, int y0, int x1, int y1, int c) {
        int dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1, err = dx + dy;
        while (true) {
            g.set(x0, y0, c);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x0 += sx; }
            if (e2 <= dx) { err += dx; y0 += sy; }
        }
    }
}
