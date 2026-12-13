package nanoimagen.editor;

/** Herramientas del editor. */
public enum Tool {
    PENCIL("Pincel", "✏", 'P', true), ERASER("Goma de borrar", "⌫", 'E', true),
    FILL("Cubo de pintura", "🪣", 'F', true), SPRAY("Spray", "∴", 'A', true),
    PICKER("Cuentagotas", "💧", 'I', false), LINE("Línea", "╱", 'L', true),
    RECT("Cuadrado", "▭", 'R', true), ELLIPSE("Círculo / óvalo", "◯", 'O', true),
    TRIANGLE("Triángulo", "△", 'T', true), SEL_RECT("Selección cuadrada", "⬚", 'M', false),
    SEL_FREE("Selección libre", "➰", 'Q', false), WAND("Varita mágica", "🪄", 'W', false),
    MOVE("Mover selección", "✥", 'V', true),
    ZOOM("Lupa (clic: acercar, clic der.: alejar, arrastrar: zoom a la zona)", "🔍", 'Z', false),
    /** Herramienta que viene de un plugin: la concreta es {@code Editor.activeExtension}. Sin atajo. */
    CUSTOM("Herramienta de plugin", "\u2699", '\0', true);

    public final String label, icon;
    public final char key;
    /** Si es true, la herramienta modifica los píxeles (y no funciona en una capa oculta). */
    public final boolean paints;

    Tool(String label, String icon, char key, boolean paints) {
        this.label = label;
        this.icon = icon;
        this.key = key;
        this.paints = paints;
    }
}
