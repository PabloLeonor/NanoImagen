package nanoimagen.editor;

import java.util.Iterator;

import nanoimagen.model.Project;

/** Etiquetas de animación (rangos de fotogramas con nombre). */
public final class TagOps {
    private final Editor ed;

    public TagOps(Editor ed) { this.ed = ed; }

    public void add(String name, int from, int to) {
        ed.history.structural(() -> ed.proj.tags.add(new Project.Tag(name, from, to)));
        ed.dirty = true;
    }

    public void edit(int idx, String name, int from, int to) {
        ed.history.structural(() -> {
            Project.Tag t = ed.proj.tags.get(idx);
            t.name = name;
            t.from = from;
            t.to = to;
        });
        ed.dirty = true;
    }

    public void delete(int idx) {
        ed.history.structural(() -> ed.proj.tags.remove(idx));
        if (ed.previewTag >= ed.proj.tags.size()) ed.previewTag = -1;
        ed.dirty = true;
    }

    /** Se ha insertado un fotograma en la posición {@code at}: desplaza las etiquetas. */
    public void frameInserted(int at) {
        for (Project.Tag t : ed.proj.tags) {
            if (t.from >= at) t.from++;
            if (t.to >= at) t.to++;
        }
    }

    /** Se ha borrado el fotograma {@code at}: encoge o quita las etiquetas. */
    public void frameRemoved(int at) {
        for (Iterator<Project.Tag> it = ed.proj.tags.iterator(); it.hasNext(); ) {
            Project.Tag t = it.next();
            if (t.from > at) t.from--;
            if (t.to >= at) t.to--;
            if (t.to < t.from) it.remove();
        }
        if (ed.previewTag >= ed.proj.tags.size()) ed.previewTag = -1;
    }
}
