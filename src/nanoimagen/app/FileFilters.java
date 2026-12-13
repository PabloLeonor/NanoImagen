package nanoimagen.app;

import javax.swing.filechooser.FileNameExtensionFilter;

import nanoimagen.i18n.I18n;

/** Filtros del selector de archivos (se crean al pedirlos para usar el idioma actual). */
public final class FileFilters {
    private FileFilters() {}

    public static FileNameExtensionFilter nano() {
        return new FileNameExtensionFilter(I18n.t("Dibujo de Nano imagen (*.nano)"), "nano");
    }

    public static FileNameExtensionFilter images() {
        return new FileNameExtensionFilter(I18n.t("Imágenes y dibujos (*.nano, *.png, *.jpg, *.gif, *.bmp)"),
                "nano", "png", "jpg", "jpeg", "gif", "bmp");
    }

    public static FileNameExtensionFilter palette() {
        return new FileNameExtensionFilter(I18n.t("Paleta de Nano imagen (*.npal)"), "npal");
    }
}
