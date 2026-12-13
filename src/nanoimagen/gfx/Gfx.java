package nanoimagen.gfx;

import java.util.Arrays;

import nanoimagen.i18n.I18n;
import nanoimagen.EasyScreenEngine;
import nanoimagen.model.Pix;

/**
 * Capa de dibujo sobre EasyScreenEngine. Lleva su propio framebuffer (la librería no permite leer píxeles y aquí
 * hace falta para mezclar con alfa), recorte y texto con la fuente de bitmap propia; al final vuelca SOLO los
 * píxeles que cambiaron con engine.setPixel() y llama a engine.update().
 */
public final class Gfx {
    public final int W, H;
    private final EasyScreenEngine engine;
    private final int[] fb, shown;
    private int cx0, cy0, cx1, cy1;

    public Gfx(EasyScreenEngine engine, int w, int h) {
        this.engine = engine;
        this.W = w;
        this.H = h;
        fb = new int[w * h];
        shown = new int[w * h];
        noClip();
    }

    // ---------- control ----------

    public void begin(int color) {
        Arrays.fill(fb, color | 0xFF000000);
        noClip();
    }

    public void clip(int x, int y, int w, int h) {
        cx0 = Math.max(0, x);
        cy0 = Math.max(0, y);
        cx1 = Math.min(W, x + w);
        cy1 = Math.min(H, y + h);
    }

    public void noClip() {
        cx0 = 0;
        cy0 = 0;
        cx1 = W;
        cy1 = H;
    }

    /** Vuelca los cambios a la pantalla con setPixel(). */
    public void flush() {
        boolean changed = false;
        int i = 0;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++, i++) {
                int c = fb[i];
                if (c != shown[i]) {
                    shown[i] = c;
                    engine.setPixel(x, y, c);
                    changed = true;
                }
            }
        }
        if (changed) engine.update();
    }

    // ---------- primitivas ----------

    public void set(int x, int y, int c) {
        if (x < cx0 || y < cy0 || x >= cx1 || y >= cy1) return;
        fb[y * W + x] = c;
    }

    public int get(int x, int y) {
        if (x < 0 || y < 0 || x >= W || y >= H) return 0;
        return fb[y * W + x];
    }

    public void blend(int x, int y, int c) {
        if (x < cx0 || y < cy0 || x >= cx1 || y >= cy1) return;
        fb[y * W + x] = Pix.over(fb[y * W + x], c);
    }

    public void fillRect(int x, int y, int w, int h, int c) {
        int x0 = Math.max(x, cx0), y0 = Math.max(y, cy0), x1 = Math.min(x + w, cx1), y1 = Math.min(y + h, cy1);
        boolean opaque = (c >>> 24) == 255;
        for (int yy = y0; yy < y1; yy++) {
            int row = yy * W;
            if (opaque) Arrays.fill(fb, row + x0, row + Math.max(x0, x1), c);
            else for (int xx = x0; xx < x1; xx++) fb[row + xx] = Pix.over(fb[row + xx], c);
        }
    }

    public void rect(int x, int y, int w, int h, int c) {
        fillRect(x, y, w, 1, c);
        fillRect(x, y + h - 1, w, 1, c);
        fillRect(x, y + 1, 1, h - 2, c);
        fillRect(x + w - 1, y + 1, 1, h - 2, c);
    }

    public void hline(int x, int y, int w, int c) { fillRect(x, y, w, 1, c); }

    public void vline(int x, int y, int h, int c) { fillRect(x, y, 1, h, c); }

    // ---------- texto e iconos (fuente propia, buscada por punto de código Unicode) ----------

    /** Ancho de avance de la cadena (para maquetar). */
    public int textWidth(String s) { return PixelFont.width(I18n.t(s)); }

    /** Ancho de una cadena ya traducida (sin volver a traducirla). */
    public int rawWidth(String s) { return PixelFont.width(s); }

    /** Ancho de lo que realmente se ve (para centrar). */
    public int inkWidth(String s) {
        s = I18n.t(s);
        if (s.isEmpty()) return 0;
        int last = s.codePointBefore(s.length());
        PixelFont.Glyph g = PixelFont.glyph(last);
        return PixelFont.width(s) - g.adv + g.w;
    }

    public int textHeight() { return PixelFont.LINE; }

    public void text(int x, int y, String s, int color) { textScaled(x, y, s, color, 1); }

    /** Dibuja el texto traducido al idioma de la interfaz. */
    public void textScaled(int x, int y, String s, int color, int sc) {
        if (s == null) return;
        rawScaled(x, y, I18n.t(s), color, sc);
    }

    /** Dibuja el texto tal cual (nombres de capas, de archivos... que no se traducen). */
    public void rawText(int x, int y, String s, int color) { rawScaled(x, y, s, color, 1); }

    private void rawScaled(int x, int y, String s, int color, int sc) {
        if (s == null) return;
        int cx = x;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            PixelFont.Glyph gl = PixelFont.glyph(cp);
            for (int r = 0; r < gl.h; r++) {
                int bits = gl.rows[r];
                if (bits == 0) continue;
                for (int c = 0; c < gl.w; c++) {
                    if ((bits >> (23 - c) & 1) == 0) continue;
                    if (sc == 1) set(cx + c, y + gl.yoff + r, color);
                    else fillRect(cx + c * sc, y + (gl.yoff + r) * sc, sc, sc, color);
                }
            }
            cx += gl.adv * sc;
        }
    }

    public void textCentered(int x, int y, int w, int h, String s, int color) { textCenteredScaled(x, y, w, h, s, color, 1); }

    public void textCenteredScaled(int x, int y, int w, int h, String s, int color, int sc) {
        textScaled(x + (w - inkWidth(s) * sc) / 2, y + (h - textHeight() * sc) / 2, s, color, sc);
    }
}
