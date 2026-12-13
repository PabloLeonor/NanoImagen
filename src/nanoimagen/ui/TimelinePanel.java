package nanoimagen.ui;

import nanoimagen.i18n.I18n;
import nanoimagen.editor.Editor;
import nanoimagen.editor.Place;
import nanoimagen.gfx.Gfx;
import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Pix;
import nanoimagen.model.Project;
import nanoimagen.ui.dialogs.InterpDlg;
import nanoimagen.ui.dialogs.LayerDlg;
import nanoimagen.ui.dialogs.RefDlg;
import nanoimagen.ui.dialogs.TagDlg;

import static nanoimagen.ui.Layout.*;
import static nanoimagen.ui.Widgets.c;

/**
 * Línea de tiempo debajo del lienzo: una cuadrícula con las capas en filas (la de arriba primero) y los fotogramas en
 * columnas. Cada celda enseña en pequeño el contenido de esa capa en ese fotograma. Una imagen que dura varios
 * fotogramas (celdas enlazadas) se ve como una barra continua.
 */
public final class TimelinePanel {
    private static final int LW = 252, HDR = 20, RH = 32, CW = 54, GAP = 8;

    private final Editor ed;
    private final Widgets ui;
    private int firstCol, firstRow;

    public TimelinePanel(Editor ed, Widgets ui) {
        this.ed = ed;
        this.ui = ui;
    }

    /** Columnas y filas que caben en la cuadrícula. */
    private int visibleCols() { return Math.max(1, (TL_W - LW - GAP * 2 - 4) / CW); }

    private int visibleRows() { return Math.max(1, (TL_H - 72 - HDR - 4) / RH); }

    /** Mueve la cuadrícula para que la celda actual quede a la vista. */
    private void follow() {
        Project p = ed.proj;
        int vc = visibleCols(), vr = visibleRows(), n = p.frames.get(0).layers.size();
        if (ed.fi < firstCol) firstCol = ed.fi;
        if (ed.fi >= firstCol + vc) firstCol = ed.fi - vc + 1;
        firstCol = Math.max(0, Math.min(firstCol, Math.max(0, p.frames.size() - vc)));
        int row = n - 1 - ed.li;
        if (row < firstRow) firstRow = row;
        if (row >= firstRow + vr) firstRow = row - vr + 1;
        firstRow = Math.max(0, Math.min(firstRow, Math.max(0, n - vr)));
    }

    /** La rueda sobre la línea de tiempo desplaza los fotogramas. */
    public void wheel(int rot) {
        int vc = visibleCols();
        firstCol = Math.max(0, Math.min(firstCol + (rot > 0 ? 3 : -3), Math.max(0, ed.proj.frames.size() - vc)));
        ed.need();
    }

    public static boolean inside(int x, int y) { return x >= TL_X && y >= TL_Y && x < TL_X + TL_W && y < TL_Y + TL_H; }

