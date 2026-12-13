package nanoimagen;

import java.awt.*;
import java.io.File;
import javax.imageio.ImageIO;

import nanoimagen.i18n.I18n;
import nanoimagen.i18n.Lang;
import nanoimagen.model.Project;
import nanoimagen.ui.Layout;
import nanoimagen.ui.dialogs.*;

/** Capturas de la interfaz y de algunos diálogos en cada idioma, para revisar a ojo que todo cabe. */
public class LangShots {
    static Robot rb; static Point org;
    static void sleep(int ms) { try { Thread.sleep(ms); } catch (Exception e) {} }
    static void shot(String out, String n) throws Exception {
        sleep(350);
        ImageIO.write(rb.createScreenCapture(new Rectangle(org.x, org.y, Layout.W, Layout.H)), "png", new File(out, n + ".png"));
    }

    public static void main(String[] a) throws Exception {
        String out = a[0];
        java.util.Set<String> miss = new java.util.TreeSet<>();
        I18n.missing = miss;
        rb = new Robot();
        new Thread(() -> { try { App.main(new String[0]); } catch (Exception e) { e.printStackTrace(); } }).start();
        sleep(2500);
        org = App.frame.getContentPane().getLocationOnScreen();
        synchronized (App.ed.lock) { while (!App.ui.modals.isEmpty()) App.ui.modals.close(App.ui.modals.top()); App.ed.install(Project.ofBlocks(2, 2, 0), null); }
        for (Lang l : Lang.values()) {
            miss.clear();
            synchronized (App.ed.lock) {
                I18n.set(l);
                App.ed.need();
            }
            shot(out, "lang_" + l.code + "_main");
            String[] names = {"export", "layer", "new", "ramp", "theme", "plugins"};
            for (String n : names) {
                synchronized (App.ed.lock) {
                    switch (n) {
                        case "export": App.ui.modals.push(new ExportDlg(3, 0, c -> {})); break;
                        case "layer": App.ui.modals.push(new LayerDlg(App.ed.layer())); break;
                        case "new": App.ui.modals.push(new NewDlg(false, s -> {}, null)); break;
                        case "ramp": App.ui.modals.push(new RampDlg(0xFFFF0000, 0xFF0000FF, 0)); break;
                        case "theme": App.ui.modals.push(new ThemeDlg()); break;
                        default: App.ui.modals.push(new PluginDlg(java.util.Collections.singletonList("/home/user/.nanoimagen/plugins"),
                                java.util.Collections::emptyList, () -> {})); break;
                    }
                }
                shot(out, "lang_" + l.code + "_" + n);
                synchronized (App.ed.lock) { while (!App.ui.modals.isEmpty()) App.ui.modals.close(App.ui.modals.top()); }
            }
            if (l != Lang.ES) for (String m : miss) if (m.matches("(?s).*\\p{L}{3}.*")) System.out.println("SIN TRADUCIR [" + l.code + "]: " + m);
        }
        System.exit(0);
    }
}
