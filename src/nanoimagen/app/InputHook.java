package nanoimagen.app;

import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import nanoimagen.EasyScreenEngine;
import nanoimagen.ui.Layout;
import nanoimagen.ui.UI;

/**
 * Entrada: EasyScreenEngine no expone el ratón ni el teclado, así que se engancha a su ventana de Swing y
 * reenvía los eventos a la interfaz (siempre con el cerrojo del editor tomado).
 */
public final class InputHook {
    private final AppContext cx;
    private final FileActions files;

    public InputHook(AppContext cx, FileActions files) {
        this.cx = cx;
        this.files = files;
    }

    /** Del píxel de la ventana al del framebuffer (distintos cuando la ventana se ajusta a la pantalla). */
    private static int fx(Component panel, int x) { return panel.getWidth() <= 0 ? x : (int) Math.floor(x * (double) Layout.W / panel.getWidth()); }

    private static int fy(Component panel, int y) { return panel.getHeight() <= 0 ? y : (int) Math.floor(y * (double) Layout.H / panel.getHeight()); }

    public void install(String title) {
        for (java.awt.Frame f : java.awt.Frame.getFrames()) {
            if (f instanceof JFrame && title.equals(f.getTitle())) cx.frame = (JFrame) f;
        }
        JFrame frame = cx.frame;
        Object lock = cx.ed.lock;
        UI ui = cx.ui;
        Component panel = frame.getContentPane().getComponent(0);
        ScreenFit fit = new ScreenFit(frame, panel, Layout.W, Layout.H);
        fit.install();
        cx.fit = fit;
        panel.setFocusable(true);
        panel.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                panel.requestFocusInWindow(); // el teclado vuelve al lienzo tras cualquier clic o diálogo
                synchronized (lock) {
                    ui.press(fx(panel, e.getX()), fy(panel, e.getY()), e.getButton(), e.getClickCount(), e.isShiftDown(), e.isControlDown() || e.isMetaDown());
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                synchronized (lock) { ui.release(fx(panel, e.getX()), fy(panel, e.getY()), e.getButton()); }
            }
        });
        panel.addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                synchronized (lock) { ui.drag(fx(panel, e.getX()), fy(panel, e.getY()), e.isShiftDown()); }
            }
            @Override public void mouseMoved(MouseEvent e) {
                synchronized (lock) { ui.move(fx(panel, e.getX()), fy(panel, e.getY())); }
            }
        });
        panel.addMouseWheelListener(e -> {
            synchronized (lock) { ui.wheel(fx(panel, e.getX()), fy(panel, e.getY()), e.getWheelRotation()); }
        });

        // Teclado: global, pero solo cuando la ventana del editor es la activa (no los diálogos).
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if ((e.getID() != KeyEvent.KEY_PRESSED && e.getID() != KeyEvent.KEY_TYPED) || !(e.getSource() instanceof Component)) return false;
            Component src = (Component) e.getSource();
            // el foco puede estar en la propia ventana (antes del primer clic) o en un componente dentro de ella
            java.awt.Window win = src instanceof java.awt.Window ? (java.awt.Window) src : SwingUtilities.getWindowAncestor(src);
            if (win != frame) return false;
            if (e.getID() == KeyEvent.KEY_PRESSED && e.getKeyCode() == KeyEvent.VK_F11) {   // pantalla completa
                fit.toggleFullscreen();
                return true;
            }
            if (e.getID() == KeyEvent.KEY_PRESSED && e.getKeyCode() == KeyEvent.VK_F10) {   // llenar la ventana / solo escala entera
                fit.toggleMode();
                return true;
            }
            synchronized (lock) { return ui.key(e); }
        });

        panel.requestFocusInWindow();
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                files.runAfterSave(() -> System.exit(0));
            }
        });
    }
}
