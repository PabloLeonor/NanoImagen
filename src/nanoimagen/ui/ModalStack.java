package nanoimagen.ui;

import java.util.ArrayList;
import java.util.List;

import nanoimagen.editor.Editor;

/** Pila de diálogos abiertos; el último es el activo y recibe todo el ratón y teclado. */
public final class ModalStack {
    private final Editor ed;
    private final List<Dlg> list = new ArrayList<>();

    public ModalStack(Editor ed) { this.ed = ed; }

    public boolean isEmpty() { return list.isEmpty(); }

    public int size() { return list.size(); }

    public Dlg get(int i) { return list.get(i); }

    public Dlg top() { return list.get(list.size() - 1); }

    public void push(Dlg d) {
        d.ed = ed;
        d.stack = this;
        list.add(d);
        ed.need();
    }

    public void close(Dlg d) {
        if (list.remove(d)) d.closed();
        ed.need();
    }
}
