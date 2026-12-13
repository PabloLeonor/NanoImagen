package nanoimagen;

import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.File;

/** Arranca el programa y saca una captura de la pantalla entera (para revisar cómo se ve con escalado de Windows). */
public class HiDpiShot {
    public static void main(String[] a) throws Exception {
        App.main(new String[0]);
        Thread.sleep(2500);
        javax.swing.JFrame f = App.frame;
        if (f == null) f = (javax.swing.JFrame) java.awt.Frame.getFrames()[0];
        System.out.println("ventana: " + f.getBounds() + " contenido: " + f.getContentPane().getSize()
                + " escala del sistema: " + f.getGraphicsConfiguration().getDefaultTransform().getScaleX()
                + " zona útil: " + GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        if (a.length > 1) {                       // prueba del ratón: clic en "Crear" del diálogo (framebuffer 734,520) con la ventana escalada
            java.awt.Component panel = ((java.awt.Container) f.getContentPane().getComponent(0)).getComponent(0);
            java.awt.Point o = panel.getLocationOnScreen();
            Robot rb = new Robot();
            int sx = o.x + (int) (734.0 * panel.getWidth() / 1280), sy = o.y + (int) (520.0 * panel.getHeight() / 800);
            rb.mouseMove(sx, sy); Thread.sleep(200); rb.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK); Thread.sleep(80);
            rb.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK); Thread.sleep(600);
            System.out.println("diálogo cerrado tras el clic: " + App.ui.modals.isEmpty());
        }
        Rectangle r = new Rectangle(java.awt.Toolkit.getDefaultToolkit().getScreenSize());
        BufferedImage im = new Robot().createScreenCapture(r);
        javax.imageio.ImageIO.write(im, "png", new File(a[0]));
        System.exit(0);
    }
}
