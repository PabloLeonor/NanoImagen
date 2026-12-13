package nanoimagen.ui;

import nanoimagen.i18n.I18n;
import java.util.ArrayList;
import java.util.List;

import nanoimagen.editor.Editor;
import nanoimagen.editor.Extension;
import nanoimagen.editor.Place;
import nanoimagen.editor.Tool;
import nanoimagen.editor.Transforms;
import nanoimagen.gfx.Gfx;
import nanoimagen.ui.dialogs.RampDlg;

import static nanoimagen.ui.Layout.*;
import static nanoimagen.ui.Widgets.c;

/** Panel izquierdo: herramientas, ajustes, transformaciones y vista previa de la animación. */
public final class ToolPanel {
    private final Editor ed;
    private final Widgets ui;

    public ToolPanel(Editor ed, Widgets ui) {
        this.ed = ed;
        this.ui = ui;
    }

    public void draw(Gfx g) {
        int top = TOP, bot = H - STATUS;
        g.fillRect(0, top, LEFT, bot - top, c(Theme.PANEL));
        g.vline(LEFT - 1, top, bot - top, c(Theme.BORDER));
        int x = 8, y = top + 8, bw = 32, bh = 30;
        List<Tool> tools = new ArrayList<>();
        for (Tool t : Tool.values()) if (t != Tool.CUSTOM) tools.add(t);
        List<Extension> plugins = new ArrayList<>();
        for (Extension e : ed.extensions) if (e.place == Place.TOOLS) plugins.add(e);
        int n = tools.size() + plugins.size();
        for (int i = 0; i < n; i++) {
            int bx = x + (i % 4) * (bw + 4), by = y + (i / 4) * (bh + 4);
            if (i < tools.size()) {
                Tool t = tools.get(i);
                ui.button(g, bx, by, bw, bh, t.icon, I18n.t(t.label) + " (" + t.key + ")", ed.tool == t, () -> ed.tool = t);
            } else {
                Extension e = plugins.get(i - tools.size());
                ui.extButton(g, e, bx, by, bw, bh);
            }
        }
        y += ((n + 3) / 4) * (bh + 4) + 8;

        ui.label(g, x, y, I18n.f("Grosor: {0}", ed.size));
        y += 17;
        ui.button(g, x, y, 34, 24, "\u2296", "Menos grosor ([)", false, () -> ed.size = Math.max(1, ed.size - 1));
        ui.button(g, x + 38, y, 34, 24, "\u2295", "Más grosor (])", false, () -> ed.size = Math.min(16, ed.size + 1));
        y += 34;

        ui.label(g, x, y, "Formas");
        y += 17;
        String[] modes = {"\u25AD", "\u25A0", "\u25A3"};
        String[] modeTips = {"Solo contorno", "Solo relleno", "Contorno y relleno"};
        for (int i = 0; i < 3; i++) {
            final int m = i;
            ui.button(g, x + i * 38, y, 34, 24, modes[i], modeTips[i], ed.shapeMode == m, () -> ed.shapeMode = m);
        }
        y += 34;
        ui.label(g, x, y, I18n.f("Tolerancia varita: {0}", ed.tol));
        y += 17;
        ui.button(g, x, y, 34, 24, "\u2296", "Menos tolerancia", false, () -> ed.tol = Math.max(0, ed.tol - 5));
        ui.button(g, x + 38, y, 34, 24, "\u2295", "Más tolerancia", false, () -> ed.tol = Math.min(100, ed.tol + 5));
        y += 40;
        ui.label(g, x, y, "Simetría y tramado");
        y += 17;
        ui.button(g, x, y, 34, 26, "\u21D4", "Simetría horizontal (espejo izquierda-derecha)", ed.symH, () -> ed.symH = !ed.symH);
        ui.button(g, x + 38, y, 34, 26, "\u21D5", "Simetría vertical (espejo arriba-abajo)", ed.symV, () -> ed.symV = !ed.symV);
        String[] dn = {"apagado", "50 %", "25 %", "75 %"};
        ui.button(g, x + 76, y, 34, 26, "\u2592", I18n.f("Tramado: {0} (clic para cambiar)", I18n.t(dn[ed.dither])), ed.dither != 0,
                () -> ed.dither = (ed.dither + 1) % 4);
        if (ed.dither != 0) g.text(x + 116, y + 6, dn[ed.dither], c(Theme.TEXT));
        y += 34;
        ui.label(g, x, y, "Transformar");
        y += 17;
        ui.button(g, x, y, 34, 26, "\u21C6", "Voltear horizontalmente", false, () -> ed.transforms.apply(Transforms.FLIP_H));
        ui.button(g, x + 38, y, 34, 26, "\u21C5", "Voltear verticalmente", false, () -> ed.transforms.apply(Transforms.FLIP_V));
        ui.button(g, x + 76, y, 34, 26, "\u21BB", "Girar 90° a la derecha", false, () -> ed.transforms.apply(Transforms.ROT_CW));
        ui.button(g, x + 114, y, 34, 26, "\u21BA", "Girar 90° a la izquierda", false, () -> ed.transforms.apply(Transforms.ROT_CCW));
        y += 30;
        ui.button(g, x, y, 34, 26, "\u2922", "Escalar x2", false, () -> ed.transforms.apply(Transforms.SCALE_UP));
        ui.button(g, x + 38, y, 34, 26, "\u2921", "Escalar a la mitad", false, () -> ed.transforms.apply(Transforms.SCALE_DOWN));
        ui.button(g, x + 76, y, 34, 26, "\u21CC", "Reemplazar color 1 por color 2 (con la tolerancia de la varita)", false, ed.transforms::replaceColor);
        ui.button(g, x + 114, y, 34, 26, "\uD83C\uDF08", "Crear una rampa de color 1 a color 2 en la paleta",
                false, () -> ui.modals.push(new RampDlg(ed.primary, ed.secondary, ed.slot)));
        y += 38;
        // vista previa de la animación (en bucle, con los retardos de cada fotograma)
        ui.label(g, x, y, ed.previewTag >= 0 && ed.previewTag < ed.proj.tags.size()
                ? I18n.f("Vista previa: {0}", ed.proj.tags.get(ed.previewTag).name) : "Vista previa");
        y += 16;
        int pw = LEFT - 16, ph = Math.max(40, bot - y - 8);
        g.fillRect(x, y, pw, ph, c(Theme.FIELD));
        g.rect(x, y, pw, ph, c(Theme.BORDER));
        int pf = ed.proj.frames.size() > 1 ? ed.frames.previewFrame(System.currentTimeMillis()) : ed.fi;
        ui.thumb(g, x + 2, y + 2, pw - 4, ph - 4, ed.proj.frames.get(pf), ed.proj);
        if (ed.proj.frames.size() > 1) g.text(x + 5, y + ph - 17, String.valueOf(pf + 1), c(Theme.TEXT));
    }
}
