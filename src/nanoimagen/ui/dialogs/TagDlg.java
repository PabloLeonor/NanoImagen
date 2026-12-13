package nanoimagen.ui.dialogs;

import nanoimagen.i18n.I18n;
import nanoimagen.editor.Editor;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;

/** Etiqueta de animación: nombre y rango de fotogramas. */
public final class TagDlg extends Dlg {
    private final int idx, frames;
    private final Kit.TextField name;
    private int from, to;

    /** idx = -1 para una etiqueta nueva. */
    public TagDlg(int idx, String name, int from, int to, int frames) {
        super(idx < 0 ? "Nueva etiqueta de animación" : "Etiqueta de animación", 460, 250);
        this.idx = idx;
        this.frames = frames;
        this.name = new Kit.TextField(name, 24);
        this.from = from;
        this.to = to;
        this.focus = this.name;
    }

    @Override
    public void body(Kit k, int x, int y) {
        k.dim(x, y, "Nombre (por ejemplo: andar, saltar)");
        k.field(x, y + 18, 410, name);
        k.dim(x, y + 62, "Desde el fotograma");
        k.spin(x, y + 80, 150, from + 1, 1, frames, v -> { from = v - 1; if (to < from) to = from; });
        k.dim(x + 200, y + 62, "Hasta el fotograma");
        k.spin(x + 200, y + 80, 150, to + 1, 1, frames, v -> { to = v - 1; if (from > to) from = to; });
        int by2 = y + 130;
        if (idx >= 0) k.button(x, by2, 110, 28, "\uD83D\uDDD1 Borrar", null, false, () -> { close(); ed.tags.delete(idx); });
        k.button(bx + w - 14 - 96 * 2 - 8, by2, 96, 28, "\u2713 Aceptar", null, false, () -> ok(ed));
        k.button(bx + w - 14 - 96, by2, 96, 28, "\u2717 Cancelar", null, false, () -> cancel(ed));
    }

    @Override
    public void ok(Editor ed) {
        close();
        String n = name.s.trim().isEmpty() ? I18n.t("etiqueta") : name.s.trim();
        if (idx < 0) ed.tags.add(n, from, to);
        else ed.tags.edit(idx, n, from, to);
    }
}
