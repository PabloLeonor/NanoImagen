package nanoimagen.ui.dialogs;

import nanoimagen.i18n.I18n;
import nanoimagen.editor.Editor;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Kit;

/** Importar una hoja de sprites: tamaño de celda. */
public final class SheetDlg extends Dlg {
    private final int imgW, imgH;
    private final Kit.TextField fw, fh;
    private boolean skipEmpty = true;
    private final java.util.function.BiConsumer<int[], Boolean> done;

    public SheetDlg(String file, int imgW, int imgH, java.util.function.BiConsumer<int[], Boolean> done) {
        super("Importar hoja de sprites", 500, 320);
        this.imgW = imgW;
        this.imgH = imgH;
        this.done = done;
        fw = new Kit.TextField("16", 4);
        fh = new Kit.TextField("16", 4);
        fw.allowed = "0123456789";
        fh.allowed = "0123456789";
        focus = fw;
    }

    private int val(Kit.TextField t) {
        try { return Integer.parseInt(t.s); } catch (NumberFormatException e) { return 0; }
    }

    @Override
    public void body(Kit k, int x, int y) {
        k.label(x, y, I18n.f("La imagen mide {0} x {1} px. Se corta en celdas iguales.", imgW, imgH));
        k.dim(x, y + 30, "Ancho de celda");
        k.field(x, y + 48, 120, fw);
        k.dim(x + 160, y + 30, "Alto de celda");
        k.field(x + 160, y + 48, 120, fh);
        int px = x;
        for (int s : new int[]{16, 32, 48, 64}) {
            px = k.tbutton(px, y + 84, 26, s + " x " + s, val(fw) == s && val(fh) == s, () -> { fw.s = String.valueOf(s); fh.s = String.valueOf(s); });
        }
        k.check(x, y + 124, "Saltar las celdas totalmente vacías", skipEmpty, v -> skipEmpty = v);
        int cw = val(fw), ch = val(fh);
        boolean ok = cw >= 1 && ch >= 1 && cw <= imgW && ch <= imgH;
        k.dim(x, y + 154, ok ? "Saldrán " + (imgW / cw) + " x " + (imgH / ch) + " celdas (cada una un fotograma)."
                : "Ese tamaño de celda no cabe en la imagen.");
        int by2 = y + 190;
        k.button(bx + w - 14 - 96 * 2 - 8, by2, 96, 28, "\u2713 Importar", null, false, () -> ok(ed));
        k.button(bx + w - 14 - 96, by2, 96, 28, "\u2717 Cancelar", null, false, () -> cancel(ed));
    }

    @Override
    public void ok(Editor ed) {
        int cw = val(fw), ch = val(fh);
        if (cw < 1 || ch < 1 || cw > imgW || ch > imgH) return;
        close();
        done.accept(new int[]{cw, ch}, skipEmpty);
    }
}
