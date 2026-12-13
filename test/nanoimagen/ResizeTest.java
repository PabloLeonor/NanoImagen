package nanoimagen;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/** Ventana redimensionable y F11: comprueba tamaños, escala entera, centrado y vuelta a ventana. */
public class ResizeTest {
    static int ok = 0, bad = 0;
    static void check(String n, boolean c) { System.out.println((c ? "OK   " : "FAIL ") + n); if (c) ok++; else bad++; }
    static void wait(int ms) throws Exception { Thread.sleep(ms); }

    public static void main(String[] a) throws Exception {
        App.main(new String[0]);
        wait(2500);
        javax.swing.JFrame f = App.frame;
        var fit = App.fit;
        fit.setFill(false);   // primero el modo de escala entera
        wait(300);
        check("la ventana es redimensionable", f.isResizable());
        Rectangle before = f.getBounds();
        Component stage = f.getContentPane().getComponent(0);
        Component panel = ((Container) stage).getComponent(0);
        check("el panel mide 1280x800 a escala 1", panel.getWidth() == 1280 && panel.getHeight() == 800);

        SwingUtilities.invokeAndWait(() -> f.setSize(1380, 880));
        wait(600);
        check("al agrandar sin llegar a 2x se mantiene 1280x800", panel.getWidth() == 1280 && panel.getHeight() == 800);
        check("el panel queda centrado en el escenario", Math.abs((stage.getWidth() - panel.getWidth()) / 2 - panel.getX()) <= 1);

        // modo AJUSTAR: la interfaz llena la ventana con la misma proporción
        SwingUtilities.invokeAndWait(() -> fit.setFill(true));
        wait(600);
        int sw = stage.getWidth(), sh = stage.getHeight();
        check("AJUSTAR: el panel crece por encima de 1280", panel.getWidth() > 1280 && panel.getHeight() > 800);
        check("AJUSTAR: cabe en la ventana", panel.getWidth() <= sw && panel.getHeight() <= sh);
        check("AJUSTAR: llena el ancho o el alto", sw - panel.getWidth() <= 2 || sh - panel.getHeight() <= 2);
        check("AJUSTAR: mantiene la proporción 16:10", Math.abs(panel.getWidth() * 10 - panel.getHeight() * 16) <= 16);
        // el ratón sigue acertando con la interfaz ampliada: clic en "Crear" del diálogo inicial (framebuffer 734,520)
        java.awt.Point o = panel.getLocationOnScreen();
        Robot rb = new Robot();
        rb.mouseMove(o.x + (int) (734.0 * panel.getWidth() / 1280), o.y + (int) (520.0 * panel.getHeight() / 800));
        wait(200); rb.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK); wait(80);
        rb.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK); wait(600);
        check("AJUSTAR: el clic con la interfaz ampliada acierta (se cierra el diálogo)", App.ui.modals.isEmpty());
        BufferedImage fillShot = new Robot().createScreenCapture(new Rectangle(0, 0, 1400, 900));
        ImageIO.write(fillShot, "png", new java.io.File("/tmp/shots/ajustar.png"));
        SwingUtilities.invokeAndWait(() -> fit.setFill(false));
        wait(600);
        check("ENTERA: vuelve a 1280x800", panel.getWidth() == 1280 && panel.getHeight() == 800);

        SwingUtilities.invokeAndWait(fit::toggleFullscreen);
        wait(1200);
        check("F11 entra en pantalla completa", fit.isFullscreen() && f.isUndecorated());
        check("ocupa toda la pantalla", f.getWidth() == 1400 && f.getHeight() == 900);
        BufferedImage shot = new Robot().createScreenCapture(new Rectangle(0, 0, 1400, 900));
        ImageIO.write(shot, "png", new java.io.File("/tmp/shots/fullscreen.png"));

        SwingUtilities.invokeAndWait(fit::toggleFullscreen);
        wait(1200);
        check("F11 otra vez vuelve a ventana", !fit.isFullscreen() && !f.isUndecorated());
        check("recupera su tamaño", f.getWidth() == 1380 && f.getHeight() == 880);

        SwingUtilities.invokeAndWait(() -> f.setSize(600, 400));
        wait(600);
        check("no baja del tamaño mínimo", f.getWidth() >= 1280);
        // aunque el sistema deje la ventana más pequeña que el mínimo (pasa en Windows), el panel no se aplasta
        SwingUtilities.invokeAndWait(() -> { f.setMinimumSize(new Dimension(0, 0)); f.setSize(500, 300); });
        wait(600);
        check("con la ventana diminuta el panel no se encoge (sigue 1280x800)", panel.getWidth() == 1280 && panel.getHeight() == 800);
        fit.setFill(true);   // deja el modo por defecto
        System.out.println(bad == 0 ? "RESIZE OK" : "RESIZE FALLOS " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
