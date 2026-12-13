package nanoimagen.ui;

import nanoimagen.i18n.I18n;
import nanoimagen.editor.Editor;
import nanoimagen.editor.Place;
import nanoimagen.gfx.Gfx;
import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Pix;
import nanoimagen.ui.dialogs.LayerDlg;
import nanoimagen.ui.dialogs.RefDlg;

import static nanoimagen.ui.Layout.*;
import static nanoimagen.ui.Widgets.c;

/** Nombres de capa para mostrar (la lista de capas vive en la línea de tiempo). */
public final class LayersPanel {
    private LayersPanel() {}

    private static final java.util.regex.Pattern DEFAULT_NAME = java.util.regex.Pattern.compile("Capa (\\d+)( copia)?");

    /** Nombre de capa para mostrar: los nombres por defecto ("Capa 2") se ven en el idioma de la interfaz. */
    public static String shown(String name) {
        java.util.regex.Matcher m = DEFAULT_NAME.matcher(name);
        if (!m.matches()) return name;
        return I18n.f("Capa {0}", m.group(1)) + (m.group(2) != null ? I18n.t(" copia") : "");
    }
}
