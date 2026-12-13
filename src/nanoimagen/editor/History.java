package nanoimagen.editor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Project;

/** Deshacer y rehacer. Cada paso es un par de acciones (deshacer, rehacer). */
public final class History {

    public static final class Entry {
        public final Runnable undo, redo;

        public Entry(Runnable undo, Runnable redo) {
            this.undo = undo;
            this.redo = redo;
        }
    }

    /** Copia de los píxeles de una capa con su disposición (el mundo puede haber crecido desde entonces). */
    public static final class Snap {
        public final int[] px;
        final int ww, wh, fx, fy;

        public Snap(Layer l) {
            px = l.px.clone();
            ww = l.ww;
            wh = l.wh;
            fx = l.fx;
            fy = l.fy;
        }

        public boolean sameAs(Layer l) {
            return ww == l.ww && wh == l.wh && fx == l.fx && fy == l.fy && Arrays.equals(px, l.px);
        }

        /** Deja los píxeles de la capa como estaban (en el mismo array, para no romper las celdas enlazadas). */
        public void restore(Layer l) {
            if (ww == l.ww && wh == l.wh && fx == l.fx && fy == l.fy && px.length == l.px.length) {
                System.arraycopy(px, 0, l.px, 0, px.length);
            } else {
                Arrays.fill(l.px, 0);
                Layer.blit(px, ww, wh, fx, fy, l.px, l.ww, l.wh, l.fx, l.fy);
            }
        }
    }

    /** Captura de estructura: qué fotogramas y capas hay (las mismas instancias, sin copiar píxeles). */
    public static final class Struct {
        public final List<FrameData> frames;
        public final List<List<Layer>> layers = new ArrayList<>();
        public final List<Project.Tag> tags = new ArrayList<>();
        public final int fi, li;

        public Struct(Project p, int fi, int li) {
            for (Project.Tag t : p.tags) tags.add(new Project.Tag(t.name, t.from, t.to));
            frames = new ArrayList<>(p.frames);
            for (FrameData f : p.frames) layers.add(new ArrayList<>(f.layers));
            this.fi = fi;
            this.li = li;
        }
    }

    private static final int LIMIT = 100;

    private final Editor ed;
    private final ArrayDeque<Entry> undoSt = new ArrayDeque<>(), redoSt = new ArrayDeque<>();

    // pintado en curso
    private Layer paintLayer;
    private Snap before;
    private boolean[] selBefore;

    public History(Editor ed) { this.ed = ed; }

    public void clear() {
        undoSt.clear();
        redoSt.clear();
    }

    public void push(Entry e) {
        undoSt.push(e);
        if (undoSt.size() > LIMIT) undoSt.removeLast();
        redoSt.clear();
        ed.dirty = true;
        ed.touch();
    }

    public void undo() {
        if (undoSt.isEmpty()) { ed.toast("Nada que deshacer"); return; }
        Entry e = undoSt.pop();
        e.undo.run();
        redoSt.push(e);
        afterHistory();
    }

    public void redo() {
        if (redoSt.isEmpty()) { ed.toast("Nada que rehacer"); return; }
        Entry e = redoSt.pop();
        e.redo.run();
        undoSt.push(e);
        afterHistory();
    }

    private void afterHistory() {
        ed.dirty = true;
        ed.fi = Math.max(0, Math.min(ed.fi, ed.proj.frames.size() - 1));
        ed.li = Math.max(0, Math.min(ed.li, ed.frame().layers.size() - 1));
        if (ed.sel != null && ed.sel.length != ed.proj.w * ed.proj.h) ed.sel = null;
        ed.touch();
    }

    // ---------- cambios de estructura (capas, fotogramas, etiquetas) ----------

    public Struct capture() { return new Struct(ed.proj, ed.fi, ed.li); }

    public void restore(Struct s) {
        Project p = ed.proj;
        p.frames.clear();
        p.frames.addAll(s.frames);
        for (int i = 0; i < s.frames.size(); i++) {
            FrameData f = s.frames.get(i);
            f.layers.clear();
            f.layers.addAll(s.layers.get(i));
        }
        p.fitAll();
        p.tags.clear();
        for (Project.Tag t : s.tags) p.tags.add(new Project.Tag(t.name, t.from, t.to));
        ed.fi = s.fi;
        ed.li = s.li;
        ed.sel = null;
    }

    /** Ejecuta un cambio de estructura y lo apunta para poder deshacerlo. */
    public void structural(Runnable op) {
        Struct a = capture();
        op.run();
        Struct b = capture();
        push(new Entry(() -> restore(a), () -> restore(b)));
    }

    // ---------- pintado ----------

    public void beginPaint() {
        paintLayer = ed.layer();
        before = new Snap(paintLayer);
        selBefore = ed.sel;
    }

    /** Cierra una operación de pintado y la apunta (con la selección, si la operación la cambió). */
    public void endPaint() {
        if (paintLayer == null) return;
        final Layer layer = paintLayer;
        ed.indexing.snap(layer);
        final Snap b = before, a = new Snap(layer);
        final boolean[] sb = selBefore, sa = ed.sel;
        final boolean selChanged = sb != sa;
        paintLayer = null;
        before = null;
        if (b.sameAs(layer)) return;
        push(new Entry(() -> { b.restore(layer); if (selChanged) ed.sel = sb; },
                () -> { a.restore(layer); if (selChanged) ed.sel = sa; }));
    }
}
