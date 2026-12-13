package nanoimagen.ui.dialogs;

import nanoimagen.i18n.I18n;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;

/** Imagen de referencia para calcar. */
public final class RefDlg extends Dlg {
    private final Runnable load;

    public RefDlg(Runnable load) {
        super("Imagen de referencia", 440, 250);
        this.load = load;
    }

    @Override
    public void body(Kit k, int x, int y) {
        k.dim(x, y, "Una imagen semitransparente bajo el dibujo para calcar. No se guarda en el archivo.");
        k.button(x, y + 28, 170, 28, "\uD83D\uDCC2 Cargar imagen...", "Elegir la imagen", false, load);
        if (ed.ref.px != null) {
            k.button(x + 180, y + 28, 120, 28, "\uD83D\uDDD1 Quitar", "Quitar la referencia", false, () -> { ed.ref.px = null; ed.need(); });
            k.check(x, y + 74, "Mostrar", ed.ref.show, v -> { ed.ref.show = v; ed.need(); });
            k.dim(x, y + 104, I18n.f("Opacidad: {0} %", Math.round(ed.ref.opacity * 100f / 255)));
            k.slider(x, y + 124, 400, 10, 255, ed.ref.opacity, v -> { ed.ref.opacity = v; ed.need(); }, null);
            k.dim(x + 180, y + 74, I18n.f("{0} x {1} px (se ajusta al lienzo)", ed.ref.w, ed.ref.h));
        } else {
            k.dim(x, y + 74, "Todavía no hay ninguna imagen cargada.");
        }
        k.button(bx + w - 14 - 110, by + h - 28 - 42 + 0, 110, 28, "\u2713 Cerrar", null, false, () -> ok(ed));
    }
}
