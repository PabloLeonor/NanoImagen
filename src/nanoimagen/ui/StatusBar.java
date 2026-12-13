package nanoimagen.ui;

import nanoimagen.i18n.I18n;
import nanoimagen.editor.Editor;
import nanoimagen.gfx.Gfx;
import nanoimagen.model.Project;

import static nanoimagen.ui.Layout.*;
import static nanoimagen.ui.Widgets.c;

/** Barra de estado: posición, tamaño, zoom, ayuda del botón y avisos. */
public final class StatusBar {
    private final Editor ed;
    private final Widgets ui;

    public StatusBar(Editor ed, Widgets ui) {
        this.ed = ed;
        this.ui = ui;
    }

    public void draw(Gfx g) {
        int y = H - STATUS;
        g.fillRect(0, y, W, STATUS, c(Theme.STATUS));
        Project p = ed.proj;
        boolean overCanvas = ed.mx >= Layout.CV_X && ed.my >= Layout.CV_Y && ed.mx < Layout.CV_X + Layout.CV_W && ed.my < Layout.CV_Y + Layout.CV_H;
        String pos = overCanvas ? ed.hx + ", " + ed.hy : "-";
        String name = ed.file == null ? I18n.t("sin guardar") : ed.file.getName();
        String s = ui.tip.isEmpty()
                ? ed.tool.icon + " " + I18n.f("pos {0}", pos) + "  |  " + I18n.f("{0} x {1} px ({2} x {3} bloques)", p.w, p.h, (p.w + 15) / 16, (p.h + 15) / 16)
                + "  |  " + I18n.f("zoom {0}x", ed.view.zoom) + "  |  " + I18n.f("capa: {0}", LayersPanel.shown(ed.layer().name))
                + "  |  " + name + (ed.dirty ? " *" : "")
                : ui.tip;
        g.text(8, y + 5, s, ui.tip.isEmpty() ? c(Theme.DIM) : c(Theme.TEXT));
        if (!ed.msg.isEmpty()) {
            int w = g.textWidth(ed.msg);
            g.text(W - w - 10, y + 5, ed.msg, c(Theme.TOAST));
        }
    }
}
