package nanoimagen.ui.dialogs;

import nanoimagen.editor.Editor;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;
import nanoimagen.ui.Theme;

/** Editor del tema de colores de la interfaz. */
public final class ThemeDlg extends Dlg {
    public ThemeDlg() { super("Tema de la interfaz", 560, 396); }

    @Override
    public void body(Kit k, int x, int y) {
        Theme t = Theme.cur;
        k.dim(x, y + 4, "Plantilla");
        int bx2 = x + 80;
        bx2 = k.tbutton(bx2, y, 26, "◐ Oscuro", t.preset.equals("dark"), () -> t.applyPreset("dark")) ;
        bx2 = k.tbutton(bx2, y, 26, "◐ Claro", t.preset.equals("light"), () -> t.applyPreset("light"));
        if (t.preset.equals("custom")) k.dim(bx2 + 6, y + 6, "(personalizado)");
        k.dim(x, y + 40, "Pulsa un cuadro para cambiar ese color:");
        for (int i = 0; i < Theme.NAMES.length; i++) {
            final int slot = i;
            int col = i < 8 ? 0 : 1, row = i < 8 ? i : i - 8;
            int cx = x + col * 266, cy = y + 64 + row * 32;
            k.swatch(cx, cy, 40, 24, t.c[i]);
            k.region(cx, cy, 40, 24, () -> push(new ColorDlg(t.c[slot], c -> t.set(slot, c))));
            k.label(cx + 50, cy + 4, Theme.NAMES[i]);
        }
        int by2 = y + 64 + 8 * 32 + 8;
        k.button(bx + w - 14 - 110, by2 - 2, 110, 28, "✓ Cerrar", null, false, () -> ok(ed));
    }

    @Override
    public void closed() {
        try { Theme.cur.save(); } catch (java.io.IOException ignored) { }
    }
}
