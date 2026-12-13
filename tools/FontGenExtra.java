import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.TreeSet;

/**
 * Herramienta de desarrollo (no se usa al ejecutar Nano imagen): rasteriza los caracteres extra (letras con acento,
 * cirílico, chino y japonés) y escribe src/nanoimagen/gfx/FontDataExtra.java, con el mismo formato que FontData.
 * Latín y cirílico salen de "Inter" (SIL OFL 1.1) y los caracteres CJK de "Noto Sans CJK" (SIL OFL 1.1).
 * Uso: java -Djava.awt.headless=true tools/FontGenExtra.java caracteres.txt src/nanoimagen/gfx/FontDataExtra.java [tamañoCJK]
 */
public class FontGenExtra {
    public static void main(String[] a) throws Exception {
        String text = new String(Files.readAllBytes(Paths.get(a[0])), StandardCharsets.UTF_8);
        int cjkSize = a.length > 2 ? Integer.parseInt(a[2]) : 12;
        Font inter = new Font("Inter", Font.PLAIN, 12);
        Font sc = new Font("Noto Sans CJK SC", Font.PLAIN, cjkSize), jp = new Font("Noto Sans CJK JP", Font.PLAIN, cjkSize);
        BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g0 = scratch.createGraphics();
        FontMetrics fmInter = g0.getFontMetrics(inter);
        int lineH = fmInter.getHeight(), asc = fmInter.getAscent();
        TreeSet<Integer> cps = new TreeSet<>();
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (cp > 32) cps.add(cp);
        }
        try (PrintWriter out = new PrintWriter(a[1], "UTF-8")) {
            out.println("package nanoimagen.gfx;\n");
            out.println("/** Generado por tools/FontGenExtra.java (Inter y Noto Sans CJK, SIL OFL 1.1). No editar a mano. */");
            out.println("public final class FontDataExtra {\n    private FontDataExtra() {}\n");
            out.println("    /** mismo formato que FontData.GLYPHS */");
            out.println("    public static final String[] GLYPHS = {");
            for (int cp : cps) {
                Font f = inter;
                if (!inter.canDisplay(cp)) f = (cp >= 0x3040 && cp < 0x3100) ? jp : sc;
                if (!f.canDisplay(cp)) f = jp.canDisplay(cp) ? jp : sc;
                FontMetrics fm = g0.getFontMetrics(f);
                String ch = new String(Character.toChars(cp));
                int adv = Math.max(1, fm.stringWidth(ch)), w = Math.min(24, adv + 2);
                BufferedImage img = new BufferedImage(w, lineH, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = img.createGraphics();
                g.setFont(f);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
                g.setColor(java.awt.Color.WHITE);
                g.drawString(ch, 0, asc);
                g.dispose();
                int thr = f == inter ? 128 : 100;
                StringBuilder rows = new StringBuilder();
                for (int y = 0; y < lineH; y++) {
                    int bits = 0;
                    for (int x = 0; x < w; x++) if ((img.getRGB(x, y) >>> 24) >= thr) bits |= 1 << (23 - x);
                    rows.append(y > 0 ? "," : "").append(Integer.toHexString(bits));
                }
                out.println("        \"" + Integer.toHexString(cp) + ":" + adv + ":" + rows + "\",");
            }
            out.println("    };\n}");
        }
        System.out.println("glifos: " + cps.size() + ", altura de línea: " + lineH + " (Inter), CJK " + cjkSize + " px");
    }
}
