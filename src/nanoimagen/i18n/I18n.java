package nanoimagen.i18n;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Traducciones de la interfaz. Los textos del código están en español y esa misma frase es la clave: el español no
 * necesita tabla y lo que no esté traducido se ve en español. Cada idioma tiene una tabla {@code clave, texto, ...}
 * en {@code Tr_xx}. Los textos con datos usan {0}, {1}... ({@link #f}).
 *
 * El idioma por defecto es el inglés; si el sistema está en uno de los idiomas disponibles (por ejemplo, español)
 * se usa ese. La elección del usuario se guarda en ~/.nanoimagen/lang.txt.
 */
public final class I18n {
    private I18n() {}

    private static volatile Lang cur = Lang.ES;
    private static volatile Map<String, String> table = new HashMap<>();
    private static final Map<String, Pattern> TEMPLATES = new HashMap<>();
    private static final Pattern PH = Pattern.compile("\\{(\\d)\\}");

    public static Lang lang() { return cur; }

    public static void set(Lang l) {
        Map<String, String> t = new HashMap<>();
        String[] kv = Tables.of(l);
        for (int i = 0; i + 1 < kv.length; i += 2) t.put(kv[i], kv[i + 1]);
        synchronized (TEMPLATES) {
            TEMPLATES.clear();
            if (l != Lang.ES) for (String k : t.keySet()) if (k.contains("{0}")) TEMPLATES.put(k, toRegex(k));
        }
        table = t;
        cur = l;
    }

    /** Traduce un texto fijo. Si no hay traducción devuelve el mismo texto (en español). */
    public static String t(String es) {
        if (es == null || cur == Lang.ES) return es;
        String r = table.get(es);
        if (r == null && missing != null) missing.add(es);
        return r != null ? r : es;
    }

    /** Solo para pruebas: si no es null, aquí se anotan los textos que se pidieron y no tienen traducción. */
    public static volatile java.util.Set<String> missing;

    /** Traduce una plantilla y rellena {0}, {1}... */
    public static String f(String es, Object... args) {
        String s = t(es);
        if (args.length == 0) return s;
        Matcher m = PH.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            int i = m.group(1).charAt(0) - '0';
            m.appendReplacement(sb, Matcher.quoteReplacement(i < args.length ? String.valueOf(args[i]) : m.group()));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /**
     * Traduce un mensaje ya montado (por ejemplo el de una excepción, "Archivo de una versión más nueva (5)"):
     * primero busca el texto exacto y, si no, una plantilla que encaje.
     */
    public static String tMsg(String msg) {
        if (msg == null || cur == Lang.ES) return msg;
        String r = table.get(msg);
        if (r != null) return r;
        synchronized (TEMPLATES) {
            for (Map.Entry<String, Pattern> e : TEMPLATES.entrySet()) {
                Matcher m = e.getValue().matcher(msg);
                if (m.matches()) {
                    Object[] a = new Object[m.groupCount()];
                    for (int i = 0; i < a.length; i++) a[i] = m.group(i + 1);
                    return f(e.getKey(), a);
                }
            }
        }
        return msg;
    }

    private static Pattern toRegex(String key) {
        StringBuilder sb = new StringBuilder();
        Matcher m = PH.matcher(key);
        int last = 0;
        while (m.find()) {
            sb.append(Pattern.quote(key.substring(last, m.start()))).append("(.+?)");
            last = m.end();
        }
        sb.append(Pattern.quote(key.substring(last)));
        return Pattern.compile(sb.toString(), Pattern.DOTALL);
    }

    // ---------- elección del idioma ----------

    public static File prefFile() {
        return new File(new File(System.getProperty("user.home"), ".nanoimagen"), "lang.txt");
    }

    /** Idioma guardado por el usuario; si no hay, el del sistema si está disponible, y si no, inglés. */
    public static Lang detect() {
        Lang forced = Lang.of(System.getProperty("nano.lang"));
        if (forced != null) return forced; // -Dnano.lang=xx (también lo usan las pruebas)
        try {
            List<String> lines = Files.readAllLines(prefFile().toPath(), StandardCharsets.UTF_8);
            if (!lines.isEmpty()) {
                Lang l = Lang.of(lines.get(0));
                if (l != null) return l;
            }
        } catch (IOException | RuntimeException ignored) {
            // sin preferencia guardada
        }
        Lang sys = Lang.of(Locale.getDefault().getLanguage());
        return sys != null ? sys : Lang.EN;
    }

    public static void savePref(Lang l) {
        try {
            File f = prefFile();
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), (l.code + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            // no es grave: se vuelve a detectar al abrir
        }
    }
}