    public void draw(Gfx g) {
        Project p = ed.proj;
        int x0 = TL_X, y0 = TL_Y;
        g.fillRect(x0, y0, TL_W, TL_H, c(Theme.PANEL));
        g.hline(x0, y0, TL_W, c(Theme.BORDER));
        follow();

        // fila 1: fotogramas y animación
        int x = x0 + 8, y = y0 + 6;
        x = ui.ibtn(g, x, y, "⊕", "Nuevo fotograma", false, ed.frames::add);
        x = ui.ibtn(g, x, y, "⧉", "Duplicar fotograma", false, ed.frames::duplicate);
        x = ui.ibtn(g, x, y, "🗑", "Borrar fotograma", false, ed.frames::delete);
        x = ui.ibtn(g, x, y, "◀", "Mover fotograma a la izquierda", false, () -> ed.frames.move(-1));
        x = ui.ibtn(g, x, y, "▶", "Mover fotograma a la derecha", false, () -> ed.frames.move(1));
        x += 10;
        x = ui.ibtn(g, x, y, ed.playing ? "⏹" : "▶", ed.playing ? "Parar animación (Espacio)" : "Animar (Espacio)",
                ed.playing, ed.frames::togglePlay);
        ui.button(g, x, y, 26, 26, "⊖", "Menos retardo del fotograma", false, () -> ed.frames.changeDelay(-10));
        g.textCentered(x + 28, y, 68, 26, ed.frame().delayMs + " ms", c(Theme.TEXT));
        ui.button(g, x + 98, y, 26, 26, "⊕", "Más retardo del fotograma", false, () -> ed.frames.changeDelay(10));
        x += 138;
        // celdas
        x = ui.ibtn(g, x, y, "⛓", "Enlazar la celda con la del fotograma anterior (la misma imagen dura más)", false, ed.cels::linkWithPrev);
        x = ui.ibtn(g, x, y, "⇥", "Extender la celda al fotograma siguiente (lo crea si hace falta)", false, ed.cels::extend);
        x = ui.ibtn(g, x, y, "✂", "Separar la celda: copia propia de la imagen", false, ed.cels::unlink);
        x = ui.ibtn(g, x, y, "⤳", "Interpolar movimiento entre fotogramas", false, () -> ui.modals.push(new InterpDlg()));
        x += 10;
        // etiquetas de animación
        x = ui.ibtn(g, x, y, "🏷", "Nueva etiqueta de animación (rango de fotogramas)", false,
                () -> ui.modals.push(new TagDlg(-1, I18n.t("etiqueta"), ed.fi, ed.fi, ed.proj.frames.size())));
        for (int k = 0; k < p.tags.size(); k++) {
            final int ti = k;
            Project.Tag tg = p.tags.get(k);
            String lb = tg.name + " " + (tg.from + 1) + "-" + (tg.to + 1);
            int cw = g.textWidth(lb) + 14;
            if (x + cw > x0 + TL_W - 8) break;
            ui.button(g, x, y, cw, 26, lb, "Clic: ver solo esta animación y ir a ella  |  clic der.: editar o borrar",
                    ed.previewTag == ti,
                    () -> { ed.previewTag = ed.previewTag == ti ? -1 : ti; if (ed.previewTag >= 0) ed.frames.select(tg.from); },
                    () -> ui.modals.push(new TagDlg(ti, tg.name, tg.from, tg.to, ed.proj.frames.size())), null);
            x += cw + 4;
        }

        // fila 2: capas (botones) y extensiones
        y += 32;
        x = x0 + 8;
        x = ui.ibtn2(g, x, y, "⊕", "Nueva capa", ed.layers::add);
        x = ui.ibtn2(g, x, y, "⧉", "Duplicar capa", ed.layers::duplicate);
        x = ui.ibtn2(g, x, y, "🗑", "Borrar capa", ed.layers::delete);
        x = ui.ibtn2(g, x, y, "▲", "Subir capa", () -> ed.layers.move(1));
        x = ui.ibtn2(g, x, y, "▼", "Bajar capa", () -> ed.layers.move(-1));
        x = ui.ibtn2(g, x, y, "⇊", "Unir con la capa de abajo", ed.layers::mergeDown);
        x = ui.ibtn2(g, x, y, "⚙", "Propiedades de la capa: nombre, opacidad, mezcla", () -> ui.modals.push(new LayerDlg(ed.layer())));
        x = ui.ibtn2(g, x, y, "🖼", "Imagen de referencia para calcar", () -> ui.modals.push(new RefDlg(ed.commands::loadReference)));
        x = ui.ibtn2(g, x, y, "⇩", "Unir con la capa de abajo solo en los fotogramas elegidos", ed.cels::mergeDownInSelected);
        x = ui.ibtn2(g, x, y, "▦", "Aplanar: juntar todas las capas visibles en la capa actual, solo en los fotogramas elegidos", ed.cels::flattenSelected);
        ui.strip(g, Place.LAYERS, x + 6, y, x0 + 520, 26);
        ui.strip(g, Place.FRAMES, x0 + 530, y, x0 + TL_W - 8, 26);

        // cuadrícula
        int gx = x0 + LW + GAP, gy = y + 32;
        int vc = visibleCols(), vr = visibleRows(), nl = p.frames.get(0).layers.size(), nf = p.frames.size();
        // cabecera con los números de fotograma
        for (int k = 0; k < vc && firstCol + k < nf; k++) {
            final int fi = firstCol + k;
            int cx = gx + k * CW;
            boolean cur = fi == ed.fi, sel = ed.selFrames().contains(fi);
            g.fillRect(cx, gy, CW - 2, HDR, cur ? c(Theme.ACTIVE) : sel ? c(Theme.HOT) : c(Theme.BTN));
            g.rect(cx, gy, CW - 2, HDR, cur ? 0xFFFFFFFF : c(Theme.BORDER));
            g.textCentered(cx, gy, CW - 2, HDR, (cur ? "▼ " : "") + (fi + 1), cur ? c(Theme.ACTIVE_TEXT) : c(Theme.TEXT));
            for (int q = 0; q < p.tags.size(); q++) {
                Project.Tag tg = p.tags.get(q);
                if (fi >= tg.from && fi <= tg.to) g.fillRect(cx, gy - 3, CW - 2, 2, q == ed.previewTag ? c(Theme.TOAST) : c(Theme.GRID_BLOCK));
            }
            if (ed.mx >= cx && ed.my >= gy && ed.mx < cx + CW - 2 && ed.my < gy + HDR) ui.tip = I18n.f("Fotograma {0}: {1} ms", fi + 1, p.frames.get(fi).delayMs) + "  |  " + I18n.t("Mayús+clic: rango  |  Ctrl+clic: añadir o quitar");
            ui.region(cx, gy, CW - 2, HDR, () -> ed.clickFrame(fi), null, null);
        }
        gy += HDR + 3;
        // filas: la capa de arriba primero
        for (int r = 0; r < vr && firstRow + r < nl; r++) {
            final int li = nl - 1 - (firstRow + r);
            int ry = gy + r * RH;
            Layer cl = ed.frame().layers.get(li);
            boolean curRow = li == ed.li;
            g.fillRect(x0 + 8, ry, LW - 8, RH - 2, curRow ? c(Theme.ACTIVE) : c(Theme.BTN));
            g.rect(x0 + 8, ry, LW - 8, RH - 2, c(Theme.BORDER));
            int fg = curRow ? c(Theme.ACTIVE_TEXT) : c(Theme.TEXT);
            g.textCentered(x0 + 10, ry, 20, RH - 2, cl.visible ? "👁" : "⊘", cl.visible ? fg : c(Theme.DIM));
            if (ed.mx >= x0 + 10 && ed.my >= ry && ed.mx < x0 + 30 && ed.my < ry + RH - 2) ui.tip = "Mostrar / ocultar capa";
            ui.region(x0 + 10, ry, 20, RH - 2, () -> ed.layers.toggleVisible(li), null, null);
            String label = LayersPanel.shown(cl.name) + (cl.opacity < 255 ? "  " + Math.round(cl.opacity * 100f / 255) + "%" : "")
                    + (cl.blend != 0 ? "  " + I18n.t(Pix.BLEND_NAMES[cl.blend]) : "");
            g.rawText(x0 + 36, ry + 9, label, cl.visible ? fg : c(Theme.DIM));
            if (ed.mx >= x0 + 32 && ed.my >= ry && ed.mx < x0 + LW && ed.my < ry + RH - 2) ui.tip = "Clic: elegir capa  |  doble clic: propiedades (nombre, opacidad, mezcla)";
            ui.region(x0 + 32, ry, LW - 32, RH - 2, () -> ed.layers.select(li), null, () -> ui.modals.push(new LayerDlg(cl))).tip = "@capa" + li;

            for (int k = 0; k < vc && firstCol + k < nf; k++) {
                final int fi = firstCol + k;
                int cx = gx + k * CW;
                cell(g, cx, ry, fi, li);
                if (ed.mx >= cx && ed.my >= ry && ed.mx < cx + CW - 2 && ed.my < ry + RH - 2) {
                    ui.tip = ed.cels.heldFromPrev(fi, li) ? "Celda mantenida: es la misma imagen que la del fotograma anterior" : "Clic: elegir esta celda";
                }
                ui.region(cx, ry, CW - 2, RH - 2, () -> { ed.frames.select(fi); ed.layers.select(li); }, null, null);
            }
        }
        // indicadores de que hay más
        if (firstCol > 0) g.text(gx - 8, gy + 4, "◀", c(Theme.DIM));
        if (firstCol + vc < nf) g.text(gx + vc * CW, gy + 4, "▶", c(Theme.DIM));
        if (firstRow > 0) g.text(x0 + LW - 12, gy - HDR - 2, "▲", c(Theme.DIM));
        if (firstRow + vr < nl) g.text(x0 + LW - 12, gy + vr * RH, "▼", c(Theme.DIM));
    }

