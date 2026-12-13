package nanoimagen.ui.dialogs;

import java.util.function.Consumer;

import nanoimagen.editor.Editor;
import nanoimagen.gfx.Gfx;
import nanoimagen.model.Pix;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Hit;
import nanoimagen.ui.Kit;
import nanoimagen.ui.Theme;

/** Selector de color con alfa: cuadrado S/V, barra de tono, deslizadores RGBA y hex. */
public final class ColorDlg extends Dlg {
    private final int old;
    private final Consumer<Integer> done;
    private int argb;
    private float hue, sat, val;
    private final Kit.TextField hex = new Kit.TextField("", 8);

    public ColorDlg(int start, Consumer<Integer> done) {
        super("Elegir color", 490, 292);
        this.old = start;
        this.done = done;
        set(start);
        hex.allowed = "0123456789abcdefABCDEF";
    }

    private void set(int c) {
        argb = c;
        float[] hsv = Pix.rgbToHsv(c);
        if (hsv[1] > 0 && hsv[2] > 0) hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
    }

    private void fromHsv() {
        argb = (argb & 0xFF000000) | Pix.hsvToRgb(hue, sat, val);
    }

    private void channel(int shift, int v) {
        set((argb & ~(255 << shift)) | (v << shift));
    }

    @Override
    public void body(Kit k, int x, int y) {
        Gfx g = k.g;
        final int S = 192;
        // cuadrado saturación / valor
        for (int j = 0; j < S; j++) {
            for (int i = 0; i < S; i++) g.set(x + i, y + j, 0xFF000000 | Pix.hsvToRgb(hue, i / (S - 1f), 1 - j / (S - 1f)));
        }
        g.rect(x - 1, y - 1, S + 2, S + 2, Kit.c(Theme.BORDER));
        int cx = x + Math.round(sat * (S - 1)), cy = y + Math.round((1 - val) * (S - 1));
        g.rect(cx - 4, cy - 4, 9, 9, 0xFFFFFFFF);
        g.rect(cx - 3, cy - 3, 7, 7, 0xFF000000);
        Kit.Hit sv = k.region(x, y, S, S, null);
        Kit.Drag dsv = (px, py) -> {
            sat = Math.max(0, Math.min(1, (px - x) / (S - 1f)));
            val = 1 - Math.max(0, Math.min(1, (py - y) / (S - 1f)));
            fromHsv();
        };
        sv.drag = dsv;
        sv.left = () -> dsv.at(k.mx, k.my);
        // barra de tono
        int hx = x + S + 12;
        for (int j = 0; j < S; j++) g.fillRect(hx, y + j, 20, 1, 0xFF000000 | Pix.hsvToRgb(j / (S - 1f), 1, 1));
        g.rect(hx - 1, y - 1, 22, S + 2, Kit.c(Theme.BORDER));
        int hy = y + Math.round(hue * (S - 1));
        g.rect(hx - 3, hy - 2, 26, 5, 0xFFFFFFFF);
        g.rect(hx - 2, hy - 1, 24, 3, 0xFF000000);
        Kit.Hit hb = k.region(hx, y, 20, S, null);
        Kit.Drag dh = (px, py) -> {
            hue = Math.max(0, Math.min(1, (py - y) / (S - 1f)));
            fromHsv();
        };
        hb.drag = dh;
        hb.left = () -> dh.at(k.mx, k.my);

        // columna derecha
        int rx = hx + 36, rw = 190;
        k.dim(rx, y, "Antes");
        k.dim(rx + 100, y, "Ahora");
        k.swatch(rx, y + 16, 90, 28, old);
        k.swatch(rx + 100, y + 16, 90, 28, argb);
        String[] names = {"R", "G", "B", "A"};
        int[] shifts = {16, 8, 0, 24};
        for (int i = 0; i < 4; i++) {
            final int sh = shifts[i];
            int ry = y + 58 + i * 30;
            k.dim(rx, ry, names[i]);
            int cur = argb >> sh & 255;
            final int fa = argb;
            k.slider(rx + 16, ry, rw - 56, 0, 255, cur, v -> channel(sh, v), t -> {
                int c = (fa & ~(255 << sh)) | (t << sh);
                return sh == 24 ? Pix.over(0xFF8A8A8A, c) : 0xFF000000 | c;
            });
            k.label(rx + rw - 34, ry, String.valueOf(cur));
        }
        // hex
        k.dim(rx, y + 182, "Hex");
        if (focus != hex) hex.s = String.format("%08X", argb);
        hex.caret = Math.min(hex.caret, hex.s.length());
        k.field(rx + 30, y + 176, 160, hex);
        // botones
        int by2 = y + S + 18;
        k.button(bx + w - 14 - 96 * 2 - 8, by2 - 4 + 0, 96, 28, "✓ Aceptar", null, false, () -> ok(ed));
        k.button(bx + w - 14 - 96, by2 - 4, 96, 28, "✗ Cancelar", null, false, () -> cancel(ed));
    }

    @Override
    public void onText(Kit.TextField tf) {
        if (tf != hex) return;
        String s = hex.s;
        try {
            if (s.length() == 8) set((int) Long.parseLong(s, 16));
            else if (s.length() == 6) set((argb & 0xFF000000) | Integer.parseInt(s, 16));
        } catch (NumberFormatException ignored) { }
    }

    @Override
    public void ok(Editor ed) {
        close();
        done.accept(argb);
    }
}
