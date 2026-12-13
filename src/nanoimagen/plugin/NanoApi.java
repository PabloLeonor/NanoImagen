package nanoimagen.plugin;

import nanoimagen.editor.Editor;
import nanoimagen.editor.Raster;
import nanoimagen.model.Layer;
import nanoimagen.model.Project;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

/**
 * La tabla {@code nano} que ven los plugins en Lua: leer y pintar píxeles de la capa actual, usar el pincel del
 * editor, mirar la paleta y moverse entre capas y fotogramas. Las coordenadas empiezan en 0 (esquina superior
 * izquierda); las capas y fotogramas, en 1. Los colores se pasan como {@code r, g, b [, a]} (0..255) o como texto
 * {@code "#RRGGBB"} / {@code "#RRGGBBAA"}.
 */
final class NanoApi {
    private interface Fn { Varargs call(Varargs a); }

    private final Editor ed;
    private final PixelEdit edit;

    private final PluginText text;

    NanoApi(Editor ed, PixelEdit edit, PluginText text) {
        this.text = text;
        this.ed = ed;
        this.edit = edit;
    }

    void install(Globals g) {
        LuaTable n = new LuaTable();
        def(n, "width", a -> LuaValue.valueOf(ed.proj.w));
        def(n, "height", a -> LuaValue.valueOf(ed.proj.h));
        def(n, "get", this::get);
        def(n, "set", this::set);
        def(n, "stamp", a -> { brush().stamp(a.checkint(1), a.checkint(2), color(a, 3, ed.primary)); done(); return LuaValue.NONE; });
        def(n, "line", a -> {
            brush().line(a.checkint(1), a.checkint(2), a.checkint(3), a.checkint(4), color(a, 5, ed.primary));
            done();
            return LuaValue.NONE;
        });
        def(n, "fill", a -> { brush().fill(a.checkint(1), a.checkint(2), color(a, 3, ed.primary)); done(); return LuaValue.NONE; });
        def(n, "brush_size", a -> LuaValue.valueOf(ed.size));
        def(n, "color", a -> rgba(a.optint(1, 1) == 2 ? ed.secondary : ed.primary));
        def(n, "set_color", a -> {
            int c = color(a, 2, ed.primary);
            if (a.checkint(1) == 2) ed.secondary = c;
            else ed.primary = c;
            ed.need();
            return LuaValue.NONE;
        });
        def(n, "palette", a -> {
            int i = a.checkint(1);
            if (i < 1 || i > ed.palSize()) throw new org.luaj.vm2.LuaError("palette: el hueco va de 1 a " + ed.palSize());
            return rgba(ed.proj.indexed() ? ed.proj.indexOut[i - 1] : ed.proj.palette[i - 1]);
        });
        def(n, "set_palette", a -> {
            int i = a.checkint(1);
            if (i < 1 || i > ed.palSize()) throw new org.luaj.vm2.LuaError("set_palette: el hueco va de 1 a " + ed.palSize());
            if (ed.proj.indexed()) { ed.indexing.setEntry(i - 1, color(a, 2, ed.primary)); return LuaValue.NONE; }
            if (ed.proj.paletteLocked) throw new org.luaj.vm2.LuaError("la paleta está fijada (🔒): desfíjala para cambiarla");
            ed.proj.palette[i - 1] = color(a, 2, ed.primary);
            ed.dirty = true;
            ed.need();
            return LuaValue.NONE;
        });
        def(n, "indexed", a -> LuaValue.valueOf(ed.proj.indexed()));
        def(n, "palette_size", a -> LuaValue.valueOf(ed.palSize()));
        def(n, "selected", a -> LuaValue.valueOf(selected(a.checkint(1), a.checkint(2))));
        def(n, "layer", a -> LuaValue.valueOf(ed.li + 1));
        def(n, "layers", a -> LuaValue.valueOf(ed.frame().layers.size()));
        def(n, "frame", a -> LuaValue.valueOf(ed.fi + 1));
        def(n, "frames", a -> LuaValue.valueOf(ed.proj.frames.size()));
        def(n, "select_layer", a -> {
            int i = a.checkint(1);
            if (i < 1 || i > ed.frame().layers.size()) throw new org.luaj.vm2.LuaError("select_layer: no existe la capa " + i);
            ed.layers.select(i - 1);
            return LuaValue.NONE;
        });
        def(n, "select_frame", a -> {
            int i = a.checkint(1);
            if (i < 1 || i > ed.proj.frames.size()) throw new org.luaj.vm2.LuaError("select_frame: no existe el fotograma " + i);
            ed.frames.select(i - 1);
            return LuaValue.NONE;
        });
        def(n, "add_layer", a -> {
            edit.commit();
            ed.layers.add();
            if (!a.isnoneornil(1)) ed.layer().name = a.checkjstring(1);
            return LuaValue.NONE;
        });
        def(n, "add_frame", a -> { edit.commit(); ed.frames.add(); return LuaValue.NONE; });
        def(n, "toast", a -> { ed.toast(text.tr(a.tojstring(1))); return LuaValue.NONE; });
        def(n, "t", a -> LuaValue.valueOf(text.tr(a.checkjstring(1))));
        def(n, "lang", a -> LuaValue.valueOf(nanoimagen.i18n.I18n.lang().code));
        g.set("nano", n);
        // print escribe en la barra de estado
        g.set("print", new VarArgFunction() {
            @Override public Varargs invoke(Varargs a) {
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i <= a.narg(); i++) sb.append(i > 1 ? "  " : "").append(a.tojstring(i));
                ed.toast(sb.toString());
                return NONE;
            }
        });
    }

    private void def(LuaTable t, String name, Fn f) {
        t.set(name, new VarArgFunction() {
            @Override public Varargs invoke(Varargs a) { return f.call(a); }
        });
    }

    // ---------- píxeles ----------

    private Varargs get(Varargs a) {
        int x = a.checkint(1), y = a.checkint(2);
        int i = ed.proj.widx(x, y);
        return rgba(i < 0 ? 0 : ed.layer().px[i]);
    }

    private Varargs set(Varargs a) {
        int x = a.checkint(1), y = a.checkint(2);
        if (!selected(x, y)) {
            // fuera del mundo: se agranda (con selección activa no se pinta fuera de ella)
            if (ed.sel != null || ed.proj.widx(x, y) >= 0 || !ed.growTo(x, y, x, y)) return LuaValue.NONE;
        }
        Layer l = ed.layer();
        edit.touch(l);
        int i = ed.proj.widx(x, y);
        l = ed.layer();
        l.px[i] = color(a, 3, ed.primary);
        done();
        return LuaValue.NONE;
    }

    /** Con selección solo cuentan los píxeles seleccionados; sin selección, todos los del mundo (el marco y lo de fuera). */
    private boolean selected(int x, int y) {
        int i = ed.proj.widx(x, y);
        if (i < 0) return false;
        return ed.sel == null || ed.sel[i];
    }

    /** El pincel del editor (tamaño, simetría, tramado, mosaico y selección incluidos), listo para pintar. */
    private Raster brush() {
        edit.touch(ed.layer());
        return ed.painter.bind();
    }

    private void done() {
        ed.frame().dirty = true;
        ed.dirty = true;
        ed.need();
    }

    // ---------- colores ----------

    private static Varargs rgba(int c) {
        return LuaValue.varargsOf(new LuaValue[]{LuaValue.valueOf((c >> 16) & 255), LuaValue.valueOf((c >> 8) & 255),
                LuaValue.valueOf(c & 255), LuaValue.valueOf((c >>> 24) & 255)});
    }

    /** Lee un color desde el argumento i: texto "#RRGGBB[AA]" o r, g, b [, a]. Si falta, devuelve {@code def}. */
    private static int color(Varargs a, int i, int def) {
        if (a.isnoneornil(i)) return def;
        if (a.arg(i).type() == LuaValue.TSTRING) return hex(a.checkjstring(i));
        int r = clamp(a.checkint(i)), g = clamp(a.checkint(i + 1)), b = clamp(a.checkint(i + 2));
        int al = a.isnoneornil(i + 3) ? 255 : clamp(a.checkint(i + 3));
        return al << 24 | r << 16 | g << 8 | b;
    }

    private static int hex(String s) {
        String h = s.startsWith("#") ? s.substring(1) : s;
        try {
            if (h.length() == 6) return 0xFF000000 | Integer.parseInt(h, 16);
            if (h.length() == 8) {
                long v = Long.parseLong(h, 16);
                return (int) (((v & 0xFF) << 24) | (v >>> 8));
            }
        } catch (NumberFormatException ignored) {
            // cae al error de abajo
        }
        throw new org.luaj.vm2.LuaError("color no válido: \"" + s + "\" (usa \"#RRGGBB\" o \"#RRGGBBAA\")");
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
}
