package nanoimagen;

import java.awt.*;
import java.io.File;
import javax.imageio.ImageIO;

import nanoimagen.editor.Editor;
import nanoimagen.model.Project;
import nanoimagen.ui.Layout;

/** Capturas de la línea de tiempo y de lo que sale del marco, para revisar a ojo. */
public class FrameShots {
    static Robot rb; static Point org;
    static void sleep(int ms) { try { Thread.sleep(ms); } catch (Exception e) {} }
    static void shot(String out, String n) throws Exception {
        sleep(400);
        ImageIO.write(rb.createScreenCapture(new Rectangle(org.x, org.y, Layout.W, Layout.H)), "png", new File(out, n + ".png"));
    }
    static void click(int sx, int sy) throws Exception {
        rb.mouseMove(org.x + sx, org.y + sy); sleep(100);
        rb.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK); sleep(60);
        rb.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK); sleep(150);
    }
    static void put(Editor ed, int x, int y, int c) {
        int i = ed.proj.widx(x, y);
        if (i < 0) { ed.growTo(x, y, x, y); i = ed.proj.widx(x, y); }
        ed.layer().px[i] = c;
    }
    static void box(Editor ed, int x0, int y0, int w, int h, int c) {
        for (int y = y0; y < y0 + h; y++) for (int x = x0; x < x0 + w; x++) put(ed, x, y, c);
    }

    public static void main(String[] a) throws Exception {
        String lang = a.length > 1 ? a[1] : "es";
        System.setProperty("nano.lang", lang);
        String out = a[0];
        rb = new Robot();
        new Thread(() -> { try { App.main(new String[0]); } catch (Exception e) { e.printStackTrace(); } }).start();
        sleep(2500);
        org = App.frame.getContentPane().getLocationOnScreen();
        Editor ed = App.ed;
        synchronized (ed.lock) {
            while (!App.ui.modals.isEmpty()) App.ui.modals.close(App.ui.modals.top());
            ed.install(Project.ofBlocks(2, 2, 0), null);
            // capa 1 (abajo): un suelo que dura todos los fotogramas; capa 2: un personajillo
            ed.layers.select(0);
            box(ed, 0, 26, 32, 6, 0xFF3A7D44);
            ed.layers.add();
            box(ed, 3, 12, 8, 8, 0xFFD94F4F);
            box(ed, 5, 14, 2, 2, 0xFFFFFFFF);
            ed.painter.changed();
            ed.frames.select(0);
            ed.layers.select(0);
            for (int i = 0; i < 10; i++) ed.cels.extend();      // el suelo dura 11 fotogramas
            ed.frames.select(0);
            ed.layers.select(1);
            ed.need();
        }
        shot(out, "fr_1_linea_de_tiempo_" + lang);
        // etiqueta flotante: ratón quieto sobre la herramienta "Mover selección" (columna 1, fila 5 de la rejilla)
        rb.mouseMove(org.x + 23, org.y + 162); sleep(200);
        rb.mouseMove(org.x + 24, org.y + 162); sleep(900);
        shot(out, "tip_" + lang);
        rb.mouseMove(org.x + 640, org.y + 540); sleep(200);
        if (!lang.equals("es")) { System.exit(0); }
        synchronized (ed.lock) { App.ui.modals.push(new nanoimagen.ui.dialogs.InterpDlg()); ed.need(); }
        shot(out, "fr_5_dialogo_interpolar");
        synchronized (ed.lock) { while (!App.ui.modals.isEmpty()) App.ui.modals.close(App.ui.modals.top()); ed.need(); }
        synchronized (ed.lock) {
            ed.cels.interpolate(1, 0, 10, 38, -6, true);          // se sale del marco por la derecha
            ed.frames.select(5);
            ed.layers.select(1);
        }
        shot(out, "fr_2_interpolado_f6");
        synchronized (ed.lock) { ed.frames.select(10); }
        shot(out, "fr_3_final_fuera_del_marco");
        synchronized (ed.lock) { ed.view.zoomAt(Layout.CV_X + Layout.CV_W / 2, Layout.CV_Y + Layout.CV_H / 2, 6); ed.view.pan(-120, 0); ed.need(); }
        shot(out, "fr_4_zoom_fuera");
        if (lang.equals("es")) {
            synchronized (ed.lock) {
                ed.install(Project.ofBlocks(2, 2, 0), null);
                ed.frames.add(); ed.frames.add(); ed.frames.add();
                ed.layers.add(); ed.layers.add();
                int[] cols = {0xFFD94F4F, 0xFF4F7FD9, 0xFF4FB86A};
                for (int fi = 0; fi < 4; fi++) {
                    ed.frames.select(fi);
                    for (int li = 0; li < 3; li++) { ed.layers.select(li); box(ed, 4 + li * 7 + fi, 6 + li * 5, 6, 5, cols[li]); }
                }
                ed.frames.select(1); ed.layers.select(1);
                ed.shiftHeld = false; ed.ctrlHeld = false; ed.clickFrame(1);
                ed.shiftHeld = true; ed.clickFrame(2); ed.shiftHeld = false;
                ed.need();
            }
            shot(out, "fr_6_seleccion_fotogramas");
            synchronized (ed.lock) { ed.cels.flattenSelected(); ed.need(); }
            shot(out, "fr_7_fusionado_en_fotogramas");
        }
        if (lang.equals("es")) {
            synchronized (ed.lock) {
                ed.install(Project.ofBlocks(2, 2, 0), null);
                box(ed, 8, 16, 6, 8, 0xFF4F7FD9);
                box(ed, 9, 10, 4, 6, 0xFFE8C39E);
                box(ed, 10, 12, 1, 1, 0xFF000000);
                box(ed, 14, 17, 7, 2, 0xFFD94F4F);
                ed.painter.changed();
                ed.selection.selectRect(14, 17, 20, 18, 0);
                ed.tool = nanoimagen.editor.Tool.MOVE;
                ed.view.zoomAt(Layout.CV_X + Layout.CV_W / 2, Layout.CV_Y + Layout.CV_H / 2, 13);
                ed.need();
            }
            int z = ed.view.zoom, ox = ed.view.ox, oy = ed.view.oy;
            click(ox + 17 * z + z / 2, oy + 17 * z + z / 2);          // clic sobre la selección: modo girar
            shot(out, "rot_1_modo_girar");
            // escalar: arrastrar el tirador derecho de la caja (clic izquierdo)
            int bx = ox + 21 * z, by = oy + (int) (18 * z);
            rb.mouseMove(org.x + bx, org.y + by); sleep(100);
            rb.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
            for (int k = 1; k <= 6; k++) { rb.mouseMove(org.x + bx + k * z, org.y + by); sleep(40); }
            shot(out, "rot_2_escalando");
            rb.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
            sleep(200);
            // girar: clic derecho y arrastrar
            rb.mouseMove(org.x + ox + (int) (30 * z), org.y + oy + 18 * z); sleep(100);
            rb.mousePress(java.awt.event.InputEvent.BUTTON3_DOWN_MASK);
            for (int k = 1; k <= 10; k++) {
                double ang = Math.toRadians(-4.0 * k);
                rb.mouseMove(org.x + ox + (int) ((20.5 + 9.5 * Math.cos(ang)) * z), org.y + oy + (int) ((18 + 9.5 * Math.sin(ang)) * z));
                sleep(40);
            }
            shot(out, "rot_2_girando");
            rb.mouseRelease(java.awt.event.InputEvent.BUTTON3_DOWN_MASK);
            sleep(200);
            shot(out, "rot_3_girado");
        }
        System.exit(0);
    }
}
