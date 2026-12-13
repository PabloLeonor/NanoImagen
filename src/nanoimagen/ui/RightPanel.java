package nanoimagen.ui;

import nanoimagen.editor.Editor;
import nanoimagen.gfx.Gfx;

import static nanoimagen.ui.Layout.*;
import static nanoimagen.ui.Widgets.c;

/** Panel derecho: la paleta (las capas están en la línea de tiempo). */
public final class RightPanel {
    private final PalettePanel palette;

    public RightPanel(Editor ed, Widgets ui) {
        palette = new PalettePanel(ed, ui);
    }

    public void draw(Gfx g) {
        int x0 = W - RIGHT, top = TOP, bot = H - BOTTOM - STATUS;
        g.fillRect(x0, top, RIGHT, bot - top, c(Theme.PANEL));
        g.vline(x0, top, bot - top, c(Theme.BORDER));
        int x = x0 + 12, y = top + 8;
        palette.draw(g, x, y);
    }
}
