package nanoimagen.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntUnaryOperator;

import nanoimagen.gfx.Gfx;
import nanoimagen.model.Pix;

/**
 * Juego de widgets en modo inmediato para los diálogos propios: botones, casillas, radios, selectores numéricos,
 * deslizadores y cajas de texto, todos dibujados con {@link Gfx} (o sea, con tu librería).
 */
public final class Kit {
    /** Zona pulsable. {@code drag} recibe la posición mientras se mantiene el botón pulsado. */
    public static final class Hit {
        public int x, y, w, h;
        public Runnable left, right, dbl;
        public Drag drag;
        public String tip;
    }

    public interface Drag { void at(int x, int y); }

    public final Gfx g;
    public final Dlg dlg;
    public final int mx, my;
    public final List<Hit> hits = new ArrayList<>();
    public String tip = "";

    public Kit(Gfx g, Dlg dlg, int mx, int my) {
        this.g = g;
        this.dlg = dlg;
        this.mx = mx;
        this.my = my;
    }

    public static int c(int slot) { return Theme.get(slot); }

    public boolean over(int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    public Hit region(int x, int y, int w, int h, Runnable left) {
        Hit hit = new Hit();
        hit.x = x;
        hit.y = y;
        hit.w = w;
        hit.h = h;
        hit.left = left;
        hits.add(hit);
        return hit;
    }

    // ---------- texto ----------

    public void label(int x, int y, String s) { g.text(x, y, s, c(Theme.TEXT)); }

    public void dim(int x, int y, String s) { g.text(x, y, s, c(Theme.DIM)); }

    // ---------- botones ----------

    public void button(int x, int y, int w, int h, String label, String tipText, boolean active, Runnable left) {
        boolean hot = over(x, y, w, h);
        g.fillRect(x, y, w, h, active ? c(Theme.ACTIVE) : hot ? c(Theme.HOT) : c(Theme.BTN));
        g.rect(x, y, w, h, c(Theme.BORDER));
        if (label != null) g.textCentered(x, y, w, h, label, active ? c(Theme.ACTIVE_TEXT) : c(Theme.TEXT));
        if (hot && tipText != null) tip = tipText;
        region(x, y, w, h, left);
    }

    /** Botón ancho según el texto; devuelve la x siguiente. */
    public int tbutton(int x, int y, int h, String label, boolean active, Runnable left) {
        int w = g.textWidth(label) + 20;
        button(x, y, w, h, label, null, active, left);
        return x + w + 6;
    }

    public void check(int x, int y, String text, boolean on, Consumer<Boolean> set) {
        boolean hot = over(x, y, 16 + 6 + g.textWidth(text), 16);
        g.fillRect(x, y, 14, 14, c(Theme.FIELD));
        g.rect(x, y, 14, 14, hot ? c(Theme.ACTIVE) : c(Theme.BORDER));
        if (on) g.textCentered(x, y - 1, 14, 16, "✓", c(Theme.TEXT));
        g.text(x + 20, y - 1, text, c(Theme.TEXT));
        region(x, y - 1, 22 + g.textWidth(text), 18, () -> set.accept(!on));
    }

    public void radio(int x, int y, String text, boolean on, Runnable pick) {
        boolean hot = over(x, y, 22 + g.textWidth(text), 16);
        for (int j = 0; j < 14; j++) {
            for (int i = 0; i < 14; i++) {
                double d = Math.hypot(i - 6.5, j - 6.5);
                if (d <= 7) g.set(x + i, y + j, d > 6 ? (hot ? c(Theme.ACTIVE) : c(Theme.BORDER)) : c(Theme.FIELD));
                if (on && d <= 3.2) g.set(x + i, y + j, c(Theme.ACTIVE));
            }
        }
        g.text(x + 20, y - 1, text, c(Theme.TEXT));
        region(x, y - 1, 22 + g.textWidth(text), 18, pick);
    }

    /** Selector numérico: ⊖ valor ⊕. */
    public void spin(int x, int y, int w, int val, int min, int max, IntConsumer set) {
        button(x, y, 26, 24, "⊖", null, false, () -> set.accept(Math.max(min, val - 1)));
        g.fillRect(x + 28, y, w - 56, 24, c(Theme.FIELD));
        g.rect(x + 28, y, w - 56, 24, c(Theme.BORDER));
        g.textCentered(x + 28, y, w - 56, 24, String.valueOf(val), c(Theme.TEXT));
        button(x + w - 26, y, 26, 24, "⊕", null, false, () -> set.accept(Math.min(max, val + 1)));
    }

    /**
     * Deslizador horizontal. {@code track} da el color de la barra para t en 0..255 (puede ser null).
     */
    public void slider(int x, int y, int w, int min, int max, int val, IntConsumer set, IntUnaryOperator track) {
        int h = 14;
        for (int i = 0; i < w; i++) {
            int col = track != null ? track.applyAsInt(i * 255 / Math.max(1, w - 1)) : c(Theme.BTN);
            g.fillRect(x + i, y, 1, h, col);
        }
        g.rect(x, y, w, h, c(Theme.BORDER));
        int tx = x + (int) Math.round((val - min) * (double) (w - 6) / Math.max(1, max - min));
        g.fillRect(tx, y - 2, 6, h + 4, 0xFFFFFFFF);
        g.rect(tx, y - 2, 6, h + 4, 0xFF000000);
        Hit hit = region(x - 3, y - 3, w + 6, h + 6, null);
        Drag d = (px, py) -> {
            double t = Math.max(0, Math.min(1, (px - x - 3) / (double) (w - 6)));
            set.accept(min + (int) Math.round(t * (max - min)));
        };
        hit.drag = d;
        hit.left = () -> d.at(mx, my);
    }

    /** Caja de texto con cursor. */
    public void field(int x, int y, int w, TextField tf) {
        boolean focus = dlg.focus == tf;
        g.fillRect(x, y, w, 24, c(Theme.FIELD));
        g.rect(x, y, w, 24, focus ? c(Theme.ACTIVE) : c(Theme.BORDER));
        g.clip(x + 2, y + 1, w - 4, 22);
        int tw = g.textWidth(tf.s.substring(0, tf.caret));
        int scroll = Math.max(0, tw - (w - 16));
        g.text(x + 6 - scroll, y + 4, tf.s, c(Theme.TEXT));
        if (focus && (System.currentTimeMillis() / 500) % 2 == 0) g.vline(x + 6 - scroll + tw, y + 4, 15, c(Theme.TEXT));
        g.noClip();
        region(x, y, w, 24, () -> { dlg.focus = tf; tf.caret = tf.s.length(); });
    }

    public void swatch(int x, int y, int w, int h, int col) {
        for (int yy = 0; yy < h; yy++) {
            for (int xx = 0; xx < w; xx++) {
                int chk = (((xx >> 2) + (yy >> 2)) & 1) == 0 ? 0xFFCCCCCC : 0xFF999999;
                g.set(x + xx, y + yy, Pix.over(chk, col));
            }
        }
        g.rect(x, y, w, h, 0xFF000000);
    }

    /** Estado de una caja de texto. */
    public static final class TextField {
        public String s;
        public int caret, max;
        /** Si no es null, solo se admiten los caracteres que contenga. */
        public String allowed;

        public TextField(String s, int max) {
            this.s = s;
            this.max = max;
            this.caret = s.length();
        }

        public void type(char ch) {
            if (ch < 32 || ch == 127 || s.length() >= max) return;
            if (allowed != null && allowed.indexOf(ch) < 0) return;
            s = s.substring(0, caret) + ch + s.substring(caret);
            caret++;
        }

        public void key(int vk) {
            switch (vk) {
                case java.awt.event.KeyEvent.VK_BACK_SPACE:
                    if (caret > 0) { s = s.substring(0, caret - 1) + s.substring(caret); caret--; }
                    break;
                case java.awt.event.KeyEvent.VK_DELETE:
                    if (caret < s.length()) s = s.substring(0, caret) + s.substring(caret + 1);
                    break;
                case java.awt.event.KeyEvent.VK_LEFT: caret = Math.max(0, caret - 1); break;
                case java.awt.event.KeyEvent.VK_RIGHT: caret = Math.min(s.length(), caret + 1); break;
                case java.awt.event.KeyEvent.VK_HOME: caret = 0; break;
                case java.awt.event.KeyEvent.VK_END: caret = s.length(); break;
                default: break;
            }
        }
    }
}