    /** Una celda: miniatura de esa capa en ese fotograma, o la continuación de la imagen del fotograma anterior. */
    private void cell(Gfx g, int cx, int ry, int fi, int li) {
        Project p = ed.proj;
        Layer l = p.frames.get(fi).layers.get(li);
        boolean cur = fi == ed.fi && li == ed.li, colCur = fi == ed.fi;
        int bg = cur ? c(Theme.ACTIVE) : colCur ? c(Theme.HOT) : c(Theme.BTN);
        int w = CW - 2, h = RH - 2;
        g.fillRect(cx, ry, w, h, bg);
        boolean held = ed.cels.heldFromPrev(fi, li);
        boolean linked = held || (fi + 1 < p.frames.size() && ed.cels.heldFromPrev(fi + 1, li));
        if (held) {
            // continuación: una barra que une con la celda anterior
            g.fillRect(cx - 2, ry + h / 2 - 2, w + 2, 5, c(Theme.GRID_BLOCK));
            g.fillRect(cx + w - 6, ry + h / 2 - 5, 3, 11, c(Theme.GRID_BLOCK));
        } else {
            thumb(g, cx + 2, ry + 2, w - 4, h - 4, l, p);
        }
        g.rect(cx, ry, w, h, cur ? 0xFFFFFFFF : linked ? c(Theme.GRID_BLOCK) : c(Theme.BORDER));
        if (cur) g.rect(cx + 1, ry + 1, w - 2, h - 2, 0xFF000000);
    }

    /** Miniatura de una celda: sus píxeles dentro del marco, sobre ajedrez. */
    private void thumb(Gfx g, int x, int y, int bw, int bh, Layer l, Project p) {
        double s = Math.min((double) bw / p.w, (double) bh / p.h);
        int tw = Math.max(1, (int) (p.w * s)), th = Math.max(1, (int) (p.h * s));
        int tx = x + (bw - tw) / 2, ty = y + (bh - th) / 2;
        if (l.px.length != p.ww * p.wh) return;
        for (int j = 0; j < th; j++) {
            int iy = Math.min(p.h - 1, (int) (j / s));
            for (int i = 0; i < tw; i++) {
                int ix = Math.min(p.w - 1, (int) (i / s));
                int col = l.px[(iy + p.fy) * p.ww + ix + p.fx];
                int chk = (((i >> 2) + (j >> 2)) & 1) == 0 ? 0xFFCCCCCC : 0xFF9A9A9A;
                int out = (col >>> 24) == 0 ? chk : Pix.over(chk, col);
                g.set(tx + i, ty + j, l.visible ? out : Pix.lerp(out, 0xFF202020, 0.6));
            }
        }
    }
}
