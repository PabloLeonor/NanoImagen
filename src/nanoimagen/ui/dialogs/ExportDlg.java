package nanoimagen.ui.dialogs;

import nanoimagen.i18n.I18n;
import java.util.function.Consumer;

import nanoimagen.editor.Editor;
import nanoimagen.io.code.CodeLang;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;

/** Diálogo de exportar: formato, lenguaje de código, hoja de sprites... */
public final class ExportDlg extends Dlg {
    private static final String[] FMT = {"PNG", "PNG indexado (paleta)", "JPG", "GIF animado", "Hoja de sprites + JSON"};
    private static final String[] KEY = {"png", "pngi", "jpg", "gif", "sheet"};
    private int sel = 0;           // 0..3 imagen, 4.. código
    private boolean indexed;
    private int cols, pad = 0;
    private final int frames;
    /** Colores de la paleta si el dibujo ya está indexado (0 si no). */
    private final int projColors;
    private boolean exact;
    private int colorsN = 16;
    private final Consumer<ExportChoice> done;

    public ExportDlg(int frames, int projColors, Consumer<ExportChoice> done) {
        super("Exportar", 540, 470);
        this.frames = frames;
        this.projColors = projColors;
        this.indexed = projColors > 0;
        this.cols = frames;
        this.done = done;
    }

    @Override
    public void body(Kit k, int x, int y) {
        k.dim(x, y, "Imagen");
        for (int i = 0; i < FMT.length; i++) {
            final int idx = i;
            k.radio(x, y + 24 + i * 28, FMT[i], sel == idx, () -> sel = idx);
        }
        int cx = x + 250;
        k.dim(cx, y, "Código");
        CodeLang[] langs = CodeLang.values();
        for (int i = 0; i < langs.length; i++) {
            final int idx = FMT.length + i;
            k.radio(cx, y + 24 + i * 28, langs[i].label, sel == idx, () -> sel = idx);
        }
        int yy = y + 24 + langs.length * 28 + 8;
        if (sel >= FMT.length) k.check(cx, yy, "Indexado (paleta + índices)", indexed, v -> indexed = v);
        else k.dim(cx, yy, "Indexado: solo para código");
        boolean wantsIndex = sel == 1 || (sel >= FMT.length && indexed);
        int sy = y + 24 + FMT.length * 28 + 6;
        int below = sy;
        if (wantsIndex) {
            if (projColors > 0) {
                k.dim(x, sy, "Dibujo indexado: se guarda");
                k.dim(x, sy + 18, I18n.f("con su paleta ({0} colores).", projColors));
                below = sy + 44;
            } else {
                k.check(x, sy, "Colores tal cual (máx. 256)", exact, v -> exact = v);
                if (!exact) {
                    k.dim(x, sy + 32, "Reducir a");
                    k.spin(x + 70, sy + 28, 130, colorsN, 2, 256, v -> colorsN = v);
                    int[] presets = {4, 8, 16, 32, 64};
                    for (int i = 0; i < presets.length; i++) {
                        final int pv = presets[i];
                        k.button(x + i * 46, sy + 58, 42, 24, String.valueOf(pv), I18n.f("Reducir a {0} colores", pv), colorsN == pv, () -> colorsN = pv);
                    }
                    below = sy + 92;
                } else below = sy + 28;
            }
        }
        if (sel == 4) {
            k.dim(x, below, "Columnas");
            k.spin(x + 70, below - 4, 110, Math.min(cols, frames), 1, Math.max(1, frames), v -> cols = v);
            k.dim(x, below + 28, "Separación");
            k.spin(x + 70, below + 24, 110, pad, 0, 16, v -> pad = v);
        } else if (frames > 1) {
            k.dim(x, below + 4, I18n.f("Hay {0} fotogramas:", frames));
            k.dim(x, below + 22, "PNG/JPG: un archivo por");
            k.dim(x, below + 38, "fotograma, \"nombre (fotograma x)\".");
            k.dim(x, below + 54, "GIF: una sola animación.");
        }
        int by2 = y + 24 + langs.length * 28 + 100;
        k.button(bx + w - 14 - 96 * 2 - 8, by2, 96, 28, "✓ Exportar", null, false, () -> ok(ed));
        k.button(bx + w - 14 - 96, by2, 96, 28, "✗ Cancelar", null, false, () -> cancel(ed));
    }

    @Override
    public void ok(Editor ed) {
        ExportChoice c = new ExportChoice();
        c.cols = cols;
        c.pad = pad;
        if (sel < FMT.length) c.format = KEY[sel];
        else {
            c.format = "code";
            c.lang = CodeLang.values()[sel - FMT.length];
            c.indexed = indexed;
        }
        boolean wantsIndex = sel == 1 || (sel >= FMT.length && indexed);
        c.colors = wantsIndex && projColors == 0 && !exact ? colorsN : 0;
        close();
        done.accept(c);
    }
}
