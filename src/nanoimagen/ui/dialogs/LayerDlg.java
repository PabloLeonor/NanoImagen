package nanoimagen.ui.dialogs;

import nanoimagen.i18n.I18n;
import nanoimagen.editor.Editor;
import nanoimagen.model.Layer;
import nanoimagen.model.Pix;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;

/** Propiedades de una capa: nombre, opacidad y modo de mezcla. */
public final class LayerDlg extends Dlg {
    private final Layer layer;
    private final Kit.TextField name;
    private int opacity, blend;

    public LayerDlg(Layer l) {
        super("Propiedades de la capa", 440, 330);
        this.layer = l;
        this.name = new Kit.TextField(nanoimagen.ui.LayersPanel.shown(l.name), 32);
        this.opacity = l.opacity;
        this.blend = l.blend;
    }

    @Override
    public void body(Kit k, int x, int y) {
        k.dim(x, y, "Nombre");
        k.field(x, y + 18, 400, name);
        k.dim(x, y + 56, I18n.f("Opacidad: {0} %", Math.round(opacity * 100f / 255)));
        k.slider(x, y + 76, 400, 0, 255, opacity, v -> opacity = v, t -> Pix.over(0xFF8A8A8A, t << 24 | 0x2D7BE0));
        k.dim(x, y + 108, "Modo de mezcla");
        for (int i = 0; i < Pix.BLEND_NAMES.length; i++) {
            final int idx = i;
            k.radio(x + (i % 3) * 136, y + 130 + (i / 3) * 26, Pix.BLEND_NAMES[i], blend == idx, () -> blend = idx);
        }
        int by2 = y + 196;
        k.button(bx + w - 14 - 96 * 2 - 8, by2, 96, 28, "\u2713 Aceptar", null, false, () -> ok(ed));
        k.button(bx + w - 14 - 96, by2, 96, 28, "\u2717 Cancelar", null, false, () -> cancel(ed));
    }

    @Override
    public void ok(Editor ed) {
        close();
        ed.layers.setProps(layer, name.s.equals(nanoimagen.ui.LayersPanel.shown(layer.name)) ? layer.name : name.s, opacity, blend);
    }
}
