package nanoimagen.editor;

import nanoimagen.i18n.I18n;
import nanoimagen.model.Project;

/** Cambio de tamaño del lienzo (siempre en múltiplos de 16x16). */
public final class CanvasSize {
    private final Editor ed;

    public CanvasSize(Editor ed) { this.ed = ed; }

    /** Convierte píxeles a bloques enteros entre 1 y 64 (devuelve píxeles). */
    public static int snapToBlocks(double px) {
        return (int) Math.max(1, Math.min(64, Math.round(px / Project.BLOCK))) * Project.BLOCK;
    }

    /**
     * Cambia el tamaño del marco. Los píxeles no se tocan: lo que queda fuera del marco sigue existiendo en el mundo
     * (y reaparece si se vuelve a agrandar); si el marco nuevo sale del mundo, este crece.
     */
    public void resizeTo(int nw, int nh) {
        final Project proj = ed.proj;
        if (nw == proj.w && nh == proj.h) return;
        final int ow = proj.w, oh = proj.h;
        ed.growTo(0, 0, nw - 1, nh - 1);
        proj.w = nw;
        proj.h = nh;
        ed.sel = null;
        ed.touch();
        if (!ed.view.fits(nw, nh)) ed.view.fit();
        ed.history.push(new History.Entry(() -> {
            proj.w = ow;
            proj.h = oh;
            ed.sel = null;
            ed.touch();
        }, () -> {
            proj.w = nw;
            proj.h = nh;
            ed.sel = null;
            ed.touch();
        }));
        ed.toast(I18n.f("Lienzo: {0} x {1} px", nw, nh));
    }
}
