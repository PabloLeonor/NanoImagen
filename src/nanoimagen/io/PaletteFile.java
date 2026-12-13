package nanoimagen.io;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import nanoimagen.model.Pix;
import nanoimagen.model.Project;

/** Paletas (.npal: una línea por color, #AARRGGBB). */
public final class PaletteFile {
    private PaletteFile() {}

    public static void save(int[] palette, File f) throws IOException {
        StringBuilder sb = new StringBuilder("NANOPAL\n");
        for (int c : palette) sb.append(Pix.hex(c)).append('\n');
        Files.write(f.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    public static int[] load(File f) throws IOException {
        List<String> lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
        if (lines.isEmpty() || !lines.get(0).trim().equals("NANOPAL")) throw new IOException("No es una paleta de Nano imagen");
        int[] out = Project.defaultPalette();
        int k = 0;
        for (int i = 1; i < lines.size() && k < 16; i++) {
            String s = lines.get(i).trim();
            if (s.isEmpty()) continue;
            if (s.startsWith("#")) s = s.substring(1);
            try {
                long v = Long.parseLong(s, 16);
                out[k++] = s.length() <= 6 ? (int) (0xFF000000L | v) : (int) v; // #RRGGBB = opaco
            } catch (NumberFormatException e) {
                throw new IOException("Color no válido en la paleta: " + s);
            }
        }
        return out;
    }
}
