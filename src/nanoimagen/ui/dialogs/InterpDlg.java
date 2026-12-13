package nanoimagen.ui.dialogs;

import nanoimagen.editor.Editor;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;

/**
 * Interpolación de movimiento: la imagen de la capa actual se mueve poco a poco desde este fotograma hasta otro.
 * Si el fotograma final ya tiene la imagen colocada en otro sitio, el movimiento se calcula solo.
 */
public final class InterpDlg extends Dlg {
    private int end, dx, dy;
    private boolean placeEnd = true;
    private int lastEnd = -1;

    public InterpDlg() {
        super("Interpolar movimiento", 500, 330);
    }

    @Override
    public void body(Kit k, int x, int y) {
        if (end == 0) end = Math.min(ed.fi + 10, 999) + 1;
        if (lastEnd != end) autodetect();
        k.dim(x, y, "La imagen de la capa actual se mueve poco a poco hasta el fotograma final.");
        k.dim(x, y + 20, "Si ese fotograma ya la tiene en otro sitio, el movimiento sale solo.");
        k.dim(x, y + 56, "Desde el fotograma (el actual)");
        k.label(x, y + 76, String.valueOf(ed.fi + 1));
        k.dim(x + 250, y + 56, "Hasta el fotograma");
        k.spin(x + 250, y + 74, 150, end, ed.fi + 2, 999, v -> end = v);
        k.dim(x, y + 116, "Mover en X (píxeles)");
        k.spin(x, y + 134, 150, dx, -2000, 2000, v -> dx = v);
        k.dim(x + 250, y + 116, "Mover en Y (píxeles)");
        k.spin(x + 250, y + 134, 150, dy, -2000, 2000, v -> dy = v);
        k.check(x, y + 178, "Poner también la imagen movida en el fotograma final", placeEnd, v -> placeEnd = v);
        int by2 = y + 216;
        k.button(bx + w - 14 - 96 * 2 - 8, by2, 96, 28, "\u2713 Aceptar", null, false, () -> ok(ed));
        k.button(bx + w - 14 - 96, by2, 96, 28, "\u2717 Cancelar", null, false, () -> cancel(ed));
    }

    private void autodetect() {
        lastEnd = end;
        int[] off = ed.cels.detectOffset(ed.fi, end - 1, ed.li);
        if (off != null) { dx = off[0]; dy = off[1]; placeEnd = false; }
    }

    @Override
    public void ok(Editor ed) {
        if (dx == 0 && dy == 0) { ed.toast("Pon cuánto se mueve (X o Y distinto de 0)"); return; }
        close();
        ed.cels.interpolate(ed.li, ed.fi, end - 1, dx, dy, placeEnd);
    }
}
