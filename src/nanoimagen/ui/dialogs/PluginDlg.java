package nanoimagen.ui.dialogs;

import java.util.List;
import java.util.function.Supplier;

import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;

/** Lista de plugins cargados (y los que fallaron, con su error) y botón para recargarlos. */
public final class PluginDlg extends Dlg {
    /** Una línea de la lista: archivo, si cargó bien y el detalle (nombres cargados o error). */
    public static final class Entry {
        public final String file, detail;
        public final boolean ok;

        public Entry(String file, boolean ok, String detail) {
            this.file = file;
            this.ok = ok;
            this.detail = detail;
        }
    }

    private static final int WRAP = 78, MAX_LINES = 11;

    private final List<String> folders;
    private final Supplier<List<Entry>> entries;
    private final Runnable reload;

    public PluginDlg(List<String> folders, Supplier<List<Entry>> entries, Runnable reload) {
        super("Plugins (Lua)", 620, 400);
        this.folders = folders;
        this.entries = entries;
        this.reload = reload;
    }

    @Override
    public void body(Kit k, int x, int y) {
        k.dim(x, y, "Archivos .lua en estas carpetas (se cargan al arrancar o con Recargar):");
        int yy = y + 18;
        for (String f : folders) {
            k.dim(x + 8, yy, f);
            yy += 16;
        }
        yy += 6;
        List<Entry> list = entries.get();
        if (list.isEmpty()) k.dim(x, yy, "Todavía no hay ningún plugin. Copia un archivo .lua a una de esas carpetas y pulsa Recargar.");
        int lines = 0;
        for (Entry e : list) {
            k.label(x, yy, (e.ok ? "\u2713 " : "\u2717 ") + e.file);
            String text = e.detail;
            do {
                int cut = Math.min(text.length(), WRAP - 22);
                k.dim(x + 200, yy, text.substring(0, cut));
                text = text.substring(cut);
                yy += 16;
                lines++;
            } while (!text.isEmpty() && lines < MAX_LINES);
            if (lines >= MAX_LINES) { k.dim(x, yy, "\u2026"); break; }
        }
        k.button(bx + 14, by + h - 28 - 42, 130, 28, "↻ Recargar", "Volver a leer las carpetas de plugins", false, reload);
        k.button(bx + w - 14 - 110, by + h - 28 - 42, 110, 28, "✓ Cerrar", null, false, () -> ok(ed));
    }
}
