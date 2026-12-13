package nanoimagen.app;

import nanoimagen.editor.Editor;
import nanoimagen.gfx.Gfx;
import nanoimagen.ui.UI;

/** Hilo "nano-render": unas 60 veces por segundo avanza el editor y, si algo cambió, redibuja la interfaz. */
public final class RenderLoop {
    private static final long FRAME_NANOS = 16_000_000L;

    private final Editor ed;
    private final UI ui;
    private final Gfx gfx;
    private long lastBlink;

    public RenderLoop(Editor ed, UI ui, Gfx gfx) {
        this.ed = ed;
        this.ui = ui;
        this.gfx = gfx;
    }

    public void start() {
        Thread t = new Thread(this::run, "nano-render");
        t.setDaemon(true);
        t.start();
    }

    private void run() {
        while (true) {
            long t0 = System.nanoTime();
            try {
                boolean draw;
                synchronized (ed.lock) {
                    ed.tick();
                    blinkIfDialogOpen();
                    draw = ed.needRedraw;
                    if (draw) {
                        ed.needRedraw = false;
                        ui.draw(gfx);
                    }
                }
                if (draw) gfx.flush();
            } catch (RuntimeException ex) {
                ex.printStackTrace();
            }
            long left = FRAME_NANOS - (System.nanoTime() - t0);
            if (left > 0) {
                try {
                    Thread.sleep(left / 1_000_000L, (int) (left % 1_000_000L));
                } catch (InterruptedException ignored) {
                    return;
                }
            }
        }
    }

    /** Con un diálogo abierto hay que redibujar para que parpadee el cursor de las cajas de texto. */
    private void blinkIfDialogOpen() {
        long q = System.currentTimeMillis() / 250;
        if (!ui.modals.isEmpty() && q != lastBlink) {
            lastBlink = q;
            ed.need();
        }
    }
}
