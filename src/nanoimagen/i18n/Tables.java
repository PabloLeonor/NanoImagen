package nanoimagen.i18n;

/** Reparte las tablas de cada idioma (generadas a partir de tools/i18n/*.tsv). */
final class Tables {
    private Tables() {}

    static String[] of(Lang l) {
        switch (l) {
            case EN: return Tr_en.KV;
            case TL: return Tr_tl.KV;
            case FR: return Tr_fr.KV;
            case RU: return Tr_ru.KV;
            case ZH: return Tr_zh.KV;
            case JA: return Tr_ja.KV;
            case IT: return Tr_it.KV;
            case DE: return Tr_de.KV;
            case DA: return Tr_da.KV;
            default: return new String[0];
        }
    }
}
