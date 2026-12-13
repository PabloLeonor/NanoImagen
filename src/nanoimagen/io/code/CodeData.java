package nanoimagen.io.code;

import java.io.IOException;

import nanoimagen.io.IndexedData;
import nanoimagen.model.FrameData;
import nanoimagen.model.Project;

/** Datos listos para emitir: todos los fotogramas aplanados, y opcionalmente paleta + índices. */
public final class CodeData {
    public String name;
    public int w, h, frames;
    public int[][] argb;
    /** Solo si es indexado. */
    public int[] palette;
    public int[][] indices;

    /** Aplana los fotogramas y, si {@code indexed}, construye la paleta y los índices (ver {@link IndexedData#of}). */
    public static CodeData of(Project p, boolean indexed, String rawName, int colors) throws IOException {
        CodeData d = new CodeData();
        d.name = rawName;
        d.w = p.w;
        d.h = p.h;
        d.frames = p.frames.size();
        d.argb = new int[d.frames][];
        for (int i = 0; i < d.frames; i++) d.argb[i] = FrameData.compose(p.frames.get(i).layers, p);
        if (indexed) {
            IndexedData x = IndexedData.of(p, colors);
            d.palette = x.pal;
            d.indices = x.idx;
        }
        return d;
    }

    public static CodeData of(Project p, boolean indexed, String rawName) throws IOException {
        return of(p, indexed, rawName, 0);
    }
}
