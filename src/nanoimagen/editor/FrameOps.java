package nanoimagen.editor;

import nanoimagen.model.FrameData;
import nanoimagen.model.Project;

/** Operaciones con fotogramas y reproducción de la animación. */
public final class FrameOps {
    private final Editor ed;

    public FrameOps(Editor ed) { this.ed = ed; }

    public void select(int i) {
        ed.fi = Math.max(0, Math.min(i, ed.proj.frames.size() - 1));
        ed.li = Math.max(0, Math.min(ed.li, ed.frame().layers.size() - 1));
        ed.need();
    }

    public void add() {
        ed.fsel.clear();
        ed.history.structural(() -> {
            FrameData f = ed.proj.blankLike(ed.frame());
            ed.proj.frames.add(ed.fi + 1, f);
            ed.tags.frameInserted(ed.fi + 1);
            ed.fi++;
        });
    }

    public void duplicate() {
        ed.fsel.clear();
        ed.history.structural(() -> {
            ed.proj.frames.add(ed.fi + 1, ed.frame().copy());
            ed.tags.frameInserted(ed.fi + 1);
            ed.fi++;
        });
    }

    public void delete() {
        if (ed.proj.frames.size() <= 1) { ed.toast("Tiene que quedar al menos un fotograma"); return; }
        ed.fsel.clear();
        ed.history.structural(() -> {
            ed.proj.frames.remove(ed.fi);
            ed.tags.frameRemoved(ed.fi);
            ed.fi = Math.min(ed.fi, ed.proj.frames.size() - 1);
            ed.li = Math.min(ed.li, ed.frame().layers.size() - 1);
        });
    }

    public void move(int dir) {
        int j = ed.fi + dir;
        if (j < 0 || j >= ed.proj.frames.size()) return;
        ed.fsel.clear();
        ed.history.structural(() -> {
            FrameData f = ed.proj.frames.remove(ed.fi);
            ed.proj.frames.add(j, f);
            ed.fi = j;
        });
    }

    public void changeDelay(int d) {
        ed.frame().delayMs = Math.max(20, Math.min(5000, ed.frame().delayMs + d));
        ed.dirty = true;
        ed.need();
    }

    public void togglePlay() {
        if (ed.proj.frames.size() < 2) { ed.toast("Añade más fotogramas para animar"); return; }
        ed.playing = !ed.playing;
        ed.nextFrameAt = 0;
        ed.need();
    }

    /** Pasa al siguiente fotograma de la reproducción cuando toca. Lo llama el bucle de dibujo. */
    public void tickPlayback(long now) {
        if (ed.playing && now >= ed.nextFrameAt) {
            ed.fi = (ed.fi + 1) % ed.proj.frames.size();
            ed.li = Math.min(ed.li, ed.frame().layers.size() - 1);
            ed.nextFrameAt = now + ed.frame().delayMs;
            ed.need();
        }
    }

    /** Fotograma que toca mostrar ahora en la vista previa (todos, o solo el rango de la etiqueta elegida). */
    public int previewFrame(long now) {
        Project p = ed.proj;
        int a = 0, b = p.frames.size() - 1;
        if (ed.previewTag >= 0 && ed.previewTag < p.tags.size()) {
            Project.Tag t = p.tags.get(ed.previewTag);
            a = Math.max(0, Math.min(b, t.from));
            b = Math.max(a, Math.min(b, t.to));
        }
        long total = 0;
        for (int i = a; i <= b; i++) total += p.frames.get(i).delayMs;
        long m = now % Math.max(1, total);
        for (int i = a; i <= b; i++) {
            m -= p.frames.get(i).delayMs;
            if (m < 0) return i;
        }
        return b;
    }
}
