package nanoimagen.i18n;

/** Idiomas de la interfaz. El nombre se escribe en el propio idioma (así se reconoce aunque no se entienda el resto). */
public enum Lang {
    EN("en", "English"), ES("es", "Español"), TL("tl", "Tagalog"), FR("fr", "Français"), RU("ru", "Русский"),
    ZH("zh", "中文"), JA("ja", "日本語"), IT("it", "Italiano"), DE("de", "Deutsch"), DA("da", "Dansk");

    public final String code, label;

    Lang(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static Lang of(String code) {
        if (code == null) return null;
        String c = code.trim().toLowerCase();
        if (c.equals("fil")) c = "tl"; // Filipino
        for (Lang l : values()) if (l.code.equals(c)) return l;
        return null;
    }
}
