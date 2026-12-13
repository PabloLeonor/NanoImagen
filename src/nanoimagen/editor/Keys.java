package nanoimagen.editor;

import java.awt.event.KeyEvent;

/** Atajos de teclado del editor. */
public final class Keys {
    private final Editor ed;

    public Keys(Editor ed) { this.ed = ed; }

    /** @return true si la tecla se ha usado. */
    public boolean handle(KeyEvent e) {
        boolean ctrl = e.isControlDown() || e.isMetaDown(), shift = e.isShiftDown();
        int k = e.getKeyCode();
        AppCommands app = ed.commands;
        if (ctrl) {
            switch (k) {
                case KeyEvent.VK_Z: if (shift) ed.history.redo(); else ed.history.undo(); return true;
                case KeyEvent.VK_Y: ed.history.redo(); return true;
                case KeyEvent.VK_S: if (app != null) app.save(shift); return true;
                case KeyEvent.VK_O: if (app != null) app.open(); return true;
                case KeyEvent.VK_N: if (app != null) app.newDrawing(); return true;
                case KeyEvent.VK_E: if (app != null) app.export(); return true;
                case KeyEvent.VK_A: ed.selection.selectAll(); return true;
                case KeyEvent.VK_D: ed.selection.deselect(); return true;
                case KeyEvent.VK_C: ed.clipboard.copy(); return true;
                case KeyEvent.VK_X: ed.clipboard.cut(); return true;
                case KeyEvent.VK_V: ed.clipboard.paste(); return true;
                default: return false;
            }
        }
        switch (k) {
            case KeyEvent.VK_DELETE: case KeyEvent.VK_BACK_SPACE: ed.selection.clear(); return true;
            case KeyEvent.VK_ESCAPE: ed.selection.deselect(); return true;
            case KeyEvent.VK_SPACE: ed.frames.togglePlay(); return true;
            case KeyEvent.VK_PLUS: case KeyEvent.VK_ADD: case KeyEvent.VK_EQUALS: ed.view.zoomCenter(1); return true;
            case KeyEvent.VK_MINUS: case KeyEvent.VK_SUBTRACT: ed.view.zoomCenter(-1); return true;
            case KeyEvent.VK_OPEN_BRACKET: ed.size = Math.max(1, ed.size - 1); ed.need(); return true;
            case KeyEvent.VK_CLOSE_BRACKET: ed.size = Math.min(16, ed.size + 1); ed.need(); return true;
            case KeyEvent.VK_LEFT: ed.view.pan(32, 0); return true;
            case KeyEvent.VK_RIGHT: ed.view.pan(-32, 0); return true;
            case KeyEvent.VK_UP: ed.view.pan(0, 32); return true;
            case KeyEvent.VK_DOWN: ed.view.pan(0, -32); return true;
            default: break;
        }
        for (Tool t : Tool.values()) {
            if (t.key != 0 && k == t.key) { ed.tool = t; ed.need(); return true; }
        }
        return false;
    }
}
