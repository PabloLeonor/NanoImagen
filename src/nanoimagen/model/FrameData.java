package nanoimagen.model;

import java.util.ArrayList;
import java.util.List;

/** Un fotograma: una celda por capa (las capas son las mismas en todos los fotogramas) y su retardo (para GIF). */
public final class FrameData {
    public final List<Layer> layers = new ArrayList<>();
    public int delayMs = 100;

    private int[] flat, world;
    public boolean dirty = true;

    /** Imagen aplanada del marco (con caché). Solo para el hilo que dibuja la interfaz. */
    public int[] flat(Project p) {
        refresh(p);
        return flat;
    }

    /** Imagen aplanada de todo el mundo (lo que hay fuera del marco también), con caché. */
    public int[] world(Project p) {
        refresh(p);
        return world;
    }

    private void refresh(Project p) {
        if (dirty || world == null || world.length != p.ww * p.wh || flat == null || flat.length != p.w * p.h) {
            world = composeWorld(layers, p);
            flat = crop(world, p);
            dirty = false;
        }
    }

    /** Aplana las capas visibles, de abajo arriba, en el tamaño del mundo. Devuelve un array nuevo. */
    public static int[] composeWorld(List<Layer> layers, Project p) {
        int[] out = new int[p.ww * p.wh];
        for (Layer l : layers) {
            if (!l.visible) continue;
            int[] q = l.px;
            if (q.length != out.length) continue; // capa con otra disposición (se arreglará con fitAll)
            for (int i = 0; i < out.length; i++) {
                int s = q[i];
                if (s == 0) continue;
                out[i] = l.opacity == 255 && l.blend == 0 ? Pix.over(out[i], s) : Pix.blend(out[i], s, l.blend, l.opacity);
            }
        }
        return out;
    }

    /** Recorta al marco un array del tamaño del mundo. */
    public static int[] crop(int[] world, Project p) {
        int[] out = new int[p.w * p.h];
        for (int y = 0; y < p.h; y++) System.arraycopy(world, (y + p.fy) * p.ww + p.fx, out, y * p.w, p.w);
        return out;
    }

    /** Lo que se exporta: las capas visibles aplanadas y recortadas al marco. */
    public static int[] compose(List<Layer> layers, Project p) { return crop(composeWorld(layers, p), p); }

    /** Atajo para dibujos cuyo mundo es justo el marco (w x h): aplana las capas visibles. */
    public static int[] compose(List<Layer> layers, int w, int h) {
        Project p = new Project(w, h, 0, false);
        return compose(layers, p);
    }

    /** Copia con píxeles propios. */
    public FrameData copy() {
        FrameData f = new FrameData();
        for (Layer l : layers) f.layers.add(l.copy());
        f.delayMs = delayMs;
        return f;
    }
}
