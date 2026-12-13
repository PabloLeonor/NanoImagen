package nanoimagen.ui;

import java.util.ArrayList;
import java.util.List;

import nanoimagen.editor.Editor;
import nanoimagen.i18n.I18n;
import nanoimagen.editor.Extension;
import nanoimagen.editor.Place;
import nanoimagen.editor.Tool;
import nanoimagen.gfx.PixelFont;
import nanoimagen.gfx.Gfx;
import nanoimagen.model.FrameData;
import nanoimagen.model.Pix;

/** Piezas de interfaz compartidas por los paneles: botones, etiquetas, muestras de color y miniaturas. */
public final class Widgets {
    public final Editor ed;
    public final ModalStack modals;
    /** Zonas pulsables registradas en el fotograma actual. */
    public final List<Hit> hits = new ArrayList<>();
    /** Ayuda del botón bajo el ratón (la muestra la barra de estado). */
    public String tip = "";

    public Widgets(Editor ed, ModalStack modals) {
        this.ed = ed;
        this.modals = modals;
    }

    public static int c(int slot) { return Theme.get(slot); }

    /** Empieza un fotograma nuevo. */
    public void begin() {
        hits.clear();
        tip = "";
    }

    /** Botón con icono Unicode (o texto) y ayuda que sale en la barra de estado. */
    public void button(Gfx g, int x, int y, int w, int h, String label, String tipText, boolean active, Runnable left) {
        button(g, x, y, w, h, label, tipText, active, left, null, null);
    }

    public void button(Gfx g, int x, int y, int w, int h, String label, String tipText, boolean active,
                Runnable left, Runnable right, Runnable dbl) {
        boolean hot = ed.mx >= x && ed.my >= y && ed.mx < x + w && ed.my < y + h;
        g.fillRect(x, y, w, h, active ? c(Theme.ACTIVE) : hot ? c(Theme.HOT) : c(Theme.BTN));
        g.rect(x, y, w, h, c(Theme.BORDER));
        if (label != null) g.textCentered(x, y, w, h, label, active ? c(Theme.ACTIVE_TEXT) : c(Theme.TEXT));
        if (hot && tipText != null) tip = tipText;
        region(x, y, w, h, left, right, dbl).tip = tipText;
    }

    public Hit region(int x, int y, int w, int h, Runnable left, Runnable right, Runnable dbl) {
        Hit hit = new Hit();
        hit.x = x;
        hit.y = y;
        hit.w = w;
        hit.h = h;
        hit.left = left;
        hit.right = right;
        hit.dbl = dbl;
        hits.add(hit);
        return hit;
    }

    /** Botón cuadrado de icono. Devuelve la x del siguiente. */
    public int ibtn(Gfx g, int x, int y, String icon, String tipText, boolean active, Runnable r) {
        button(g, x, y, 30, 26, icon, tipText, active, r);
        return x + 34;
    }

    /** Botón de icono algo más estrecho (para filas apretadas). */
    public int ibtn2(Gfx g, int x, int y, String icon, String tipText, Runnable r) {
        button(g, x, y, 29, 26, icon, tipText, false, r);
        return x + 32;
    }

    public void label(Gfx g, int x, int y, String s) { g.text(x, y, s, c(Theme.DIM)); }

    /** Muestra de color sobre un fondo de ajedrez (para ver la transparencia). */
    public void swatch(Gfx g, int x, int y, int w, int h, int c) {
        for (int yy = 0; yy < h; yy++) {
            for (int xx = 0; xx < w; xx++) {
                int chk = (((xx >> 2) + (yy >> 2)) & 1) == 0 ? 0xFFCCCCCC : 0xFF999999;
                g.set(x + xx, y + yy, Pix.over(chk, c));
            }
        }
    }

    public void thumb(Gfx g, int x, int y, int bw, int bh, FrameData f, nanoimagen.model.Project proj) {
        int pw = proj.w, ph = proj.h;
        int[] flat = f.flat(proj);
        double s = Math.min((double) bw / pw, (double) bh / ph);
        int tw = Math.max(1, (int) (pw * s)), th = Math.max(1, (int) (ph * s));
        int tx = x + (bw - tw) / 2, ty = y + (bh - th) / 2;
        for (int j = 0; j < th; j++) {
            int iy = Math.min(ph - 1, (int) (j / s));
            for (int i = 0; i < tw; i++) {
                int c = flat[iy * pw + Math.min(pw - 1, (int) (i / s))];
                if ((c >>> 24) != 255) c = Pix.over((((i >> 2) + (j >> 2)) & 1) == 0 ? 0xFFCCCCCC : 0xFF9A9A9A, c);
                g.set(tx + i, ty + j, c);
            }
        }
    }

    // ---------- botones de plugins ----------

    /** Lo que se dibuja en el botón: el icono si la fuente sabe pintarlo, si no la etiqueta, si no las iniciales. */
    public static String face(Extension e) {
        if (e.icon != null && !e.icon.isEmpty() && renderable(e.icon)) return e.icon;
        if (e.label != null && !e.label.isEmpty()) return e.shown(e.label);
        String nm = e.shown(e.name);
        return nm.length() <= 2 ? nm : nm.substring(0, 2);
    }

    private static boolean renderable(String s) {
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            if (!PixelFont.has(cp)) return false;
            i += Character.charCount(cp);
        }
        return true;
    }

    public boolean isActive(Extension e) { return e.isTool && ed.tool == Tool.CUSTOM && ed.activeExtension == e; }

    /** Botón de un plugin: una herramienta se elige, una acción se ejecuta. */
    public void extButton(Gfx g, Extension e, int x, int y, int w, int h) {
        button(g, x, y, w, h, face(e), e.shown(e.tip) + I18n.t(e.isTool ? " (herramienta de plugin)" : " (plugin)"), isActive(e),
                () -> { if (e.isTool) ed.selectExtension(e); else e.run(ed); });
    }

    /** Ancho del botón de un plugin: 30 como mínimo, más si la etiqueta es larga. */
    public int extWidth(Gfx g, Extension e) { return Math.max(30, g.textWidth(face(e)) + 14); }

    /**
     * Botones de los plugins de una zona, de izquierda a derecha y saltando de fila si no caben.
     * @return la y siguiente (la misma si no había ninguno)
     */
    public int strip(Gfx g, Place place, int x0, int y, int maxX, int h) {
        int x = x0;
        boolean any = false;
        for (Extension e : ed.extensions) {
            if (e.place != place) continue;
            int w = extWidth(g, e);
            if (x + w > maxX && x > x0) { x = x0; y += h + 4; }
            extButton(g, e, x, y, w, h);
            x += w + 4;
            any = true;
        }
        return any ? y + h + 4 : y;
    }
}
