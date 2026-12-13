package nanoimagen.plugin;

import nanoimagen.i18n.I18n;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import nanoimagen.editor.Editor;
import nanoimagen.editor.Extension;
import nanoimagen.editor.Place;
import nanoimagen.editor.Tool;

import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.OneArgFunction;

/**
 * Busca los plugins (archivos .lua) en las carpetas de plugins, los carga cada uno en su propio intérprete cerrado y
 * añade sus botones y herramientas al editor.
 *
 * Un archivo declara lo suyo con {@code plugin { ... }} (puede haber varios por archivo):
 * <pre>
 * plugin {
 *   name  = "Contorno",            -- nombre (obligatorio)
 *   icon  = "◯",                   -- icono Unicode, o bien...
 *   label = "Ctn",                 -- ...etiqueta de texto (si el icono no se puede dibujar, se usa esta)
 *   tip   = "Dibuja un contorno",  -- ayuda en la barra de estado
 *   place = "tools",               -- tools | top | layers | frames | palette
 *   run   = function() ... end     -- ACCIÓN: se ejecuta al pulsar el botón
 *   -- o bien HERRAMIENTA para el lienzo:
 *   press = function(x, y, btn) ... end, drag = function(x, y) ... end, release = function(x, y) ... end
 * }
 * </pre>
 */
public final class PluginManager {

    /** Resultado de cargar un archivo. */
    public static final class Report {
        public final String file;
        public final boolean ok;
        /** Si ok: lista de nombres cargados; si no: el error. */
        public final String message;

        Report(String file, boolean ok, String message) {
            this.file = file;
            this.ok = ok;
            this.message = message;
        }
    }

    private static final long MAX_FILE_BYTES = 256 * 1024;

    private final Editor ed;
    private final List<File> folders = new ArrayList<>();
    private final List<Extension> mine = new ArrayList<>();
    private final List<Report> reports = new ArrayList<>();

    public PluginManager(Editor ed, File... folders) {
        this.ed = ed;
        this.folders.addAll(Arrays.asList(folders));
    }

    public List<File> folders() { return folders; }

    public List<Report> reports() { return reports; }

    /** Quita lo cargado antes y vuelve a leer todas las carpetas. Llamar con el cerrojo del editor tomado. */
    public void reload() {
        ed.extensions.removeAll(mine);
        if (mine.contains(ed.activeExtension)) {
            ed.activeExtension = null;
            ed.tool = Tool.PENCIL;
        }
        mine.clear();
        reports.clear();
        for (File dir : folders) {
            File[] files = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".lua"));
            if (files == null) continue;
            Arrays.sort(files, Comparator.comparing(File::getName));
            for (File f : files) loadFile(f);
        }
        ed.extensions.addAll(mine);
        ed.need();
    }

    private void loadFile(File f) {
        try {
            if (f.length() > MAX_FILE_BYTES) throw new IOException("el archivo es demasiado grande");
            String code = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            LuaSandbox sandbox = new LuaSandbox();
            PixelEdit edit = new PixelEdit(ed);
            PluginText text = new PluginText();
            text.addFile(f);
            new NanoApi(ed, edit, text).install(sandbox.globals);
            List<Extension> found = new ArrayList<>();
            sandbox.globals.set("plugin", new OneArgFunction() {
                @Override public LuaValue call(LuaValue spec) {
                    found.add(build(spec, sandbox, edit, text));
                    return NIL;
                }
            });
            sandbox.runSource(code, "@" + f.getName());
            if (found.isEmpty()) throw new LuaError(I18n.t("el archivo no declara ningún plugin { ... }"));
            mine.addAll(found);
            StringBuilder names = new StringBuilder();
            for (Extension e : found) names.append(names.length() == 0 ? "" : ", ").append(e.name);
            reports.add(new Report(f.getName(), true, names.toString()));
        } catch (IOException | RuntimeException e) {
            reports.add(new Report(f.getName(), false, Messages.clean(e)));
        }
    }

    /** Convierte la tabla {@code plugin { ... }} en una extensión, comprobando que esté completa. */
    private static Extension build(LuaValue spec, LuaSandbox sandbox, PixelEdit edit, PluginText text) {
        text.addTable(spec.get("tr"));
        if (!spec.istable()) throw new LuaError(I18n.t("plugin { ... } espera una tabla"));
        String name = text(spec, "name");
        if (name == null || name.trim().isEmpty()) throw new LuaError(I18n.t("a un plugin le falta name = \"...\""));
        String placeId = text(spec, "place");
        Place place = placeId == null ? Place.TOOLS : Place.of(placeId);
        if (place == null) throw new LuaError(I18n.f("{0}: place = \"{1}\" no existe (usa: {2})", name, placeId, Place.names()));
        LuaValue run = fn(spec, "run"), press = fn(spec, "press"), drag = fn(spec, "drag"), release = fn(spec, "release");
        String type = text(spec, "type");
        boolean tool = type != null ? type.equalsIgnoreCase("tool") : press != null;
        if (type != null && !type.equalsIgnoreCase("tool") && !type.equalsIgnoreCase("action")) {
            throw new LuaError(I18n.f("{0}: type debe ser \"tool\" o \"action\"", name));
        }
        if (tool && press == null) throw new LuaError(I18n.f("{0}: una herramienta necesita press = function(x, y, btn) ... end", name));
        if (!tool && run == null) throw new LuaError(I18n.f("{0}: una acción necesita run = function() ... end", name));
        LuaExtension ext = new LuaExtension(name.trim(), text(spec, "icon"), text(spec, "label"), text(spec, "tip"), place, tool,
                sandbox, edit, run, press, drag, release);
        ext.text(text);
        return ext;
    }

    private static String text(LuaValue t, String key) {
        LuaValue v = t.get(key);
        return v.isnil() ? null : v.tojstring();
    }

    private static LuaValue fn(LuaValue t, String key) {
        LuaValue v = t.get(key);
        if (v.isnil()) return null;
        if (!v.isfunction()) throw new LuaError(I18n.f("{0} tiene que ser una función", key));
        return v;
    }
}
