package nanoimagen.editor;

import java.util.Random;

/** Prepara el pincel ({@link Raster}) con los ajustes actuales del editor y marca los cambios. */
public final class Painter {
    public final Raster r = new Raster();
    public final Random rnd = new Random();
    private final Editor ed;

    public Painter(Editor ed) { this.ed = ed; }

    /** Apunta el pincel a la capa actual con tamaño, simetría, tramado y mosaico del editor. */
    public Raster bind() {
        r.bind(ed.layer().px, ed.proj, ed.sel).size = ed.size;
        r.symX = ed.symH;
        r.symY = ed.symV;
        r.dither = ed.dither;
        r.wrap = ed.tile;
        return r;
    }

    /** Avisa de que la capa cambió (hay que volver a aplanar y dibujar). */
    public void changed() {
        int[] px = ed.layer().px;
        for (nanoimagen.model.FrameData f : ed.proj.frames) {
            for (nanoimagen.model.Layer l : f.layers) if (l.px == px) { f.dirty = true; break; }
        }
        ed.frame().dirty = true;
        ed.dirty = true;
        ed.need();
    }
}
