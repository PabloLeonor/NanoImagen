package nanoimagen.ui;

import nanoimagen.i18n.I18n;
import nanoimagen.editor.Editor;
import nanoimagen.editor.Place;
import nanoimagen.gfx.Gfx;

import static nanoimagen.ui.Layout.*;
import static nanoimagen.ui.Widgets.c;

/** Barra superior: archivo, deshacer, zoom, rejillas, onion skin, mosaico y tema. */
public final class TopBar {
    private final Editor ed;
    private final Widgets ui;

    public TopBar(Editor ed, Widgets ui) {
        this.ed = ed;
        this.ui = ui;
    }

    public void draw(Gfx g) {
        g.fillRect(0, 0, W, TOP, c(Theme.PANEL));
        g.hline(0, TOP - 1, W, c(Theme.BORDER));
        int x = 8, y = 6;
        x = ui.ibtn(g, x, y, "\uD83D\uDCC4", "Nuevo dibujo (Ctrl+N)", false, ed.commands::newDrawing);
        x = ui.ibtn(g, x, y, "\uD83D\uDCC2", "Abrir (Ctrl+O)", false, ed.commands::open);
        x = ui.ibtn(g, x, y, "\uD83D\uDCBE", "Guardar (Ctrl+S)", false, () -> ed.commands.save(false));
        x = ui.ibtn(g, x, y, "\uD83D\uDCC1", "Guardar como… (Ctrl+Mayús+S)", false, () -> ed.commands.save(true));
        x = ui.ibtn(g, x, y, "\uD83D\uDCE4", "Exportar imagen, hoja de sprites o código (Ctrl+E)", false, ed.commands::export);
        x = ui.ibtn(g, x, y, "\uD83C\uDF9E", "Importar hoja de sprites (corta una imagen en fotogramas)", false, ed.commands::importSheet) + 10;
        x = ui.ibtn(g, x, y, "\u21B6", "Deshacer (Ctrl+Z)", false, ed.history::undo);
        x = ui.ibtn(g, x, y, "\u21B7", "Rehacer (Ctrl+Y)", false, ed.history::redo) + 10;
        int cx = CV_X + CV_W / 2, cy = CV_Y + CV_H / 2;
        x = ui.ibtn(g, x, y, "\u2296", "Alejar (-)", false, () -> ed.view.zoomStep(cx, cy, -1));
        x = ui.ibtn(g, x, y, "\u2295", "Acercar (+)", false, () -> ed.view.zoomStep(cx, cy, 1));
        x = ui.ibtn(g, x, y, "\u26F6", "Ajustar el dibujo a la ventana", false, ed.view::fit) + 10;
        x = ui.ibtn(g, x, y, "\u25A6", "Rejilla de píxeles", ed.showPixelGrid, () -> ed.showPixelGrid = !ed.showPixelGrid);
        x = ui.ibtn(g, x, y, "\u229E", "Rejilla de bloques de 16x16", ed.showBlockGrid, () -> ed.showBlockGrid = !ed.showBlockGrid) + 10;
        String[] onionTip = {"apagado", "1 fotograma antes y después", "2 fotogramas antes y después"};
        x = ui.ibtn(g, x, y, "\u29C8", I18n.f("Onion skin (fotogramas fantasma): {0} - clic para cambiar", I18n.t(onionTip[ed.onion])), ed.onion != 0,
                () -> ed.onion = (ed.onion + 1) % 3);
        x = ui.ibtn(g, x, y, "\u25A5", "Modo mosaico: ve el dibujo repetido y pinta saliendo por el borde opuesto", ed.tile,
                () -> ed.tile = !ed.tile) + 10;
        x = ui.ibtn(g, x, y, "\u25D0", "Tema de colores (claro, oscuro o personalizado)", false, ed.commands::themeDialog);
        x = ui.ibtn(g, x, y, "\uD83E\uDDE9", "Plugins (Lua): ver los cargados y recargarlos", false, ed.commands::pluginsDialog);
        x = ui.ibtn(g, x, y, I18n.lang().code.toUpperCase(), "Idioma / Language", false, ed.commands::languageDialog);
        x = ui.ibtn(g, x, y, "i", "Acerca de", false, ed.commands::aboutDialog) + 10;
        ui.strip(g, Place.TOP, x, y, W - 8, 26);
    }
}
