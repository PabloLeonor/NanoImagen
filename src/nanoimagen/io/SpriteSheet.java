package nanoimagen.io;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Project;

/** Hojas de sprites: exportar (PNG + JSON) e importar (cortar en celdas). */
public final class SpriteSheet {
    private SpriteSheet() {}

    private static String json(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char ch : s.toCharArray()) {
            if (ch == '"' || ch == '\\') sb.append('\\').append(ch);
            else if (ch < 32) sb.append(String.format("\\u%04x", (int) ch));
            else sb.append(ch);
        }
        return sb.append('"').toString();
    }

    /** Todos los fotogramas en una sola imagen (cols columnas, pad píxeles entre ellos) y un .json con las coordenadas. */
    public static List<File> exportSheet(Project p, File png, int cols, int pad) throws IOException {
        int n = p.frames.size();
        cols = Math.max(1, Math.min(cols, n));
        int rows = (n + cols - 1) / cols;
        int sw = cols * p.w + (cols - 1) * pad, sh = rows * p.h + (rows - 1) * pad;
        if ((long) sw * sh > 64_000_000L) throw new IOException("La hoja saldría demasiado grande (" + sw + " x " + sh + ")");
        int[] sheet = new int[sw * sh];
        StringBuilder js = new StringBuilder("{\n  \"frames\": [\n");
        for (int i = 0; i < n; i++) {
            int[] flat = FrameData.compose(p.frames.get(i).layers, p);
            int x0 = (i % cols) * (p.w + pad), y0 = (i / cols) * (p.h + pad);
            for (int y = 0; y < p.h; y++) System.arraycopy(flat, y * p.w, sheet, (y0 + y) * sw + x0, p.w);
            js.append("    {\"name\": ").append(json(png.getName().replaceFirst("\\.[^.]*$", "") + " " + (i + 1)))
                    .append(", \"x\": ").append(x0).append(", \"y\": ").append(y0)
                    .append(", \"w\": ").append(p.w).append(", \"h\": ").append(p.h)
                    .append(", \"duration\": ").append(p.frames.get(i).delayMs).append('}')
                    .append(i < n - 1 ? ",\n" : "\n");
        }
        js.append("  ],\n  \"meta\": {\n    \"image\": ").append(json(png.getName()))
                .append(",\n    \"size\": {\"w\": ").append(sw).append(", \"h\": ").append(sh).append("},\n")
                .append("    \"frameSize\": {\"w\": ").append(p.w).append(", \"h\": ").append(p.h).append("},\n")
                .append("    \"columns\": ").append(cols).append(", \"padding\": ").append(pad).append(",\n    \"tags\": [");
        for (int i = 0; i < p.tags.size(); i++) {
            Project.Tag t = p.tags.get(i);
            js.append(i == 0 ? "\n" : ",\n").append("      {\"name\": ").append(json(t.name))
                    .append(", \"from\": ").append(t.from).append(", \"to\": ").append(t.to).append('}');
        }
        js.append(p.tags.isEmpty() ? "]\n" : "\n    ]\n").append("  }\n}\n");
        if (!ImageIO.write(ImageExport.toImage(sheet, sw, sh, false, 0), "png", png)) throw new IOException("No se pudo escribir PNG");
        File jf = new File(png.getParentFile(), png.getName().replaceFirst("\\.[^.]*$", "") + ".json");
        Files.write(jf.toPath(), js.toString().getBytes(StandardCharsets.UTF_8));
        List<File> out = new ArrayList<>();
        out.add(png);
        out.add(jf);
        return out;
    }

    /** Corta una imagen en celdas de fw x fh; cada celda es un fotograma de un dibujo nuevo. */
    public static Project importSheet(Project src, int fw, int fh, boolean skipEmpty) throws IOException {
        int w = src.w, h = src.h;
        if (fw < 1 || fh < 1 || fw > w || fh > h) throw new IOException("El tamaño de celda no cabe en la imagen");
        int[] img = FrameData.compose(src.frames.get(0).layers, src);
        int cols = w / fw, rows = h / fh;
        Project p = new Project(fw, fh, 0, false);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int[] cell = new int[fw * fh];
                boolean any = false;
                for (int y = 0; y < fh; y++) {
                    for (int x = 0; x < fw; x++) {
                        int v = img[(r * fh + y) * w + c * fw + x];
                        cell[y * fw + x] = v;
                        if ((v >>> 24) != 0) any = true;
                    }
                }
                if (skipEmpty && !any) continue;
                FrameData f = new FrameData();
                Layer l = new Layer("Capa 1", fw, fh, 0);
                l.px = cell;
                f.layers.add(l);
                p.frames.add(f);
            }
        }
        if (p.frames.isEmpty()) p.frames.add(p.blankFrame());
        return p;
    }
}
