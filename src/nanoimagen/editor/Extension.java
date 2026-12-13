package nanoimagen.editor;

/**
 * Algo que añade un plugin al editor: un botón en una zona de la ventana que o bien hace una acción de un solo
 * clic, o bien es una herramienta nueva que se usa sobre el lienzo (pulsar, arrastrar, soltar).
 * El editor no sabe de qué lenguaje viene: las implementa el paquete {@code plugin}.
 */
public abstract class Extension {
    public final String name, icon, label, tip;
    public final Place place;
    /** true = herramienta para el lienzo; false = acción de un clic. */
    public final boolean isTool;

    protected Extension(String name, String icon, String label, String tip, Place place, boolean isTool) {
        this.name = name;
        this.icon = icon;
        this.label = label;
        this.tip = tip == null || tip.isEmpty() ? name : tip;
        this.place = place;
        this.isTool = isTool;
    }

    /** Texto tal como se muestra en el idioma actual. Los plugins pueden sobrescribirlo con sus propias traducciones. */
    public String shown(String text) { return nanoimagen.i18n.I18n.t(text); }

    /** Acción de un clic (solo si no es herramienta). Se llama con el cerrojo del editor tomado. */
    public void run(Editor ed) {}

    /** Herramienta: se pulsó el botón del ratón (1 = izquierdo, 3 = derecho) sobre el píxel (x, y). */
    public void press(Editor ed, int x, int y, int button) {}

    /** Herramienta: el ratón se movió con el botón pulsado. */
    public void drag(Editor ed, int x, int y) {}

    /** Herramienta: se soltó el botón. */
    public void release(Editor ed, int x, int y) {}
}
