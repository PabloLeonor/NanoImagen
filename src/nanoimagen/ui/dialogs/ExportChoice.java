package nanoimagen.ui.dialogs;

import nanoimagen.io.code.CodeLang;

/** Lo que se eligió en el diálogo de exportar. */
public final class ExportChoice {
    public String format;       // png, pngi, jpg, gif, code
    public CodeLang lang;
    public boolean indexed;
    public int cols, pad;
    /** Colores a los que reducir al indexar (0 = tal cual). */
    public int colors;
}
