package nanoimagen.app;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.JFrame;
import javax.swing.JPanel;

/**
 * Ventana redimensionable y pantalla completa.
 *
 * La interfaz mide w x h píxeles (1280x800) y se dibuja en un framebuffer de ese tamaño, que se muestra centrado
 * (con franjas oscuras si la proporción no coincide) y se recalcula al redimensionar la ventana o con F11. Dos modos (F10):
 *  - AJUSTAR (por defecto): la interfaz crece hasta llenar la ventana, con cualquier escala (vecino más cercano, sin suavizar;
 *    con escalas no enteras algún píxel sale un poco más ancho que otro).
 *  - ENTERA: solo 1x, 2x, 3x... de píxeles reales; siempre nítido, pero con más franjas.
 * El modo se recuerda en ~/.nanoimagen/scale.txt. Con -Dnano.zoom=2 se fuerza una escala entera al arrancar.
 */
public final class ScreenFit {
    private final JFrame frame;
    private final Component panel;
    private final JPanel stage;
    private final int w, h;
    private boolean full;
    private Rectangle windowedBounds;
    /** true = la interfaz llena la ventana (cualquier escala); false = solo escalas enteras. */
    private boolean fill = loadMode();

    public ScreenFit(JFrame frame, Component panel, int w, int h) {
        this.frame = frame;
        this.panel = panel;
        this.w = w;
        this.h = h;
        // Escenario propio: centra el panel y, si la ventana es menor, lo ancla arriba a la izquierda y lo recorta
        // (GridBagLayout lo aplastaba por debajo de su tamaño, rompiendo el dibujo y el ratón).
        this.stage = new JPanel(null) {
            @Override public void doLayout() {
                Dimension d = panel.getPreferredSize();
                panel.setBounds(Math.max(0, (getWidth() - d.width) / 2), Math.max(0, (getHeight() - d.height) / 2), d.width, d.height);
            }
            @Override public Dimension getPreferredSize() { return panel.getPreferredSize(); }
        };
        stage.setBackground(new Color(0x1B1B20));
    }

    private double systemScale() {
        GraphicsConfiguration gc = frame.getGraphicsConfiguration();
        return gc == null ? 1.0 : gc.getDefaultTransform().getScaleX();
    }

    /** Mayor escala que cabe en availW x availH (unidades lógicas de la ventana): entera o, en modo AJUSTAR, cualquiera (mínimo 1). */
    private double fitScale(double availW, double availH) {
        double s = systemScale();
        double k = Math.min(availW * s / w, availH * s / h);
        return Math.max(1.0, fill ? k : Math.floor(k));
    }

    /** Tamaño del panel para la escala k; se redondea hacia abajo para no pasarse del espacio disponible. */
    private Dimension sizeFor(double k) {
        double s = systemScale();
        return new Dimension((int) Math.floor(w * k / s + 1e-6), (int) Math.floor(h * k / s + 1e-6));
    }

    /** Escala con la que se está mostrando ahora, en píxeles reales por píxel de interfaz. */
    public double scale() {
        return panel.getWidth() * systemScale() / w;
    }

    public boolean isFill() { return fill; }

    /** Cambia entre AJUSTAR (llenar la ventana) y ENTERA (solo escalas enteras) y lo recuerda. */
    public void setFill(boolean fill) {
        this.fill = fill;
        saveMode(fill);
        refit();
    }

    public void toggleMode() { setFill(!fill); }

    private static java.io.File modeFile() {
        return new java.io.File(System.getProperty("user.home"), ".nanoimagen" + java.io.File.separator + "scale.txt");
    }

    private static boolean loadMode() {
        try {
            java.io.File f = modeFile();
            if (f.isFile()) return !"int".equals(new String(java.nio.file.Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8).trim());
        } catch (Exception ignored) { /* se queda el valor por defecto */ }
        return true;
    }

    private static void saveMode(boolean fill) {
        try {
            java.io.File f = modeFile();
            f.getParentFile().mkdirs();
            java.nio.file.Files.write(f.toPath(), (fill ? "fill" : "int").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception ignored) { /* no pasa nada si no se puede guardar */ }
    }

    public boolean isFullscreen() { return full; }

    /** Mete el framebuffer en un escenario centrado, ajusta la ventana a la pantalla y reacciona a los cambios de tamaño. */
    public void install() {
        // tamaño inicial: la mayor escala entera que quepa en la zona útil de la pantalla
        GraphicsConfiguration gc = frame.getGraphicsConfiguration();
        Rectangle b = gc.getBounds();
        Insets sc = Toolkit.getDefaultToolkit().getScreenInsets(gc);   // barra de tareas, etc.
        Insets in = frame.getInsets();                                 // título y bordes
        boolean keep = fill;
        fill = false;   // el tamaño inicial de la ventana es siempre una escala entera
        double k = fitScale(b.width - sc.left - sc.right - in.left - in.right, b.height - sc.top - sc.bottom - in.top - in.bottom);
        fill = keep;
        String z = System.getProperty("nano.zoom");
        if (z != null) {
            try { k = Math.max(1, Integer.parseInt(z.trim())); fill = false; } catch (NumberFormatException ignored) { /* se queda la automática */ }
        }
        Dimension want = sizeFor(k);
        boolean same = want.width == panel.getWidth() && want.height == panel.getHeight();

        JFrame f = frame;
        f.getContentPane().remove(panel);
        setPanelSize(want);
        stage.add(panel);
        f.getContentPane().add(stage, BorderLayout.CENTER);
        stage.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { refit(); }
        });
        if (same) {
            f.getContentPane().revalidate();                           // misma ventana que antes: no hace falta moverla
        } else {
            f.pack();
            f.setLocationRelativeTo(null);
        }
        Dimension min = sizeFor(1);
        Insets in2 = f.getInsets();
        f.setMinimumSize(new Dimension(min.width + in2.left + in2.right, min.height + in2.top + in2.bottom));
    }

    /** Fija el tamaño del panel como mínimo, preferido y máximo: si la ventana queda más pequeña, se recorta, no se aplasta. */
    private void setPanelSize(Dimension d) {
        panel.setPreferredSize(d);
        panel.setMinimumSize(d);
        panel.setMaximumSize(d);
    }

    /** Recalcula la escala para el espacio que hay ahora (llamado al redimensionar la ventana). */
    private void refit() {
        double k = fitScale(stage.getWidth(), stage.getHeight());
        Dimension d = sizeFor(k);
        if (!d.equals(panel.getPreferredSize())) {
            setPanelSize(d);
            stage.revalidate();
            stage.repaint();
        }
    }

    /** Alterna entre ventana y pantalla completa (sin bordes, ocupando toda la pantalla). */
    public void toggleFullscreen() {
        GraphicsConfiguration gc = frame.getGraphicsConfiguration();
        if (!full) {
            windowedBounds = frame.getBounds();
            Rectangle b = gc.getBounds();
            frame.dispose();
            frame.setUndecorated(true);
            frame.setBounds(b);
            frame.setVisible(true);
            full = true;
        } else {
            frame.dispose();
            frame.setUndecorated(false);
            frame.setBounds(windowedBounds);
            frame.setVisible(true);
            full = false;
        }
        panel.requestFocusInWindow();
        stage.revalidate();
        stage.repaint();
        refit();
    }
}
