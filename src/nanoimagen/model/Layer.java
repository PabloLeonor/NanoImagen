package nanoimagen.model;

import java.util.Arrays;

/**
 * Una capa en un fotograma (una "celda" de la línea de tiempo): sus propiedades (nombre, visibilidad, opacidad,
 * mezcla; las mismas en todos los fotogramas) y sus píxeles ARGB.
 * Los píxeles cubren el "mundo" del dibujo, que es más grande que el marco cuando hay contenido fuera de él
 * ({@link Project#ww}, {@link Project#fx}...). Dos celdas de distintos fotogramas pueden compartir el mismo array
 * (celda enlazada o mantenida): editar una edita las dos.
 */
public final class Layer {
    public String name;
    public boolean visible = true;
    /** Opacidad 0..255 y modo de mezcla (ver {@link Pix#blend}). */
    public int opacity = 255, blend = 0;
    public int[] px;
    /** Cómo están colocados los píxeles: tamaño del mundo y posición del marco dentro de él. */
    public int ww, wh, fx, fy;

    public Layer(String name, int w, int h, int fill) {
        this.name = name;
        this.ww = w;
        this.wh = h;
        this.px = new int[w * h];
        if (fill != 0) Arrays.fill(px, fill);
    }

    /** Capa vacía (o rellena) del tamaño del mundo del proyecto. */
    public Layer(String name, Project p, int fill) {
        this(name, p.ww, p.wh, fill);
        this.fx = p.fx;
        this.fy = p.fy;
    }

    /** Copia con píxeles propios (no compartidos). */
    public Layer copy() {
        Layer l = new Layer(name, 0, 0, 0);
        l.px = px.clone();
        l.ww = ww;
        l.wh = wh;
        l.fx = fx;
        l.fy = fy;
        l.visible = visible;
        l.opacity = opacity;
        l.blend = blend;
        return l;
    }

    /** Copia solo las propiedades (nombre, visibilidad...) de otra capa. */
    public void copyProps(Layer o) {
        name = o.name;
        visible = o.visible;
        opacity = o.opacity;
        blend = o.blend;
    }

    public boolean sameLayoutAs(Project.Grow g) { return ww == g.ow && wh == g.oh && fx == g.ofx && fy == g.ofy; }

    public boolean sameLayout(Project p) { return ww == p.ww && wh == p.wh && fx == p.fx && fy == p.fy; }

    /** Si los píxeles tienen otra disposición que el mundo actual, los recoloca (lo que quede fuera se pierde). */
    public void fit(Project p) {
        if (sameLayout(p)) return;
        px = relayout(px, ww, wh, fx, fy, p.ww, p.wh, p.fx, p.fy, 0);
        ww = p.ww;
        wh = p.wh;
        fx = p.fx;
        fy = p.fy;
    }

    /** Pasa un array de un mundo (ow x oh, marco en ofx,ofy) a otro (nw x nh, marco en nfx,nfy). */
    public static int[] relayout(int[] src, int ow, int oh, int ofx, int ofy, int nw, int nh, int nfx, int nfy, int fill) {
        int[] out = new int[nw * nh];
        if (fill != 0) Arrays.fill(out, fill);
        blit(src, ow, oh, ofx, ofy, out, nw, nh, nfx, nfy);
        return out;
    }

    /** Copia lo que se solape (en coordenadas del marco) de un mundo al otro. */
    public static void blit(int[] src, int ow, int oh, int ofx, int ofy, int[] dst, int nw, int nh, int nfx, int nfy) {
        int x0 = Math.max(-ofx, -nfx), x1 = Math.min(ow - ofx, nw - nfx);
        int y0 = Math.max(-ofy, -nfy), y1 = Math.min(oh - ofy, nh - nfy);
        if (x1 <= x0) return;
        for (int y = y0; y < y1; y++) System.arraycopy(src, (y + ofy) * ow + x0 + ofx, dst, (y + nfy) * nw + x0 + nfx, x1 - x0);
    }
}
