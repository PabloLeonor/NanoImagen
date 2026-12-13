package nanoimagen.ui;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import nanoimagen.editor.Editor;
import nanoimagen.editor.Pointer;
import nanoimagen.i18n.I18n;
import nanoimagen.gfx.Gfx;

import static nanoimagen.ui.Layout.*;
import static nanoimagen.ui.Widgets.c;

/**
 * Interfaz en modo inmediato: cada fotograma se dibuja entero (cada panel en su clase) y los botones se registran
 * como zonas pulsables. Esta clase reparte el ratón y el teclado: al diálogo de arriba si hay alguno, si no a los
 * botones y, por último, al lienzo.
 */
public final class UI {
    private final Editor ed;
    /** Diálogos abiertos. */
    public final ModalStack modals;
    private final Widgets widgets;
    private final CanvasPanel canvas;
    private final TopBar top;
    private final ToolPanel tools;
    private final RightPanel right;
    private final TimelinePanel frames;
    private final StatusBar status;

    private boolean captured;
    private List<Kit.Hit> modalHits = new ArrayList<>();

    public UI(Editor ed) {
        this.ed = ed;
        modals = new ModalStack(ed);
        widgets = new Widgets(ed, modals);
        canvas = new CanvasPanel(ed, widgets);
        top = new TopBar(ed, widgets);
        tools = new ToolPanel(ed, widgets);
        right = new RightPanel(ed, widgets);
        frames = new TimelinePanel(ed, widgets);
        status = new StatusBar(ed, widgets);
    }

    /** Copia de las zonas pulsables del último dibujado (para pruebas automáticas). */
    public synchronized List<Hit> hitsSnapshot() { return new ArrayList<>(widgets.hits); }

    private static boolean inCanvas(int x, int y) { return x >= CV_X && y >= CV_Y && x < CV_X + CV_W && y < CV_Y + CV_H; }

    // ---------- entrada (se llama con el cerrojo del editor tomado) ----------

    public void press(int x, int y, int btn, int clicks, boolean shift, boolean ctrl) {
        ed.mx = x;
        ed.my = y;
        ed.need();
        if (!modals.isEmpty()) { modals.top().press(ed, modalHits, x, y, btn, clicks); captured = true; return; }
        ed.shiftHeld = shift;
        ed.ctrlHeld = ctrl;
        List<Hit> hits = widgets.hits;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.contains(x, y)) {
                captured = true;
                if (btn == 3) { if (h.right != null) h.right.run(); }
                else if (btn == 1) {
                    if (clicks >= 2 && h.dbl != null) h.dbl.run();
                    else if (h.left != null) h.left.run();
                }
                return;
            }
        }
        captured = false;
        if (inCanvas(x, y)) ed.pointer.press(x, y, btn, shift, ctrl);
    }

    public void drag(int x, int y, boolean shift) {
        if (!modals.isEmpty()) { ed.mx = x; ed.my = y; modals.top().drag(x, y); ed.need(); return; }
        if (captured) { ed.mx = x; ed.my = y; ed.need(); return; }
        ed.pointer.drag(x, y, shift);
    }

    public void release(int x, int y, int btn) {
        if (!modals.isEmpty()) { modals.top().release(); captured = false; return; }
        if (!captured) ed.pointer.release(x, y, btn);
        captured = false;
    }

    public void move(int x, int y) { ed.pointer.move(x, y); }

    public void wheel(int x, int y, int rot) {
        if (!modals.isEmpty()) return;
        if (inCanvas(x, y)) ed.pointer.wheel(x, y, rot);
        else if (TimelinePanel.inside(x, y)) frames.wheel(rot);
    }

    public boolean key(KeyEvent e) {
        if (!modals.isEmpty()) {
            if (e.getID() == KeyEvent.KEY_TYPED) modals.top().typed(e.getKeyChar());
            else modals.top().key(ed, e.getKeyCode());
            ed.need();
            return true;
        }
        return e.getID() == KeyEvent.KEY_PRESSED && ed.keys.handle(e);
    }

    // ---------- dibujo ----------

    public void draw(Gfx g) {
        widgets.begin();
        g.begin(c(Theme.BG));
        canvas.draw(g);
        g.noClip();
        top.draw(g);
        tools.draw(g);
        right.draw(g);
        frames.draw(g);
        status.draw(g);
        drawTooltip(g);
        drawModals(g);
    }

    // ---------- etiqueta flotante (tooltip) ----------

    private String tipKey = "";
    private int tipX = -1, tipY = -1;
    private long tipSince;

    /** Etiqueta junto al ratón con el nombre de lo que hay debajo; sale tras un momento quieto sobre un botón. */
    private void drawTooltip(Gfx g) {
        String t = widgets.tip;
        if (t == null || t.isEmpty() || t.startsWith("@") || !modals.isEmpty() || ed.pointer.drag != Pointer.NONE) { tipKey = ""; return; }
        long now = System.currentTimeMillis();
        if (!t.equals(tipKey) || ed.mx != tipX || ed.my != tipY) { tipKey = t; tipX = ed.mx; tipY = ed.my; tipSince = now; }
        if (now - tipSince < 350) { ed.need(); return; }
        int maxW = 300;
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : I18n.t(t).split(" ")) {
            String cand = cur.length() == 0 ? word : cur + " " + word;
            if (g.rawWidth(cand) <= maxW) { cur = new StringBuilder(cand); continue; }
            if (cur.length() > 0) { lines.add(cur.toString()); cur = new StringBuilder(); }
            for (char ch : word.toCharArray()) {                      // palabra larga o sin espacios (chino, japonés)
                if (g.rawWidth(cur.toString() + ch) > maxW && cur.length() > 0) { lines.add(cur.toString()); cur = new StringBuilder(); }
                cur.append(ch);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        int w = 0;
        for (String l : lines) w = Math.max(w, g.rawWidth(l));
        int lh = 17, bw = w + 14, bh = lines.size() * lh + 8;
        int x = Math.min(ed.mx + 14, W - bw - 4), y = ed.my + 22;
        if (y + bh > H - 4) y = ed.my - bh - 8;
        x = Math.max(4, x);
        g.fillRect(x, y, bw, bh, 0xF2202028);
        g.rect(x, y, bw, bh, 0xFF8A8AA0);
        for (int i = 0; i < lines.size(); i++) g.rawText(x + 7, y + 5 + i * lh, lines.get(i), 0xFFFFFFFF);
    }

    private void drawModals(Gfx g) {
        modalHits = new ArrayList<>();
        for (int i = 0; i < modals.size(); i++) {
            Dlg d = modals.get(i);
            g.fillRect(0, 0, W, H, 0x99000000);
            Kit k = new Kit(g, d, ed.mx, ed.my);
            d.draw(k);
            if (i == modals.size() - 1) modalHits = k.hits;
        }
    }
}
