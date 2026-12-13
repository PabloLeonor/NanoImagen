package nanoimagen.editor;

import java.util.ArrayList;
import java.util.List;

import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;

/**
 * Celdas (una capa en un fotograma): enlazar, mantener y separar. Una celda enlazada comparte los píxeles con otra,
 * así que una imagen puede durar varios fotogramas y editarla cambia todos a la vez.
 */
public final class CelOps {
    private final Editor ed;

    public CelOps(Editor ed) { this.ed = ed; }

    /** Pone nuevos arrays de píxeles en esas capas y lo apunta para deshacer (se vuelve a poner el array viejo). */
    void swap(List<Layer> layers, List<int[]> news) {
        final List<int[]> olds = new ArrayList<>();
        for (Layer l : layers) olds.add(l.px);
        for (int i = 0; i < layers.size(); i++) layers.get(i).px = news.get(i);
        ed.history.push(new History.Entry(
                () -> { for (int i = 0; i < layers.size(); i++) layers.get(i).px = olds.get(i); ed.touch(); },
                () -> { for (int i = 0; i < layers.size(); i++) layers.get(i).px = news.get(i); ed.touch(); }));
        ed.touch();
    }

    /** ¿La celda de esta capa en el fotograma {@code fi} comparte los píxeles con la del fotograma anterior? */
    public boolean heldFromPrev(int fi, int li) {
        List<FrameData> fr = ed.proj.frames;
        return fi > 0 && li < fr.get(fi).layers.size() && fr.get(fi).layers.get(li).px == fr.get(fi - 1).layers.get(li).px;
    }

    /** ¿Comparte píxeles con alguna otra celda (de cualquier fotograma)? */
    public boolean isLinked(int fi, int li) {
        int[] px = ed.proj.frames.get(fi).layers.get(li).px;
        for (int k = 0; k < ed.proj.frames.size(); k++) if (k != fi && ed.proj.frames.get(k).layers.get(li).px == px) return true;
        return false;
    }

    /** Cuántos fotogramas seguidos dura la imagen de esta celda a partir de {@code fi}. */
    public int runLength(int fi, int li) {
        int n = 1;
        while (fi + n < ed.proj.frames.size() && heldFromPrev(fi + n, li)) n++;
        return n;
    }

    /** La celda actual pasa a compartir la imagen de la del fotograma anterior (la mantiene un fotograma más). */
    public void linkWithPrev() {
        if (ed.fi == 0) { ed.toast("No hay fotograma anterior"); return; }
        Layer cur = ed.layer(), prev = ed.proj.frames.get(ed.fi - 1).layers.get(ed.li);
        if (cur.px == prev.px) { ed.toast("Ya está enlazada con la anterior"); return; }
        List<Layer> ls = new ArrayList<>();
        List<int[]> ns = new ArrayList<>();
        ls.add(cur);
        ns.add(prev.px);
        swap(ls, ns);
        ed.toast("Celda enlazada: comparte imagen con la anterior");
    }

    /** Hace que la celda actual dure también el fotograma siguiente (si no existe, lo crea). */
    public void extend() {
        final History.Struct a = ed.history.capture();
        boolean created = false;
        if (ed.fi + 1 >= ed.proj.frames.size()) {
            ed.proj.frames.add(ed.proj.blankLike(ed.frame()));
            ed.tags.frameInserted(ed.fi + 1);
            created = true;
        }
        Layer cur = ed.layer(), next = ed.proj.frames.get(ed.fi + 1).layers.get(ed.li);
        final Layer nextL = next;
        final int[] oldPx = next.px, newPx = cur.px;
        if (oldPx == newPx && !created) { ed.toast("Ya dura el fotograma siguiente"); return; }
        next.px = newPx;
        ed.fi++;
        final History.Struct b = ed.history.capture();
        ed.history.push(new History.Entry(
                () -> { ed.history.restore(a); nextL.px = oldPx; },
                () -> { ed.history.restore(b); nextL.px = newPx; }));
        ed.touch();
    }

    /** Separa la celda actual: pasa a tener una copia propia de la imagen (ya no cambia a la vez que las demás). */
    public void unlink() {
        if (!isLinked(ed.fi, ed.li)) { ed.toast("La celda ya es independiente"); return; }
        List<Layer> ls = new ArrayList<>();
        List<int[]> ns = new ArrayList<>();
        ls.add(ed.layer());
        ns.add(ed.layer().px.clone());
        swap(ls, ns);
        ed.toast("Celda separada: ahora tiene su propia imagen");
    }

