package nanoimagen.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Operaciones de colores indexados: paletas sin repetidos, color más cercano y reducción de colores (median cut). */
public final class Indexing {
    private Indexing() {}

    /**
     * Copia de la paleta en la que no hay dos entradas iguales (las repetidas se desplazan 1 en el azul). Así cada
     * píxel del editor, que guarda un color, identifica un solo hueco aunque la paleta original tuviera repetidos.
     */
    public static int[] uniquify(int[] pal) {
        int[] out = pal.clone();
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < out.length; i++) {
            int c = out[i];
            while (!seen.add(c)) c = (c & 0xFFFFFF00) | (((c & 0xFF) + 1) & 0xFF);
            out[i] = c;
        }
        return out;
    }

    /** Distancia entre dos colores ARGB (alfa incluido si {@code full}). */
    public static long dist(int a, int b, boolean full) {
        long dr = ((a >> 16) & 255) - ((b >> 16) & 255), dg = ((a >> 8) & 255) - ((b >> 8) & 255), db = (a & 255) - (b & 255);
        long d = dr * dr + dg * dg + db * db;
        if (full) {
            long da = (a >>> 24) - (b >>> 24);
            d += da * da * 2;
        }
        return d;
    }

    /** Hueco de la paleta más parecido a {@code c}. */
    public static int nearest(int[] pal, int c, boolean full) {
        int best = 0;
        long bd = Long.MAX_VALUE;
        for (int i = 0; i < pal.length; i++) {
            if (pal[i] == c) return i;
            long d = dist(pal[i], c, full);
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    /**
     * Índice de cada píxel. Con {@code full} (dibujo ya indexado) se compara también el alfa; si no, lo casi
     * transparente va al primer hueco transparente de la paleta y el resto al hueco opaco más parecido.
     */
    public static int[] map(int[] pal, int[] flat, boolean full) {
        int trans = -1;
        for (int i = 0; i < pal.length && trans < 0; i++) if ((pal[i] >>> 24) < 128) trans = i;
        Map<Integer, Integer> cache = new HashMap<>();
        int[] out = new int[flat.length];
        for (int i = 0; i < flat.length; i++) {
            int c = flat[i];
            Integer k = cache.get(c);
            if (k == null) {
                if (!full && (c >>> 24) < 128 && trans >= 0) k = trans;
                else if (full && (c >>> 24) == 0 && trans >= 0) k = exactOr(pal, c, trans);
                else if (!full) k = nearestOpaque(pal, c);
                else k = nearest(pal, c, true);
                cache.put(c, k);
            }
            out[i] = k;
        }
        return out;
    }

    private static int exactOr(int[] pal, int c, int fallback) {
        for (int i = 0; i < pal.length; i++) if (pal[i] == c) return i;
        return fallback;
    }

    private static int nearestOpaque(int[] pal, int c) {
        int best = -1;
        long bd = Long.MAX_VALUE;
        for (int i = 0; i < pal.length; i++) {
            if ((pal[i] >>> 24) < 128) continue;
            long d = dist(pal[i], c, false);
            if (d < bd) { bd = d; best = i; }
        }
        return best < 0 ? 0 : best;
    }

    /**
     * Reduce las imágenes a {@code n} colores (median cut). Si alguna tiene píxeles transparentes, el hueco 0 queda
     * transparente. Si hay menos colores que {@code n} se usan solo esos y se rellena con negro hasta {@code n}.
     */
    public static int[] quantize(List<int[]> imgs, int n) {
        Map<Integer, Integer> hist = new LinkedHashMap<>();
        boolean transparent = false;
        for (int[] img : imgs) {
            for (int c : img) {
                if ((c >>> 24) < 128) { transparent = true; continue; }
                hist.merge(c | 0xFF000000, 1, Integer::sum);
            }
        }
        int target = Math.max(1, n - (transparent ? 1 : 0));
        List<Integer> colors = new ArrayList<>();
        if (hist.size() <= target) colors.addAll(hist.keySet());
        else colors = medianCut(hist, target);
        int[] pal = new int[n];
        int k = 0;
        if (transparent && n > 0) pal[k++] = 0;
        for (int c : colors) if (k < n) pal[k++] = c;
        while (k < n) pal[k++] = 0xFF000000;
        return pal;
    }

    private static final class Box {
        final List<int[]> items; // {color, count}
        Box(List<int[]> items) { this.items = items; }

        long total() { long t = 0; for (int[] it : items) t += it[1]; return t; }

        int widestChannel() {
            int[] lo = {255, 255, 255}, hi = {0, 0, 0};
            for (int[] it : items) {
                for (int ch = 0; ch < 3; ch++) {
                    int v = (it[0] >> (16 - 8 * ch)) & 255;
                    lo[ch] = Math.min(lo[ch], v);
                    hi[ch] = Math.max(hi[ch], v);
                }
            }
            int best = 0;
            for (int ch = 1; ch < 3; ch++) if (hi[ch] - lo[ch] > hi[best] - lo[best]) best = ch;
            return best;
        }

        int average() {
            long r = 0, g = 0, b = 0, t = total();
            for (int[] it : items) {
                r += (long) ((it[0] >> 16) & 255) * it[1];
                g += (long) ((it[0] >> 8) & 255) * it[1];
                b += (long) (it[0] & 255) * it[1];
            }
            return 0xFF000000 | ((int) Math.round((double) r / t) << 16) | ((int) Math.round((double) g / t) << 8) | (int) Math.round((double) b / t);
        }
    }

    private static List<Integer> medianCut(Map<Integer, Integer> hist, int target) {
        List<int[]> all = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : hist.entrySet()) all.add(new int[]{e.getKey(), e.getValue()});
        List<Box> boxes = new ArrayList<>();
        boxes.add(new Box(all));
        while (boxes.size() < target) {
            Box pick = null;
            for (Box b : boxes) if (b.items.size() > 1 && (pick == null || b.total() > pick.total())) pick = b;
            if (pick == null) break;
            final int ch = pick.widestChannel();
            final int shift = 16 - 8 * ch;
            pick.items.sort(Comparator.comparingInt((int[] it) -> (it[0] >> shift) & 255));
            long half = pick.total() / 2, acc = 0;
            int cut = 1;
            for (int i = 0; i < pick.items.size() - 1; i++) {
                acc += pick.items.get(i)[1];
                cut = i + 1;
                if (acc >= half) break;
            }
            boxes.remove(pick);
            boxes.add(new Box(new ArrayList<>(pick.items.subList(0, cut))));
            boxes.add(new Box(new ArrayList<>(pick.items.subList(cut, pick.items.size()))));
        }
        List<Integer> out = new ArrayList<>();
        for (Box b : boxes) out.add(b.average());
        // sin repetidos (dos cajas pueden dar el mismo promedio)
        return new ArrayList<>(new java.util.LinkedHashSet<>(out));
    }

    /** Colores distintos en orden de aparición (todo lo transparente cuenta como uno); null si pasan de {@code limit}. */
    public static int[] distinct(List<int[]> imgs, int limit) {
        Map<Integer, Integer> map = new LinkedHashMap<>();
        for (int[] img : imgs) {
            for (int c : img) {
                if ((c >>> 24) == 0) c = 0;
                if (!map.containsKey(c)) {
                    map.put(c, map.size());
                    if (map.size() > limit) return null;
                }
            }
        }
        int[] out = new int[map.size()];
        for (Map.Entry<Integer, Integer> e : map.entrySet()) out[e.getValue()] = e.getKey();
        return out;
    }

    /** Bits por píxel que hacen falta para {@code n} colores (1, 2, 4 u 8). */
    public static int bitsFor(int n) { return n <= 2 ? 1 : n <= 4 ? 2 : n <= 16 ? 4 : 8; }

}
