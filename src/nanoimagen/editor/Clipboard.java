package nanoimagen.editor;

import nanoimagen.i18n.I18n;
import nanoimagen.model.Pix;
import nanoimagen.model.Project;

/** Copiar, cortar y pegar píxeles (el portapapeles es interno del editor). */
public final class Clipboard {
    private final Editor ed;
    private int[] clipX, clipY, clipC;

    public Clipboard(Editor ed) { this.ed = ed; }

    public void copy() {
        boolean[] sel = ed.sel;
        Project p = ed.proj;
        if (sel == null) { ed.toast("No hay nada seleccionado"); return; }
        int n = 0, minx = Integer.MAX_VALUE, miny = Integer.MAX_VALUE;
        for (int i = 0; i < sel.length; i++) {
            if (!sel[i]) continue;
            n++;
            minx = Math.min(minx, i % p.ww);
            miny = Math.min(miny, i / p.ww);
        }
        clipX = new int[n];
        clipY = new int[n];
        clipC = new int[n];
        int k = 0;
        for (int i = 0; i < sel.length; i++) {
            if (!sel[i]) continue;
            clipX[k] = i % p.ww - minx;
            clipY[k] = i / p.ww - miny;
            clipC[k] = ed.layer().px[i];
            k++;
        }
        ed.toast(I18n.f("Copiado ({0} píxeles)", n));
    }

    public void cut() {
        copy();
        ed.selection.clear();
    }

    /** Pega en la esquina visible del lienzo y deja la selección lista para mover. */
    public void paste() {
        Project p = ed.proj;
        if (clipC == null) { ed.toast("El portapapeles está vacío"); return; }
        if (!ed.layer().visible) { ed.toast("La capa está oculta"); return; }
        int x0 = Math.max(0, ed.view.toX(ed.view.areaX)), y0 = Math.max(0, ed.view.toY(ed.view.areaY));
        ed.history.beginPaint();
        int mx = 0, my = 0;
        for (int k = 0; k < clipC.length; k++) { mx = Math.max(mx, clipX[k]); my = Math.max(my, clipY[k]); }
        ed.growTo(x0, y0, x0 + mx, y0 + my);
        p = ed.proj;
        boolean[] ns = new boolean[p.ww * p.wh];
        int[] px = ed.layer().px;
        for (int k = 0; k < clipC.length; k++) {
            int i = p.widx(x0 + clipX[k], y0 + clipY[k]);
            if (i < 0) continue;
            px[i] = Pix.over(px[i], clipC[k]);
            ns[i] = true;
        }
        ed.sel = ns;
        ed.modMode = false;
        ed.history.endPaint();
        ed.tool = Tool.MOVE;
        ed.painter.changed();
    }
}