    // ---------- fusionar solo en algunos fotogramas ----------

    /**
     * Pasa el contenido de las capas {@code srcs} a la capa {@code dst}, SOLO en los fotogramas {@code frames}.
     * Las capas siguen existiendo en todos los fotogramas (todos comparten las mismas capas); en estos las celdas de
     * origen quedan vacías. Cada celda afectada recibe su propia imagen, así que las enlazadas se separan y los demás
     * fotogramas no cambian. Las capas se componen de abajo arriba con su opacidad y mezcla. Un solo Ctrl+Z.
     * @return cuántos fotogramas cambiaron
     */
    public int mergeInFrames(List<Integer> frames, int dst, List<Integer> srcs) {
        java.util.TreeSet<Integer> all = new java.util.TreeSet<>(srcs);
        all.add(dst);
        if (all.size() < 2) return 0;
        nanoimagen.model.Project p = ed.proj;
        List<Layer> ls = new ArrayList<>();
        List<int[]> ns = new ArrayList<>();
        int changed = 0;
        for (int fi : frames) {
            if (fi < 0 || fi >= p.frames.size()) continue;
            FrameData f = p.frames.get(fi);
            int n = f.layers.get(dst).px.length;
            int[] out = new int[n];
            for (int li : all) {               // de abajo arriba
                Layer l = f.layers.get(li);
                if (l.px.length != n) continue;
                boolean useProps = li != dst && l.visible;
                if (li != dst && !l.visible) continue;
                for (int i = 0; i < n; i++) out[i] = useProps ? nanoimagen.model.Pix.blend(out[i], l.px[i], l.blend, l.opacity)
                                                               : nanoimagen.model.Pix.over(out[i], l.px[i]);
            }
            for (int li : all) {
                Layer l = f.layers.get(li);
                if (li == dst) { ls.add(l); ns.add(out); }
                else if (l.visible) {
                    int[] e = new int[n];
                    if (li == 0 && p.bg != 0) java.util.Arrays.fill(e, p.bg);
                    ls.add(l);
                    ns.add(e);
                }
            }
            changed++;
        }
        if (changed > 0) swap(ls, ns);
        return changed;
    }

    /** Une la capa actual con la de debajo, solo en los fotogramas elegidos. */
    public void mergeDownInSelected() {
        if (ed.li == 0) { ed.toast("No hay capa debajo"); return; }
        java.util.List<Integer> fr = ed.selFrames();
        int n = mergeInFrames(fr, ed.li - 1, java.util.Collections.singletonList(ed.li));
        if (n > 0) ed.toast(nanoimagen.i18n.I18n.f("Capas unidas en {0} fotograma(s)", n));
    }

    /** Aplana: junta todas las capas visibles en la capa actual, solo en los fotogramas elegidos. */
    public void flattenSelected() {
        List<Integer> srcs = new ArrayList<>();
        for (int li = 0; li < ed.frame().layers.size(); li++) if (li != ed.li && ed.frame().layers.get(li).visible) srcs.add(li);
        if (srcs.isEmpty()) { ed.toast("No hay otras capas visibles que juntar"); return; }
        Layer d = ed.layer();
        int n = mergeInFrames(ed.selFrames(), ed.li, srcs);
        if (n > 0) {
            ed.toast(nanoimagen.i18n.I18n.f("Capas unidas en {0} fotograma(s)", n));
            if (d.opacity != 255 || d.blend != 0) ed.toast("Ojo: la capa de destino tiene opacidad o mezcla y puede verse distinto");
        }
    }

    // ---------- interpolación de movimiento ----------

    /** Caja {x0, y0, x1, y1} (coordenadas del marco) de lo que hay dibujado en la celda, o null si está vacía. */
    int[] contentBox(Layer l, int li) {
        nanoimagen.model.Project p = ed.proj;
        int empty = li == 0 ? p.bg : 0;
        int x0 = Integer.MAX_VALUE, y0 = x0, x1 = Integer.MIN_VALUE, y1 = x1;
        for (int i = 0; i < l.px.length; i++) {
            int c = l.px[i];
            if (c == empty || (c >>> 24) == 0) continue;
            int x = i % p.ww - p.fx, y = i / p.ww - p.fy;
            x0 = Math.min(x0, x); x1 = Math.max(x1, x);
            y0 = Math.min(y0, y); y1 = Math.max(y1, y);
        }
        return x1 < x0 ? null : new int[]{x0, y0, x1, y1};
    }

