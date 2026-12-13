package nanoimagen.plugin;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import nanoimagen.editor.Editor;
import nanoimagen.editor.History;
import nanoimagen.model.Layer;

/**
 * Agrupa todo lo que un plugin pinta en una sola operación para deshacer, aunque toque varias capas o fotogramas:
 * antes de cambiar una capa por primera vez se guarda una copia, y al terminar se apunta un paso con todas.
 */
final class PixelEdit {
    private final Editor ed;
    private final Map<Layer, History.Snap> before = new IdentityHashMap<>();

    PixelEdit(Editor ed) { this.ed = ed; }

    /** Avisa de que se va a cambiar esta capa (guarda su estado original la primera vez). */
    void touch(Layer l) { before.computeIfAbsent(l, History.Snap::new); }

    /** Cierra la operación: si algo cambió, queda como un solo paso de deshacer. */
    void commit() {
        if (before.isEmpty()) return;
        for (Layer l : before.keySet()) ed.indexing.snap(l);
        final List<Layer> layers = new ArrayList<>();
        final List<History.Snap> olds = new ArrayList<>(), news = new ArrayList<>();
        for (Map.Entry<Layer, History.Snap> e : before.entrySet()) {
            if (e.getValue().sameAs(e.getKey())) continue;
            layers.add(e.getKey());
            olds.add(e.getValue());
            news.add(new History.Snap(e.getKey()));
        }
        before.clear();
        if (layers.isEmpty()) return;
        ed.history.push(new History.Entry(() -> apply(layers, olds), () -> apply(layers, news)));
        ed.touch();
    }

    private static void apply(List<Layer> layers, List<History.Snap> data) {
        for (int i = 0; i < layers.size(); i++) data.get(i).restore(layers.get(i));
    }
}
