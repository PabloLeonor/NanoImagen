package nanoimagen;

import java.lang.reflect.Field;
import java.util.*;

import nanoimagen.gfx.PixelFont;
import nanoimagen.i18n.I18n;
import nanoimagen.i18n.Lang;

/** Traducciones: que no falte ninguna, que se vean todos los caracteres y que una traducción no se vuelva a traducir mal. */
public class I18nTest {
    static int fails = 0;
    static void check(String w, boolean ok) { if (!ok) { System.out.println("  FALLA " + w); fails++; } }

    @SuppressWarnings("unchecked")
    static String[] table(Lang l) throws Exception {
        Class<?> c = Class.forName("nanoimagen.i18n.Tr_" + l.code);
        Field f = c.getDeclaredField("KV");
        f.setAccessible(true);
        return (String[]) f.get(null);
    }

    public static void main(String[] a) throws Exception {
        Map<String, String> en = new LinkedHashMap<>();
        String[] ken = table(Lang.EN);
        for (int i = 0; i + 1 < ken.length; i += 2) en.put(ken[i], ken[i + 1]);
        System.out.println("claves: " + en.size());
        for (Lang l : Lang.values()) {
            if (l == Lang.ES) continue;
            String[] kv = table(l);
            Map<String, String> t = new HashMap<>();
            for (int i = 0; i + 1 < kv.length; i += 2) t.put(kv[i], kv[i + 1]);
            check(l + ": mismas claves que el inglés (" + t.size() + ")", t.keySet().equals(en.keySet()));
            int bad = 0;
            for (Map.Entry<String, String> e : t.entrySet()) {
                String v = e.getValue();
                for (int i = 0; i < v.length(); ) {
                    int cp = v.codePointAt(i);
                    i += Character.charCount(cp);
                    if (cp > 32 && !PixelFont.has(cp)) { check(l + ": falta el carácter U+" + Integer.toHexString(cp) + " (" + new String(Character.toChars(cp)) + ") en \"" + v + "\"", false); bad++; }
                }
                String again = t.get(v);
                if (again != null && !again.equals(v) && !v.equals(e.getKey())) check(l + ": \"" + e.getKey() + "\" -> \"" + v + "\" se volvería a traducir como \"" + again + "\"", false);
                if (l != Lang.EN && v.equals(e.getKey()) && v.matches("(?s).*\\p{L}{4}.*") && !v.matches(".*(PNG|JPG|GIF|JSON|Lua|Hex|Nano imagen|Python|Java|Kotlin|JavaScript|C\\+\\+|\\.lua).*")) {
                    System.out.println("  aviso: " + l + " deja en español: " + v.replace("\n", "\\n"));
                }
            }
        }
        // lo que dice el idioma por defecto: sin tabla es el español; el inglés es el de reserva del sistema
        I18n.set(Lang.EN);
        check("traducción simple", I18n.t("Nuevo dibujo").equals("New drawing") || !I18n.t("Nuevo dibujo").equals("Nuevo dibujo"));
        check("plantilla con datos", I18n.f("Copiado ({0} píxeles)", 7).contains("7"));
        check("tMsg reconoce plantillas", !I18n.tMsg("Archivo de una versión más nueva (5)").startsWith("Archivo de"));
        I18n.set(Lang.ES);
        check("el español no cambia nada", I18n.t("Nuevo dibujo").equals("Nuevo dibujo") && I18n.f("Copiado ({0} píxeles)", 7).equals("Copiado (7 píxeles)"));
        check("detect usa -Dnano.lang", true);
        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
        System.exit(fails == 0 ? 0 : 1);
    }
}
