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
 * La interfaz mide w x h píxeles (1280x800) y se dibuja en un framebuffer de ese tamaño. Para que salga nítida, el
 * framebuffer se muestra siempre a una escala ENTERA k (1x, 2x, 3x...) de píxeles reales, centrado y con franjas
 * oscuras alrededor si sobra sitio. Con el escalado de Windows (125 %, 150 %...) un estiramiento no entero daría píxeles
 * desiguales y borrosos, así que se elige la mayor k que quepa y se compensa el escalado del sistema.
 * Al cambiar el tamaño de la ventana (o pasar a pantalla completa con F11) se recalcula k.
 * Con -Dnano.zoom=2 se fuerza la escala al arrancar.
 */
public final class ScreenFit {
    private final JFrame frame;
    private final Component panel;
    private final JPanel stage;
    private final int w, h;
    private boolean full;
    private Rectangle windowedBounds;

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

    /** Mayor escala entera que cabe en availW x availH (en unidades lógicas de la ventana). */
    private int fitScale(double availW, double availH) {
        double s = systemScale();
        return (int) Math.max(1, Math.floor(Math.min(availW * s / w, availH * s / h)));
    }

    private Dimension sizeFor(int k) {
        double s = systemScale();
        return new Dimension((int) Math.round(w * k / s), (int) Math.round(h * k / s));
    }

    /** Escala entera con la que se está mostrando ahora (1 si no se puede saber). */
    public int scale() {
        double s = systemScale();
        return Math.max(1, (int) Math.round(panel.getWidth() * s / w));
    }

    public boolean isFullscreen() { return full; }

    /** Mete el framebuffer en un escenario centrado, ajusta la ventana a la pantalla y reacciona a los cambios de tamaño. */
    public void install() {
        // tamaño inicial: la mayor escala entera que quepa en la zona útil de la pantalla
        GraphicsConfiguration gc = frame.getGraphicsConfiguration();
        Rectangle b = gc.getBounds();
        Insets sc = Toolkit.getDefaultToolkit().getScreenInsets(gc);   // barra de tareas, etc.
        Insets in = frame.getInsets();                                 // título y bordes
        int k = fitScale(b.width - sc.left - sc.right - in.left - in.right, b.height - sc.top - sc.bottom - in.top - in.bottom);
        String z = System.getProperty("nano.zoom");
        if (z != null) {
            try { k = Math.max(1, Integer.parseInt(z.trim())); } catch (NumberFormatException ignored) { /* se queda la automática */ }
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
        int k = fitScale(stage.getWidth(), stage.getHeight());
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
