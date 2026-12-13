package nanoimagen.ui.dialogs;

import nanoimagen.i18n.I18n;
import java.util.function.Consumer;

import nanoimagen.editor.Editor;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;

/** Diálogo de nuevo dibujo (tamaño en bloques y color de fondo). */
public final class NewDlg extends Dlg {
    private int bw = 2, bh = 2, bg = 0xFFFFFFFF;
    private boolean alpha = true;
    private final Consumer<NewSettings> done;
    private final Runnable onCancel;

    public NewDlg(boolean startup, Consumer<NewSettings> done, Runnable onCancel) {
        super(startup ? "Nano imagen - nuevo dibujo" : "Nuevo dibujo", 520, 372);
        this.done = done;
        this.onCancel = onCancel;
    }

    @Override
    public void body(Kit k, int x, int y) {
        k.label(x, y, "Cada bloque mide 16 x 16 píxeles.");
        k.dim(x, y + 24, "Plantillas");
        int[][] pre = {{1, 1}, {1, 2}, {2, 1}, {2, 2}, {4, 4}, {8, 8}};
        int px = x;
        for (int[] p : pre) {
            String lb = p[0] * 16 + " x " + p[1] * 16;
            int bwid = k.g.textWidth(lb) + 16;
            k.button(px, y + 44, bwid, 26, lb, I18n.f("{0} x {1} bloques", p[0], p[1]), bw == p[0] && bh == p[1], () -> { bw = p[0]; bh = p[1]; });
            px += bwid + 6;
        }
        k.dim(x, y + 86, "Ancho (bloques)");
        k.spin(x, y + 104, 150, bw, 1, 64, v -> bw = v);
        k.dim(x + 190, y + 86, "Alto (bloques)");
        k.spin(x + 190, y + 104, 150, bh, 1, 64, v -> bh = v);
        k.label(x + 366, y + 108, "= " + bw * 16 + " x " + bh * 16 + " px");

        k.dim(x, y + 148, "Color de fondo del lienzo");
        k.radio(x, y + 174, "Transparente (alfa)", alpha, () -> alpha = true);
        k.radio(x, y + 202, "Color:", !alpha, () -> alpha = false);
        k.swatch(x + 80, y + 198, 60, 22, bg);
        k.region(x + 80, y + 198, 60, 22, () -> {
            alpha = false;
            push(new ColorDlg(bg, c -> bg = c));
        });
        k.dim(x + 150, y + 204, "(clic en el cuadro para elegirlo)");

        int by2 = y + 250;
        k.button(bx + w - 14 - 96 * 2 - 8, by2, 96, 28, "✓ Crear", null, false, () -> ok(ed));
        k.button(bx + w - 14 - 96, by2, 96, 28, "✗ Cancelar", null, false, () -> cancel(ed));
    }

    @Override
    public void ok(Editor ed) {
        NewSettings s = new NewSettings();
        s.bw = bw;
        s.bh = bh;
        s.bg = alpha ? 0 : bg;
        close();
        done.accept(s);
    }

    @Override
    public void cancel(Editor ed) {
        close();
        if (onCancel != null) onCancel.run();
    }
}
