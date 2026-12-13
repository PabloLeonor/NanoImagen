package nanoimagen.editor;

/** Imagen de referencia para calcar. Se ve semitransparente bajo el dibujo y no se guarda en el archivo. */
public final class Reference {
    public int[] px;
    public int w, h, opacity = 110;
    public boolean show = true;

    public void set(int[] px, int w, int h) {
        this.px = px;
        this.w = w;
        this.h = h;
        this.show = true;
    }
}
