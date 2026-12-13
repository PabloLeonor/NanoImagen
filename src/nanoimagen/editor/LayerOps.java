package nanoimagen.editor;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

import nanoimagen.i18n.I18n;
import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Pix;

/** Operaciones con capas (todas con deshacer). */
public final class LayerOps {
    private final Editor ed;

    public LayerOps(Editor ed) { this.ed = ed; }

    /** Las capas son las mismas en todos los fotogramas: cada operación se aplica a todos. */
    private List<FrameData> frames() { return ed.proj.frames; }

    public void add() {
        ed.history.structural(() -> {
            int n = ed.frame().layers.size() + 1;
            for (FrameData f : frames()) f.layers.add(ed.li + 1, new Layer("Capa " + n, ed.proj, 0));
            ed.li++;
        });
    }

    public void duplicate() {
        ed.history.structural(() -> {
            // las celdas enlazadas de la capa original siguen enlazadas en la copia
            IdentityHashMap<int[], int[]> shared = new IdentityHashMap<>();
            for (FrameData f : frames()) {
                Layer c = f.layers.get(ed.li).copy();
                int[] prev = shared.putIfAbsent(f.layers.get(ed.li).px, c.px);
                if (prev != null) c.px = prev;
                c.name += I18n.t(" copia");
                f.layers.add(ed.li + 1, c);
            }
            ed.li++;
        });
    }

    public void delete() {
        if (ed.frame().layers.size() <= 1) { ed.toast("Tiene que quedar al menos una capa"); return; }
        ed.history.structural(() -> {
            for (FrameData f : frames()) f.layers.remove(ed.li);
            ed.li = Math.min(ed.li, ed.frame().layers.size() - 1);
        });
    }

    public void move(int dir) {
        int j = ed.li + dir;
        if (j < 0 || j >= ed.frame().layers.size()) return;
        ed.history.structural(() -> {
            for (FrameData f : frames()) f.layers.add(j, f.layers.remove(ed.li));
            ed.li = j;
        });
    }

    /** Funde la capa actual con la de debajo (en todos los fotogramas). */
    public void mergeDown() {
        if (ed.li == 0) { ed.toast("No hay capa debajo"); return; }
        final History.Struct a = ed.history.capture();
        final List<Layer> belows = new ArrayList<>();
        final List<int[]> olds = new ArrayList<>(), news = new ArrayList<>();
        for (FrameData f : frames()) {
            Layer top = f.layers.get(ed.li), below = f.layers.get(ed.li - 1);
            int[] np = below.px.clone();
            if (top.visible && top.px.length == np.length) for (int i = 0; i < np.length; i++) np[i] = Pix.over(np[i], top.px[i]);
            belows.add(below);
            olds.add(below.px);
            news.add(np);
            below.px = np;
            f.layers.remove(ed.li);
        }
        ed.li--;
        final History.Struct b = ed.history.capture();
        ed.history.push(new History.Entry(
                () -> { ed.history.restore(a); for (int i = 0; i < belows.size(); i++) belows.get(i).px = olds.get(i); },
                () -> { ed.history.restore(b); for (int i = 0; i < belows.size(); i++) belows.get(i).px = news.get(i); }));
    }

    public void select(int i) {
        ed.li = Math.max(0, Math.min(i, ed.frame().layers.size() - 1));
        ed.need();
    }

    public void toggleVisible(int i) {
        boolean v = !ed.frame().layers.get(i).visible;
        for (FrameData f : frames()) f.layers.get(i).visible = v;
        ed.dirty = true;
        ed.touch();
    }

    /** Cambia nombre, opacidad y modo de mezcla de una capa (en todos los fotogramas, con deshacer). */
    public void setProps(Layer l, String name, int opacity, int blend) {
        final int idx = ed.frame().layers.indexOf(l);
        if (idx < 0) return;
        final String n0 = l.name, n1 = name == null || name.trim().isEmpty() ? l.name : name.trim();
        final int o0 = l.opacity, b0 = l.blend;
        if (n0.equals(n1) && o0 == opacity && b0 == blend) return;
        Runnable redo = () -> { for (FrameData f : frames()) { Layer x = f.layers.get(idx); x.name = n1; x.opacity = opacity; x.blend = blend; } ed.touch(); };
        redo.run();
        ed.history.push(new History.Entry(() -> { for (FrameData f : frames()) { Layer x = f.layers.get(idx); x.name = n0; x.opacity = o0; x.blend = b0; } ed.touch(); }, redo));
        ed.dirty = true;
    }
}
