package nanoimagen.ui;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import nanoimagen.model.Pix;

/** Colores de la interfaz: presets Oscuro y Claro, personalizables y guardados en ~/.nanoimagen/theme.txt. */
public final class Theme {
    public static final int BG = 0, PANEL = 1, BTN = 2, HOT = 3, ACTIVE = 4, ACTIVE_TEXT = 5, BORDER = 6, TEXT = 7, DIM = 8,
            CANVAS = 9, GRID_PX = 10, GRID_BLOCK = 11, TOAST = 12, FIELD = 13, STATUS = 14;

    public static final String[] NAMES = {"Fondo", "Paneles", "Botones", "Botón con el ratón encima", "Botón activo",
            "Texto del botón activo", "Bordes", "Texto", "Texto atenuado", "Fondo del lienzo", "Rejilla de píxeles",
            "Rejilla de bloques", "Avisos", "Cajas de texto", "Barra de estado"};
    private static final String[] KEYS = {"bg", "panel", "btn", "hot", "active", "activeText", "border", "text", "dim",
            "canvas", "gridPx", "gridBlock", "toast", "field", "status"};

    public static final int[] DARK = {0xFF26262B, 0xFF33333B, 0xFF474752, 0xFF5A5A69, 0xFF3D7BD9, 0xFFFFFFFF, 0xFF18181C,
            0xFFEDEDF3, 0xFFA0A0B0, 0xFF2D2D33, 0x30000000, 0xB000B4FF, 0xFFFFD866, 0xFF1E1E23, 0xFF1E1E23};
    public static final int[] LIGHT = {0xFFE6E6EC, 0xFFF4F4F8, 0xFFD9D9E2, 0xFFC8C8D6, 0xFF3D7BD9, 0xFFFFFFFF, 0xFF9A9AAA,
            0xFF1B1B22, 0xFF666676, 0xFFCFCFD8, 0x30000000, 0xB00080C8, 0xFFB35A00, 0xFFFFFFFF, 0xFFDADAE4};

    /** El tema en uso. Solo se toca con el cerrojo del editor tomado. */
    public static final Theme cur = new Theme();

    public final int[] c = DARK.clone();
    /** "dark", "light" o "custom". */
    public String preset = "dark";

    public static int get(int slot) { return cur.c[slot]; }

    public void applyPreset(String name) {
        System.arraycopy(name.equals("light") ? LIGHT : DARK, 0, c, 0, c.length);
        preset = name.equals("light") ? "light" : "dark";
    }

    public void set(int slot, int argb) {
        c[slot] = argb;
        preset = "custom";
    }

    public static File file() {
        return new File(new File(System.getProperty("user.home"), ".nanoimagen"), "theme.txt");
    }

    /** Lee el tema guardado; si no existe o está mal, se queda el oscuro. */
    public void load() {
        try {
            List<String> lines = Files.readAllLines(file().toPath(), StandardCharsets.UTF_8);
            for (String line : lines) {
                int eq = line.indexOf('=');
                if (eq < 0) continue;
                String k = line.substring(0, eq).trim(), v = line.substring(eq + 1).trim();
                if (k.equals("preset")) {
                    preset = v;
                    if (v.equals("dark") || v.equals("light")) applyPreset(v);
                    continue;
                }
                for (int i = 0; i < KEYS.length; i++) {
                    if (KEYS[i].equals(k)) c[i] = (int) Long.parseLong(v.replace("#", ""), 16);
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // sin archivo o archivo dañado: tema por defecto
        }
    }

    public void save() throws IOException {
        StringBuilder sb = new StringBuilder("preset=").append(preset).append('\n');
        for (int i = 0; i < KEYS.length; i++) sb.append(KEYS[i]).append('=').append(Pix.hex(c[i])).append('\n');
        File f = file();
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
    }
}
