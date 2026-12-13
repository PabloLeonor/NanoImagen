package nanoimagen.ui.dialogs;

import nanoimagen.editor.Editor;
import nanoimagen.i18n.I18n;
import nanoimagen.i18n.Lang;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;

/** Elegir el idioma de la interfaz. */
public final class LangDlg extends Dlg {
    private final Runnable changed;

    /** @param changed se ejecuta tras cambiar de idioma (para ajustar también los diálogos del sistema) */
    public LangDlg(Runnable changed) {
        super("Idioma / Language", 420, 330);
        this.changed = changed;
    }

    @Override
    public void body(Kit k, int x, int y) {
        Lang[] all = Lang.values();
        for (int i = 0; i < all.length; i++) {
            final Lang l = all[i];
            int col = i % 2, row = i / 2;
            k.radio(x + col * 190, y + 4 + row * 30, l.label, I18n.lang() == l, () -> {
                I18n.set(l);
                I18n.savePref(l);
                changed.run();
            });
        }
        k.dim(x, y + 4 + 5 * 30 + 10, "El cambio se aplica ya; los avisos del sistema y los selectores de archivos cambian al reiniciar.");
        k.button(bx + w - 14 - 110, by + h - 28 - 42, 110, 28, "✓ Cerrar", null, false, () -> ok(ed));
    }
}
