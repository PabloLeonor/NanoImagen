package nanoimagen.gfx;

import java.util.HashMap;
import java.util.Map;

/**
 * Fuente de bitmap propia: los caracteres latinos salen de {@link FontData} (generado una vez con tools/FontGen.java)
 * y los iconos de {@link Icons}. Se busca por punto de código Unicode, así que un botón puede llevar "✏" y se ve
 * igual en cualquier equipo, sin depender de las fuentes del sistema ni de java.awt.Font.
 */
public final class PixelFont {
    private PixelFont() {}

    /** Un carácter: bitmap de filas (bit 23 = columna 0), ancho de bitmap, avance y desplazamiento vertical. */
    public static final class Glyph {
        public final int w, adv, h, yoff;
        public final int[] rows;

        public Glyph(int w, int adv, int h, int yoff, int[] rows) {
            this.w = w;
            this.adv = adv;
            this.h = h;
            this.yoff = yoff;
            this.rows = rows;
        }
    }

    public static final int LINE = FontData.LINE_HEIGHT;
    private static final Map<Integer, Glyph> MAP = new HashMap<>();
    private static final Glyph MISSING;

    static {
        for (String s : FontData.GLYPHS) {
            String[] p = s.split(":");
            int cp = Integer.parseInt(p[0], 16), adv = Integer.parseInt(p[1]);
            String[] r = p[2].split(",");
            int[] rows = new int[r.length];
            for (int i = 0; i < r.length; i++) rows[i] = Integer.parseInt(r[i], 16);
            MAP.put(cp, new Glyph(Math.min(24, adv + 2), adv, rows.length, 0, rows));
        }
        for (String s : FontDataExtra.GLYPHS) {
            String[] p = s.split(":");
            int cp = Integer.parseInt(p[0], 16), adv = Integer.parseInt(p[1]);
            String[] r = p[2].split(",");
            int[] rows = new int[r.length];
            for (int i = 0; i < r.length; i++) rows[i] = Integer.parseInt(r[i], 16);
            MAP.putIfAbsent(cp, new Glyph(Math.min(24, adv + 2), adv, rows.length, 0, rows));
        }
        Icons.register(MAP);
        int[] box = new int[LINE];
        for (int y = 3; y <= 11; y++) box[y] = (y == 3 || y == 11) ? 0xFC0000 : 0x840000;
        MISSING = new Glyph(6, 8, LINE, 0, box);
    }

    public static Glyph glyph(int cp) {
        Glyph g = MAP.get(cp);
        return g != null ? g : MISSING;
    }

    public static int width(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            w += glyph(cp).adv;
        }
        return w;
    }

    public static boolean has(int cp) { return MAP.containsKey(cp); }
}