    /**
     * Si el fotograma final ya tiene la imagen colocada en otro sitio, devuelve cuánto se ha movido {dx, dy}
     * respecto a la del fotograma inicial; si no, null.
     */
    public int[] detectOffset(int fi0, int fi1, int li) {
        if (fi1 >= ed.proj.frames.size() || fi0 == fi1) return null;
        Layer a = ed.proj.frames.get(fi0).layers.get(li), b = ed.proj.frames.get(fi1).layers.get(li);
        if (a.px == b.px) return null;
        int[] ba = contentBox(a, li), bb = contentBox(b, li);
        if (ba == null || bb == null) return null;
        return new int[]{bb[0] - ba[0], bb[1] - ba[1]};
    }

    /** Copia del array desplazada (dx, dy); lo que no se cubre queda con {@code fill}. */
    private static int[] shifted(int[] src, int ww, int wh, int dx, int dy, int fill) {
        int[] out = new int[ww * wh];
        if (fill != 0) java.util.Arrays.fill(out, fill);
        int x0 = Math.max(0, dx), x1 = Math.min(ww, ww + dx);
        if (x1 <= x0) return out;
        for (int y = Math.max(0, dy); y < Math.min(wh, wh + dy); y++) System.arraycopy(src, (y - dy) * ww + x0 - dx, out, y * ww + x0, x1 - x0);
        return out;
    }

    /**
     * Rellena los fotogramas entre {@code fi0} y {@code fi1} moviendo la imagen de la capa {@code li} poco a poco hasta
     * (dx, dy). Son fotogramas reales (después se pueden retocar a mano). Los píxeles se mueven en pasos enteros y se
     * copian tal cual: no salen colores ni transparencias nuevas. Si faltan fotogramas, se crean. Con
     * {@code placeEnd}, el fotograma final también recibe la imagen ya movida. Devuelve false si no había nada que mover.
     */
    public boolean interpolate(int li, int fi0, int fi1, int dx, int dy, boolean placeEnd) {
        if (fi1 <= fi0) return false;
        nanoimagen.model.Project p0 = ed.proj;
        Layer start0 = p0.frames.get(fi0).layers.get(li);
        int[] box = contentBox(start0, li);
        if (box == null) { ed.toast("La celda de partida está vacía"); return false; }
        final History.Struct a = ed.history.capture();
        while (p0.frames.size() <= fi1) {
            p0.frames.add(p0.blankLike(p0.frames.get(p0.frames.size() - 1)));
            ed.tags.frameInserted(p0.frames.size() - 1);
        }
        // sitio de sobra para que nada de lo movido se pierda
        if (!ed.growTo(Math.min(box[0], box[0] + dx), Math.min(box[1], box[1] + dy), Math.max(box[2], box[2] + dx), Math.max(box[3], box[3] + dy))) {
            ed.toast("No cabe: el movimiento se sale del límite de tamaño");
            ed.history.restore(a);
            return false;
        }
        nanoimagen.model.Project p = ed.proj;
        Layer start = p.frames.get(fi0).layers.get(li);
        int fill = li == 0 ? p.bg : 0;
        final List<Layer> ls = new ArrayList<>();
        final List<int[]> olds = new ArrayList<>(), news = new ArrayList<>();
        int last = placeEnd ? fi1 : fi1 - 1;
        for (int k = fi0 + 1; k <= last; k++) {
            double t = (k - fi0) / (double) (fi1 - fi0);
            Layer target = p.frames.get(k).layers.get(li);
            ls.add(target);
            olds.add(target.px);
            news.add(shifted(start.px, p.ww, p.wh, (int) Math.round(dx * t), (int) Math.round(dy * t), fill));
            target.px = news.get(news.size() - 1);
        }
        final History.Struct b = ed.history.capture();
        ed.history.push(new History.Entry(
                () -> { ed.history.restore(a); for (int i = 0; i < ls.size(); i++) ls.get(i).px = olds.get(i); },
                () -> { ed.history.restore(b); for (int i = 0; i < ls.size(); i++) ls.get(i).px = news.get(i); }));
        ed.touch();
        ed.toast(nanoimagen.i18n.I18n.f("Interpolados {0} fotogramas", Math.max(0, last - fi0)));
        return true;
    }
}
