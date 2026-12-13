package nanoimagen.plugin;

import nanoimagen.i18n.I18n;

import org.luaj.vm2.LuaValue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * Traducciones opcionales de un plugin. El plugin escribe sus textos en el idioma que quiera (es el de por defecto,
 * se muestra tal cual); si además da traducciones, se usan cuando el idioma del programa coincide.
 * Las traducciones se indican por texto original: {@code tr = { fr = { ["Mi texto"] = "Mon texte" } }}
 * y/o en un archivo junto al plugin (contorno.lua -> contorno.lang) con líneas {@code idioma<TAB>original<TAB>traducción}.
 */
final class PluginText {
    private final Map<String, Map<String, String>> byLang = new HashMap<>();

    /** Lee la tabla {@code tr} del plugin: { idioma = { original = traducción } }. */
    void addTable(LuaValue tr) {
        if (tr == null || !tr.istable()) return;
        LuaValue k = LuaValue.NIL;
        while (true) {
            org.luaj.vm2.Varargs n = tr.next(k);
            if ((k = n.arg1()).isnil()) break;
            LuaValue inner = n.arg(2);
            if (!inner.istable()) continue;
            LuaValue k2 = LuaValue.NIL;
            while (true) {
                org.luaj.vm2.Varargs m = inner.next(k2);
                if ((k2 = m.arg1()).isnil()) break;
                add(k.tojstring(), k2.tojstring(), m.arg(2).tojstring());
            }
        }
    }

    /** Lee el archivo de traducciones junto al plugin, si existe. */
    void addFile(File lua) throws IOException {
        String n = lua.getName();
        File f = new File(lua.getParentFile(), n.substring(0, n.length() - 4) + ".lang");
        if (!f.isFile() || f.length() > 256 * 1024) return;
        for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] p = line.split("\t", 3);
            if (p.length == 3) add(p[0], p[1].replace("\\n", "\n"), p[2].replace("\\n", "\n"));
        }
    }

    private void add(String lang, String original, String translated) {
        byLang.computeIfAbsent(lang.trim().toLowerCase(), x -> new HashMap<>()).put(original, translated);
    }

    /** Traducción en el idioma actual, o {@code original} sin tocar si el plugin no la da. */
    String tr(String original) {
        if (original == null) return null;
        Map<String, String> m = byLang.get(I18n.lang().code);
        String r = m == null ? null : m.get(original);
        return r != null ? r : original;
    }
}
