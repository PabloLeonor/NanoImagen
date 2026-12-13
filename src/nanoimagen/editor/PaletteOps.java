package nanoimagen.editor;

import nanoimagen.i18n.I18n;
import nanoimagen.model.Pix;
import nanoimagen.model.Project;

/** Colores activos y paleta. */
public final class PaletteOps {
    private final Editor ed;

    public PaletteOps(Editor ed) { this.ed = ed; }

    public void pick(int i, boolean secondaryBtn) {
        ed.slot = i;
        if (i >= ed.palSize()) return;
        if (secondaryBtn) ed.secondary = ed.palColor(i);
        else ed.primary = ed.palColor(i);
        ed.need();
    }

    public void swapColors() {
        int t = ed.primary;
        ed.primary = ed.secondary;
        ed.secondary = t;
        ed.need();
    }

    /** Rellena la paleta desde el hueco elegido con una rampa del color 1 al color 2. */
    public void makeRamp(int steps, boolean hsv) {
        Project p = ed.proj;
        if (p.indexed()) { ed.toast("Dibujo indexado: desindexa para crear una rampa"); return; }
        if (p.paletteLocked) { ed.toast("La paleta está fijada: desfíjala para crear una rampa"); return; }
        int n = Math.min(steps, 16 - ed.slot);
        for (int k = 0; k < n; k++) {
            double t = n == 1 ? 0 : k / (double) (n - 1);
            p.palette[ed.slot + k] = hsv ? Pix.lerpHsv(ed.primary, ed.secondary, t) : Pix.lerp(ed.primary, ed.secondary, t);
        }
        ed.dirty = true;
        ed.toast(I18n.f("Rampa de {0} colores desde el hueco {1}", n, ed.slot + 1));
        ed.need();
    }
}
