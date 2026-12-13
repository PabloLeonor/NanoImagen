package nanoimagen.ui.dialogs;

import nanoimagen.i18n.I18n;
import nanoimagen.editor.Editor;
import nanoimagen.model.Pix;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;

/** Rampa de color: rellena la paleta con un degradado. */
public final class RampDlg extends Dlg {
    private int steps = 8;
    private boolean hsv;
    private final int a, b, startSlot;

    public RampDlg(int a, int b, int startSlot) {
        super("Rampa de color", 480, 250);
        this.a = a;
        this.b = b;
        this.startSlot = startSlot;
    }

    @Override
    public void body(Kit k, int x, int y) {
        k.dim(x, y, I18n.f("Del color 1 al color 2, empezando en el hueco {0} de la paleta.", startSlot + 1));
        k.dim(x, y + 30, "Pasos");
        k.spin(x + 50, y + 26, 130, steps, 2, 16, v -> steps = v);
        k.radio(x + 210, y + 30, "Mezcla RGB", !hsv, () -> hsv = false);
        k.radio(x + 330, y + 30, "Por tono", hsv, () -> hsv = true);
        int n = Math.min(steps, 16 - startSlot);
        int sw = Math.min(26, 420 / Math.max(1, n));
        for (int i = 0; i < n; i++) {
            double t = n == 1 ? 0 : i / (double) (n - 1);
            k.swatch(x + i * sw, y + 78, sw, 36, hsv ? Pix.lerpHsv(a, b, t) : Pix.lerp(a, b, t));
        }
        if (n < steps) k.dim(x, y + 122, I18n.f("Solo caben {0} colores desde ese hueco.", n));
        int by2 = y + 148;
        k.button(bx + w - 14 - 96 * 2 - 8, by2, 96, 28, "\u2713 Aplicar", null, false, () -> ok(ed));
        k.button(bx + w - 14 - 96, by2, 96, 28, "\u2717 Cancelar", null, false, () -> cancel(ed));
    }

    @Override
    public void ok(Editor ed) {
        close();
        ed.palette.makeRamp(steps, hsv);
    }
}
