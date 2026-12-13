package nanoimagen.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Un dibujo. El tamaño se elige en bloques de 16x16, pero w/h son píxeles libres
 * (una imagen abierta puede no encajar en los bloques).
 */
public final class Project {
    public static final int BLOCK = 16;

    /** Tamaño del marco (lo que se exporta y se ve como dibujo). */
    public int w, h;
    /**
     * El "mundo": la zona donde viven los píxeles de todas las capas. Siempre contiene el marco y crece cuando se
     * trabaja fuera de él, así lo que sale del marco no se pierde. (fx, fy) es la esquina del marco dentro del mundo.
     */
    public int ww, wh, fx, fy;
    /** Color de fondo del lienzo (ARGB). Por defecto transparente (alfa). */
    public int bg;
    public final List<FrameData> frames = new ArrayList<>();
    public final int[] palette = defaultPalette();
    public boolean paletteLocked;
    /**
     * Si el dibujo es indexado: la paleta con la que se edita (sin colores repetidos; es lo que guardan los píxeles)
     * y la paleta real que se guarda en los archivos. Null si no está indexado.
     */
    public int[] indexPal, indexOut;
    /** Etiquetas de animación: nombre y rango de fotogramas (desde-hasta, ambos incluidos, base 0). */
    public final List<Tag> tags = new ArrayList<>();

    public static final class Tag {
        public String name;
        public int from, to;

        public Tag(String name, int from, int to) {
            this.name = name;
            this.from = from;
            this.to = to;
        }
    }

    public boolean indexed() { return indexPal != null; }

    public Project(int w, int h, int bg, boolean withFrame) {
        this.w = w;
        this.h = h;
        this.ww = w;
        this.wh = h;
        this.bg = bg;
        if (withFrame) frames.add(blankFrame());
    }

    public static Project ofBlocks(int bw, int bh, int bg) {
        return new Project(bw * BLOCK, bh * BLOCK, bg, true);
    }

    /** Fotograma nuevo: una capa inferior rellena con el color de fondo. */
    public FrameData blankFrame() {
        FrameData f = new FrameData();
        f.layers.add(new Layer("Capa 1", this, bg));
        return f;
    }

    /** Fotograma vacío con las mismas capas (nombres y propiedades) que el que se da: la de abajo con el color de fondo. */
    public FrameData blankLike(FrameData model) {
        FrameData f = new FrameData();
        for (int k = 0; k < model.layers.size(); k++) {
            Layer l = new Layer(model.layers.get(k).name, this, k == 0 ? bg : 0);
            l.copyProps(model.layers.get(k));
            f.layers.add(l);
        }
        f.delayMs = model.delayMs;
        return f;
    }

    /** Índice en el array de un mundo del píxel (x, y) en coordenadas del marco, o -1 si cae fuera del mundo. */
    public int widx(int x, int y) {
        int a = x + fx, b = y + fy;
        return a < 0 || b < 0 || a >= ww || b >= wh ? -1 : b * ww + a;
    }

    public boolean inWorld(int x, int y) { return widx(x, y) >= 0; }

    /** Resultado de agrandar el mundo: cómo pasar un array del mundo viejo al nuevo. */
    public static final class Grow {
        public final int ow, oh, ofx, ofy, nw, nh, nfx, nfy;

        Grow(int ow, int oh, int ofx, int ofy, int nw, int nh, int nfx, int nfy) {
            this.ow = ow; this.oh = oh; this.ofx = ofx; this.ofy = ofy;
            this.nw = nw; this.nh = nh; this.nfx = nfx; this.nfy = nfy;
        }

        public int[] px(int[] old, int fill) { return Layer.relayout(old, ow, oh, ofx, ofy, nw, nh, nfx, nfy, fill); }

        public boolean[] mask(boolean[] old) {
            if (old == null) return null;
            boolean[] out = new boolean[nw * nh];
            for (int y = 0; y < oh; y++) {
                for (int x = 0; x < ow; x++) if (old[y * ow + x]) out[(y - ofy + nfy) * nw + x - ofx + nfx] = true;
            }
            return out;
        }
    }

