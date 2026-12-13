package nanoimagen.app;

import nanoimagen.i18n.I18n;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import nanoimagen.editor.Editor;
import nanoimagen.gfx.Gfx;
import nanoimagen.ui.UI;

/** Lo que comparten las acciones de la aplicación: ventana, editor, interfaz, hilo de E/S y carpeta reciente. */
public final class AppContext {
    public final Editor ed;
    public final UI ui;
    public final Gfx gfx;
    /** Ventana de la librería (se conoce cuando arranca el motor). */
    public JFrame frame;
    /** Ajuste de escala de la ventana y pantalla completa (F11). */
    public ScreenFit fit;
    public File lastDir = new File(System.getProperty("user.home"));

    /** Hilo "nano-io": lee y escribe archivos para que la ventana no se congele. */
    public final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "nano-io");
        t.setDaemon(true);
        return t;
    });

    public AppContext(Editor ed, UI ui, Gfx gfx) {
        this.ed = ed;
        this.ui = ui;
        this.gfx = gfx;
    }

    /** Ejecuta algo en el hilo de eventos (donde se abren los selectores de archivos y los avisos). */
    public void edt(Runnable r) { SwingUtilities.invokeLater(r); }

    /** Muestra un aviso breve en la barra de estado. */
    public void done(String msg) {
        synchronized (ed.lock) { ed.toast(msg); }
    }

    public void fail(String what, Exception ex) {
        edt(() -> Dialogs.error(frame, I18n.t(what) + ":\n" + I18n.tMsg(ex.getMessage())));
    }
}
