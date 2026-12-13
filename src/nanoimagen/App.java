package nanoimagen;

import java.io.File;

import javax.swing.JFrame;
import javax.swing.UIManager;

import nanoimagen.app.AppActions;
import nanoimagen.app.AppContext;
import nanoimagen.app.InputHook;
import nanoimagen.app.RenderLoop;
import nanoimagen.editor.Editor;
import nanoimagen.gfx.Gfx;
import nanoimagen.model.Project;
import nanoimagen.ui.Layout;
import nanoimagen.plugin.PluginManager;
import nanoimagen.ui.Theme;
import nanoimagen.ui.UI;
import nanoimagen.ui.dialogs.NewDlg;

/**
 * Nano imagen: editor de imágenes 2D por bloques de 16x16 hecho con EasyScreenEngine.
 *
 * Aquí solo se conecta todo. Hilos: el de dibujo ("nano-render", {@link RenderLoop}) pinta la interfaz; el de
 * eventos (EDT, {@link InputHook}) recibe el ratón y el teclado y abre los diálogos; el de E/S ("nano-io") lee y
 * escribe archivos. El estado compartido se protege con {@code ed.lock}.
 */
public final class App {
    private App() {}

    public static final String TITLE = "Nano imagen";

    // Accesos para las pruebas automáticas.
    public static JFrame frame;
    public static Editor ed;
    public static UI ui;
    public static Gfx gfx;
    public static nanoimagen.app.ScreenFit fit;

    public static void main(String[] args) throws Exception {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // solo afecta a los avisos JOptionPane y al selector de archivos
        }
        nanoimagen.i18n.I18n.set(nanoimagen.i18n.I18n.detect());
        nanoimagen.i18n.SwingLocale.apply(nanoimagen.i18n.I18n.lang());
        Theme.cur.load();
        ed = new Editor(Project.ofBlocks(2, 2, 0), Layout.CV_X, Layout.CV_Y, Layout.CV_W, Layout.CV_H);
        EasyScreenEngine engine = new EasyScreenEngine();
        // "scalable + pixelPerfect": el motor reparte el framebuffer por la ventana con bloques sólidos (vecino más cercano);
        // ScreenFit lo muestra siempre a una escala entera (1x, 2x...), centrado; la ventana se puede redimensionar y F11 pone pantalla completa.
        engine.drawScreen(Layout.W, Layout.H, TITLE, Theme.get(Theme.BG), true, true);
        gfx = new Gfx(engine, Layout.W, Layout.H);
        ui = new UI(ed);

        AppContext cx = new AppContext(ed, ui, gfx);
        File userPlugins = new File(System.getProperty("user.home"), ".nanoimagen/plugins");
        userPlugins.mkdirs(); // para que se vea dónde dejar los plugins
        PluginManager plugins = new PluginManager(ed, new File("plugins"), userPlugins);
        synchronized (ed.lock) { plugins.reload(); }
        AppActions actions = new AppActions(cx, plugins);
        ed.commands = actions;

        // Al abrir el editor pregunta el número de bloques (diálogo propio, dentro del motor).
        synchronized (ed.lock) {
            ui.modals.push(new NewDlg(true, s -> ed.install(Project.ofBlocks(s.bw, s.bh, s.bg), null), null));
        }
        new InputHook(cx, actions.files).install(TITLE);
        frame = cx.frame;
        fit = cx.fit;
        new RenderLoop(ed, ui, gfx).start();
    }
}
