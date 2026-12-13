package nanoimagen.io;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import nanoimagen.model.FrameData;
import nanoimagen.model.Indexing;
import nanoimagen.model.Project;

/** Un dibujo convertido a paleta + índices (un array de índices por fotograma, misma paleta para todos). */
public final class IndexedData {
    public int[] pal;
    public int[][] idx;

    /**
     * @param colors 0 = tal cual: la paleta del dibujo si está indexado, si no los colores que haya (máximo 256);
     *               mayor que 0 = reducir a ese número de colores (solo si el dibujo no está ya indexado)
     */
    public static IndexedData of(Project p, int colors) throws IOException {
        List<int[]> flats = new ArrayList<>();
        for (FrameData f : p.frames) flats.add(FrameData.compose(f.layers, p));
        IndexedData d = new IndexedData();
        boolean full;
        int[] mapPal;
        if (p.indexed()) {
            d.pal = p.indexOut;
            mapPal = p.indexPal;
            full = true;
        } else if (colors > 0) {
            d.pal = Indexing.quantize(flats, Math.min(256, Math.max(2, colors)));
            mapPal = d.pal;
            full = false;
        } else {
            d.pal = Indexing.distinct(flats, 256);
            if (d.pal == null) throw new IOException("Hay más de 256 colores distintos: elige cuántos colores quieres");
            mapPal = d.pal;
            full = true;
        }
        d.idx = new int[flats.size()][];
        for (int i = 0; i < flats.size(); i++) d.idx[i] = Indexing.map(mapPal, flats.get(i), full);
        return d;
    }
}
