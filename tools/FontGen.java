import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.PrintWriter;

/**
 * Herramienta de desarrollo (no se usa al ejecutar Nano imagen): rasteriza los caracteres latinos con una fuente
 * del sistema y escribe src/nanoimagen/gfx/FontData.java con los bitmaps ya listos.
 * Uso: java -Djava.awt.headless=true tools/FontGen.java "Inter" 12 src/nanoimagen/gfx/FontData.java
 * Los bitmaps de Inter (SIL Open Font License 1.1) se pueden incrustar libremente.
 */
public class FontGen {
    public static void main(String[] a) throws Exception {
        String family = a[0];
        int size = Integer.parseInt(a[1]);
        Font font = new Font(family, Font.PLAIN, size);
        BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g0 = scratch.createGraphics();
        hints(g0, font);
        FontMetrics fm = g0.getFontMetrics();
        int lineH = fm.getHeight(), asc = fm.getAscent();
        StringBuilder chars = new StringBuilder();
        for (int c = 32; c < 127; c++) chars.append((char) c);
        chars.append("ÁÉÍÓÚÜÑáéíóúüñ¿¡·°×÷€…–—“”‘’«»ªº");
        try (PrintWriter out = new PrintWriter(a[2], "UTF-8")) {
            out.println("package nanoimagen.gfx;\n");
            out.println("/** Generado por tools/FontGen.java con la fuente \"" + family + "\" a " + size + " px. No editar a mano. */");
            out.println("public final class FontData {\n    private FontData() {}\n");
            out.println("    public static final int LINE_HEIGHT = " + lineH + ";\n");
            out.println("    /** codepoint:avance:fila0,fila1,... (cada fila es un entero en hexadecimal, bit más alto = columna 0) */");
            out.println("    public static final String[] GLYPHS = {");
            for (int i = 0; i < chars.length(); i++) {
                char ch = chars.charAt(i);
                int adv = fm.charWidth(ch), w = Math.max(1, adv + 2);
                BufferedImage img = new BufferedImage(w, lineH, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = img.createGraphics();
                hints(g, font);
                g.setColor(java.awt.Color.WHITE);
                g.drawString(String.valueOf(ch), 0, asc);
                g.dispose();
                StringBuilder rows = new StringBuilder();
                for (int y = 0; y < lineH; y++) {
                    int bits = 0;
                    for (int x = 0; x < Math.min(w, 24); x++) {
                        if ((img.getRGB(x, y) >>> 24) >= 128) bits |= 1 << (23 - x);
                    }
                    rows.append(y > 0 ? "," : "").append(Integer.toHexString(bits));
                }
                out.println("        \"" + Integer.toHexString(ch) + ":" + adv + ":" + rows + "\",");
            }
            out.println("    };\n}");
        }
        System.out.println("glifos: " + chars.length() + ", altura de línea: " + lineH);
    }

    static void hints(Graphics2D g, Font f) {
        g.setFont(f);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
    }
}
