package nanoimagen.editor;


/** Acciones de la aplicación que la interfaz y el teclado pueden pedir. Las implementa App. */
public interface AppCommands {
    void save(boolean saveAs);

    void open();

    void newDrawing();

    void export();

    void importSheet();

    void themeDialog();

    void editColor();

    void savePalette();

    void loadPalette();

    void loadReference();

    void pluginsDialog();

    /** Indexa el dibujo (pregunta cuántos colores) o, si ya está indexado, lo desindexa. */
    void toggleIndexed();

    /** Abre el diálogo para elegir el idioma. */
    void languageDialog();

    void aboutDialog();
}