    /** Límite de seguridad: el mundo nunca pasa de esto por lado. */
    public static final int MAX_WORLD = 4096;

    /**
     * Agranda el mundo (si hace falta) para que contenga el rectángulo dado (coordenadas del marco, ambos extremos
     * incluidos). Crece en múltiplos de un bloque. Devuelve null si no hizo falta o si pasaría del límite.
     */
    public Grow grow(int x0, int y0, int x1, int y1) {
        int minX = -fx, minY = -fy, maxX = ww - fx - 1, maxY = wh - fy - 1;
        int nMinX = x0 < minX ? Math.floorDiv(x0, BLOCK) * BLOCK : minX, nMinY = y0 < minY ? Math.floorDiv(y0, BLOCK) * BLOCK : minY;
        int nMaxX = x1 > maxX ? Math.floorDiv(x1, BLOCK) * BLOCK + BLOCK - 1 : maxX, nMaxY = y1 > maxY ? Math.floorDiv(y1, BLOCK) * BLOCK + BLOCK - 1 : maxY;
        if (nMinX == minX && nMinY == minY && nMaxX == maxX && nMaxY == maxY) return null;
        int nw = nMaxX - nMinX + 1, nh = nMaxY - nMinY + 1;
        if (nw > MAX_WORLD || nh > MAX_WORLD) return null;
        Grow g = new Grow(ww, wh, fx, fy, nw, nh, -nMinX, -nMinY);
        java.util.IdentityHashMap<int[], int[]> done = new java.util.IdentityHashMap<>();
        for (FrameData f : frames) {
            for (int k = 0; k < f.layers.size(); k++) {
                Layer l = f.layers.get(k);
                if (!l.sameLayoutAs(g)) { l.fit(this); }
                int[] np = done.get(l.px);
                if (np == null) {
                    np = g.px(l.px, k == 0 ? bg : 0);
                    done.put(l.px, np);
                }
                l.px = np;
                l.ww = nw; l.wh = nh; l.fx = -nMinX; l.fy = -nMinY;
            }
        }
        ww = nw; wh = nh; fx = -nMinX; fy = -nMinY;
        for (FrameData f : frames) f.dirty = true;
        return g;
    }

    /** Recoloca las capas que tengan una disposición vieja (por ejemplo al deshacer algo anterior a un crecimiento). */
    public void fitAll() {
        for (FrameData f : frames) for (Layer l : f.layers) l.fit(this);
    }

    public Project copy() {
        Project p = new Project(w, h, bg, false);
        p.ww = ww; p.wh = wh; p.fx = fx; p.fy = fy;
        java.util.IdentityHashMap<int[], int[]> shared = new java.util.IdentityHashMap<>();
        for (FrameData f : frames) {
            FrameData c = f.copy();
            for (int k = 0; k < c.layers.size(); k++) {
                int[] orig = f.layers.get(k).px;
                int[] prev = shared.putIfAbsent(orig, c.layers.get(k).px);
                if (prev != null) c.layers.get(k).px = prev; // las celdas enlazadas siguen enlazadas
            }
            p.frames.add(c);
        }
        System.arraycopy(palette, 0, p.palette, 0, palette.length);
        p.paletteLocked = paletteLocked;
        if (indexPal != null) {
            p.indexPal = indexPal.clone();
            p.indexOut = indexOut.clone();
        }
        for (Tag t : tags) p.tags.add(new Tag(t.name, t.from, t.to));
        return p;
    }

    /** Los 16 colores clásicos de Paint. */
    public static int[] defaultPalette() {
        return new int[]{
            0xFF000000, 0xFF808080, 0xFF800000, 0xFFFF0000,
            0xFF808000, 0xFFFFFF00, 0xFF008000, 0xFF00FF00,
            0xFF008080, 0xFF00FFFF, 0xFF000080, 0xFF0000FF,
            0xFF800080, 0xFFFF00FF, 0xFFC0C0C0, 0xFFFFFFFF};
    }
}
