package nanoimagen.ui;

import nanoimagen.i18n.I18n;
import nanoimagen.editor.Editor;
import nanoimagen.editor.Place;
import nanoimagen.gfx.Gfx;
import nanoimagen.model.Project;

import static nanoimagen.ui.Layout.*;
import static nanoimagen.ui.Widgets.c;

/** Paleta de 16 colores, colores 1 y 2 y botones de paleta. */
public final class PalettePanel {
    private final Editor ed;
    private final Widgets ui;

    public PalettePanel(Editor ed, Widgets ui) {
        this.ed = ed;
        this.ui = ui;
    }

    /** Dibuja la paleta y los colores activos desde (x, y). Devuelve la y siguiente. */
    public int draw(Gfx g, int x, int y) {
        Project p = ed.proj;
        int x0 = x - 12;
        boolean idx = p.indexed();
        int size = ed.palSize(), pages = (size + 15) / 16;
        ed.palPage = Math.max(0, Math.min(ed.palPage, pages - 1));
        ui.label(g, x, y + 5, idx ? I18n.f("Indexada {0}", size) : "Paleta");
        if (idx) {
            ui.button(g, x0 + RIGHT - 12 - 34, y, 34, 24, "\u2234", "Desindexar (vuelve a colores libres)", true, ed.commands::toggleIndexed);
        } else {
            ui.button(g, x0 + RIGHT - 12 - 34 - 38, y, 34, 24, "\u2234", "Indexar: reducir el dibujo a N colores", false, ed.commands::toggleIndexed);
            ui.button(g, x0 + RIGHT - 12 - 34, y, 34, 24, p.paletteLocked ? "\uD83D\uDD12" : "\uD83D\uDD13",
                    p.paletteLocked ? "Paleta fijada (clic para desbloquear)" : "Fijar paleta (impide cambiarla)", p.paletteLocked,
                    () -> { p.paletteLocked = !p.paletteLocked; ed.dirty = true; });
        }
        y += 30;
        for (int i = 0; i < 16; i++) {
            final int idxSlot = ed.palPage * 16 + i;
            int sx = x + (i % 4) * 48, sy = y + (i / 4) * 32;
            if (idxSlot >= size) {
                g.rect(sx, sy, 44, 28, c(Theme.BORDER));
                continue;
            }
            ui.swatch(g, sx, sy, 44, 28, ed.palColor(idxSlot));
            boolean isSlot = ed.slot == idxSlot;
            g.rect(sx, sy, 44, 28, isSlot ? 0xFFFFFFFF : c(Theme.BORDER));
            if (isSlot) g.rect(sx + 1, sy + 1, 42, 26, 0xFF000000);
            if (ed.mx >= sx && ed.my >= sy && ed.mx < sx + 44 && ed.my < sy + 28)
                ui.tip = idx ? I18n.f("Hueco {0}  |  clic: color 1  |  clic der.: color 2  |  doble clic: editar el hueco", idxSlot)
                        : "Clic: color 1  |  clic der.: color 2  |  doble clic: editar";
            ui.region(sx, sy, 44, 28, () -> ed.palette.pick(idxSlot, false), () -> ed.palette.pick(idxSlot, true), ed.commands::editColor).tip = "@paleta" + idxSlot;
        }
        y += 4 * 32 + 6;
        if (pages > 1) {
            final int pg = ed.palPage;
            ui.button(g, x, y - 2, 34, 24, "\u25C0", "Página anterior de la paleta", false, () -> ed.palPage = Math.max(0, pg - 1));
            ui.label(g, x + 60, y + 3, (pg + 1) + " / " + pages);
            ui.button(g, x + 118, y - 2, 34, 24, "\u25B6", "Página siguiente de la paleta", false, () -> ed.palPage = Math.min(pages - 1, pg + 1));
            y += 28;
        }
        ui.swatch(g, x + 22, y + 14, 34, 34, ed.secondary);
        g.rect(x + 22, y + 14, 34, 34, 0xFF000000);
        ui.swatch(g, x, y, 34, 34, ed.primary);
        g.rect(x, y, 34, 34, 0xFFFFFFFF);
        ui.button(g, x + 80, y, 34, 26, "\uD83C\uDFA8", "Editar color (con transparencia)", false, ed.commands::editColor);
        ui.button(g, x + 118, y, 34, 26, "\u21C4", "Intercambiar color 1 y 2", false, ed.palette::swapColors);
        ui.button(g, x + 80, y + 30, 34, 26, "\uD83D\uDCBE", "Guardar paleta", false, ed.commands::savePalette);
        ui.button(g, x + 118, y + 30, 34, 26, "\uD83D\uDCC2", "Cargar paleta", false, ed.commands::loadPalette);
        y += 66;
        y = ui.strip(g, Place.PALETTE, x, y, x + 200, 26);
        return y;
    }

    private static String idx2(int i) { return String.valueOf(i); }
}
