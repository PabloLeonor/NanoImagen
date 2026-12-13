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
        check("la ventana es redimensionable", f.isResizable());
        Rectangle before = f.getBounds();
        Component stage = f.getContentPane().getComponent(0);
        Component panel = ((Container) stage).getComponent(0);
        check("el panel mide 1280x800 a escala 1", panel.getWidth() == 1280 && panel.getHeight() == 800);

        SwingUtilities.invokeAndWait(() -> f.setSize(1380, 880));
        wait(600);
        check("al agrandar sin llegar a 2x se mantiene 1280x800", panel.getWidth() == 1280 && panel.getHeight() == 800);
        check("el panel queda centrado en el escenario", Math.abs((stage.getWidth() - panel.getWidth()) / 2 - panel.getX()) <= 1);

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
        System.out.println(bad == 0 ? "RESIZE OK" : "RESIZE FALLOS " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
