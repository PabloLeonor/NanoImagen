package nanoimagen.i18n;

import java.util.Locale;
import javax.swing.JComponent;

/** Pasa el idioma elegido a los diálogos de Swing (avisos y selector de archivos), en lo que Java traduzca. */
public final class SwingLocale {
    private SwingLocale() {}

    public static Locale of(Lang l) {
        return l == Lang.ZH ? new Locale("zh", "CN") : new Locale(l == Lang.TL ? "fil" : l.code);
    }

    public static void apply(Lang l) {
        Locale loc = of(l);
        JComponent.setDefaultLocale(loc);
        Locale.setDefault(Locale.Category.DISPLAY, loc);
    }
}
