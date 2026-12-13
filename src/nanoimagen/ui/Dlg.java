package nanoimagen.ui;

import java.awt.event.KeyEvent;

import nanoimagen.editor.Editor;
import nanoimagen.gfx.Gfx;

/** Diálogo modal dibujado dentro del motor. Se apila en {@link ModalStack}; el de arriba recibe todo el ratón y teclado. */
public abstract class Dlg {
    public final String title;
    public final int w, h;
    /** Caja de texto con el foco, o null. */
    public Kit.TextField focus;
    /** Editor y pila a los que pertenece (los pone {@link ModalStack#push}). */
    public Editor ed;
    public ModalStack stack;
    /** Posición de la caja en pantalla (se calcula al dibujar). */
    public int bx, by;
    private Kit.Drag dragging;

    public Dlg(String title, int w, int h) {
        this.title = title;
        this.w = w;
        this.h = h;
    }

    /** Dibuja el contenido. (x, y) es la esquina superior izquierda del área útil (bajo el título). */
    public abstract void body(Kit k, int x, int y);

    /** Intro / botón Aceptar. */
    public void ok(Editor ed) { close(); }

    /** Esc / botón Cancelar. */
    public void cancel(Editor ed) { close(); }

    /** Cierra este diálogo. */
    public final void close() { stack.close(this); }

    /** Abre otro diálogo encima de este. */
    public final void push(Dlg d) { stack.push(d); }

    /** Se llama al cerrar por cualquier vía (para guardar cosas, p. ej. el tema). */
    public void closed() {}

    public final void draw(Kit k) {
        Gfx g = k.g;
        bx = (g.W - w) / 2;
        by = (g.H - h) / 2;
        g.fillRect(bx - 1, by - 1, w + 2, h + 2, Kit.c(Theme.BORDER));
        g.fillRect(bx, by, w, h, Kit.c(Theme.PANEL));
        g.fillRect(bx, by, w, 28, Kit.c(Theme.BTN));
        g.hline(bx, by + 28, w, Kit.c(Theme.BORDER));
        g.text(bx + 12, by + 7, title, Kit.c(Theme.TEXT));
        body(k, bx + 14, by + 42);
    }

    // ---------- entrada ----------

    public final boolean press(Editor ed, java.util.List<Kit.Hit> hits, int x, int y, int btn, int clicks) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Kit.Hit hit = hits.get(i);
            if (x >= hit.x && y >= hit.y && x < hit.x + hit.w && y < hit.y + hit.h) {
                if (btn == 1) {
                    if (hit.drag != null) dragging = hit.drag;
                    if (clicks >= 2 && hit.dbl != null) hit.dbl.run();
                    else if (hit.left != null) hit.left.run();
                } else if (btn == 3 && hit.right != null) hit.right.run();
                return true;
            }
        }
        // clic fuera de cualquier control: quita el foco del texto
        focus = null;
        return true;
    }

    public final void drag(int x, int y) {
        if (dragging != null) dragging.at(x, y);
    }

    public final void release() { dragging = null; }

    public final void key(Editor ed, int vk) {
        if (vk == KeyEvent.VK_ESCAPE) { cancel(ed); return; }
        if (vk == KeyEvent.VK_ENTER) { ok(ed); return; }
        if (focus != null) {
            focus.key(vk);
            onText(focus);
        }
    }

    public final void typed(char ch) {
        if (focus != null) {
            focus.type(ch);
            onText(focus);
        }
    }

    /** Se llama cuando cambia el texto de la caja con el foco. */
    public void onText(Kit.TextField tf) {}
}
