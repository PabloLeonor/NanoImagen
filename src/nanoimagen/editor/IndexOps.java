package nanoimagen.editor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import nanoimagen.model.FrameData;
import nanoimagen.model.Indexing;
import nanoimagen.model.Layer;
import nanoimagen.model.Project;

/**
 * Colores indexados. Un dibujo indexado solo puede usar los colores de su paleta: los píxeles se guardan como
 * color (igual que siempre), pero todo lo que se pinta se ajusta al hueco más parecido, y cambiar un hueco de la
 * paleta cambia todos los píxeles que lo usan. Indexar no es un modo del proyecto: se puede entrar y salir.
 */
public final class IndexOps {
    private final Editor ed;

    public IndexOps(Editor ed) { this.ed = ed; }

    public boolean active() { return ed.proj.indexed(); }

    // ---------- ajuste de lo que se pinta ----------

    /** Ajusta a la paleta los píxeles de una capa (lo transparente se respeta). Sin efecto si no está indexado. */
    public void snap(Layer l) {
        if (!active()) return;
        int[] pal = ed.proj.indexPal;
        Set<Integer> known = new HashSet<>();
        for (int c : pal) known.add(c);
        java.util.Map<Integer, Integer> cache = new java.util.HashMap<>();
        for (int i = 0; i < l.px.length; i++) {
            int c = l.px[i];
            if ((c >>> 24) == 0 || known.contains(c)) continue;
            Integer r = cache.get(c);
            if (r == null) {
                r = pal[Indexing.nearest(pal, c, true)];
                cache.put(c, r);
            }
            l.px[i] = r;
        }
    }

    private void snapAll() {
        for (FrameData f : ed.proj.frames) for (Layer l : f.layers) snap(l);
    }

    private int snapColor(int c) {
        int[] pal = ed.proj.indexPal;
        return (c >>> 24) == 0 ? c : pal[Indexing.nearest(pal, c, true)];
    }

    // ---------- cambios (todos se pueden deshacer) ----------

    private static final class State {
        int[] pal, out, palette16;
        int bg, primary, secondary, slot;
        boolean locked;
        final List<Layer> layers = new ArrayList<>();
        final List<History.Snap> px = new ArrayList<>();
    }

    private State capture() {
        State s = new State();
        Project p = ed.proj;
        s.pal = p.indexPal == null ? null : p.indexPal.clone();
        s.out = p.indexOut == null ? null : p.indexOut.clone();
        s.palette16 = p.palette.clone();
        s.bg = p.bg;
        s.locked = p.paletteLocked;
        s.primary = ed.primary;
        s.secondary = ed.secondary;
        s.slot = ed.slot;
        for (FrameData f : p.frames) for (Layer l : f.layers) { s.layers.add(l); s.px.add(new History.Snap(l)); }
        return s;
    }

    private void restore(State s) {
        Project p = ed.proj;
        p.indexPal = s.pal == null ? null : s.pal.clone();
        p.indexOut = s.out == null ? null : s.out.clone();
        System.arraycopy(s.palette16, 0, p.palette, 0, p.palette.length);
        p.bg = s.bg;
        p.paletteLocked = s.locked;
        ed.primary = s.primary;
        ed.secondary = s.secondary;
        ed.slot = s.slot;
        for (int i = 0; i < s.layers.size(); i++) {
            Layer l = s.layers.get(i);
            s.px.get(i).restore(l);
        }
        ed.palPage = Math.min(ed.palPage, Math.max(0, (ed.palSize() - 1) / 16));
        ed.touch();
    }

    private void change(Runnable op) {
        State before = capture();
        op.run();
        State after = capture();
        ed.history.push(new History.Entry(() -> restore(before), () -> restore(after)));
    }

    /** Pone una paleta indexada al abrir un archivo (sin deshacer). Los píxeles ya deben usar {@code uniquify(out)}. */
    public void enter(int[] out) {
        Project p = ed.proj;
        p.indexOut = out.clone();
        p.indexPal = Indexing.uniquify(out);
        boolean hasTransparent = false;
        for (int c : p.indexPal) hasTransparent |= (c >>> 24) == 0;
        p.bg = hasTransparent ? 0 : p.indexPal[0];
        ed.slot = 0;
        ed.palPage = 0;
        ed.primary = p.indexPal[0];
        ed.secondary = p.indexPal[p.indexPal.length > 1 ? 1 : 0];
        ed.touch();
    }

    /** Reduce el dibujo a {@code n} colores y pasa a editarlo indexado. */
    public void indexProject(int n) {
        change(() -> {
            Project p = ed.proj;
            List<int[]> imgs = new ArrayList<>();
            java.util.Set<int[]> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            for (FrameData f : p.frames) for (Layer l : f.layers) if (seen.add(l.px)) imgs.add(l.px);
            int[] out = Indexing.quantize(imgs, n);
            p.indexOut = out;
            p.indexPal = Indexing.uniquify(out);
            p.paletteLocked = false;
            snapAll();
            if ((p.bg >>> 24) != 0) p.bg = snapColor(p.bg);
            ed.primary = snapColor(ed.primary);
            ed.secondary = snapColor(ed.secondary);
            ed.slot = 0;
            ed.palPage = 0;
        });
    }

    /** Vuelve a colores libres. Los colores de la paleta pasan a los 16 primeros huecos de la paleta normal. */
    public void exit() {
        change(() -> {
            Project p = ed.proj;
            for (int i = 0; i < 16 && i < p.indexPal.length; i++) p.palette[i] = p.indexPal[i];
            p.indexPal = null;
            p.indexOut = null;
            ed.slot = Math.min(ed.slot, 15);
            ed.palPage = 0;
        });
    }

    /** Cambia un hueco de la paleta indexada: todos los píxeles que lo usaban pasan al color nuevo. */
    public void setEntry(int i, int argb) {
        Project p = ed.proj;
        if (!active() || i < 0 || i >= p.indexPal.length) return;
        if (p.indexOut[i] == argb) return;
        change(() -> {
            int old = p.indexPal[i];
            int fresh = argb;
            boolean clash = true;
            while (clash) {
                clash = false;
                for (int j = 0; j < p.indexPal.length; j++) {
                    if (j != i && p.indexPal[j] == fresh) { fresh = (fresh & 0xFFFFFF00) | (((fresh & 0xFF) + 1) & 0xFF); clash = true; }
                }
            }
            p.indexOut[i] = argb;
            p.indexPal[i] = fresh;
            for (FrameData f : p.frames) {
                for (Layer l : f.layers) for (int k = 0; k < l.px.length; k++) if (l.px[k] == old) l.px[k] = fresh;
            }
            if (p.bg == old) p.bg = fresh;
            if (ed.primary == old) ed.primary = fresh;
            if (ed.secondary == old) ed.secondary = fresh;
        });
    }
}
