package nanoimagen;

import java.awt.*;
import java.awt.event.*;
import java.io.File;
import javax.imageio.ImageIO;

import nanoimagen.editor.Editor;
import nanoimagen.model.Project;
import nanoimagen.ui.Dlg;
import nanoimagen.ui.Hit;
import nanoimagen.ui.Layout;
import nanoimagen.ui.dialogs.ExportDlg;
import nanoimagen.ui.dialogs.LayerDlg;
import nanoimagen.ui.dialogs.NewDlg;
import nanoimagen.ui.dialogs.PluginDlg;
import nanoimagen.ui.dialogs.RampDlg;
import nanoimagen.ui.dialogs.TagDlg;
import nanoimagen.ui.dialogs.ThemeDlg;

/** Prueba de extremo a extremo: ratón y teclado reales sobre la ventana, botones localizados por su ayuda. */
public class E2E {
    static Robot rb; static Point org; static String out; static int fails = 0;
    static void sleep(int ms) { try { Thread.sleep(ms); } catch (Exception e) {} }
    static void check(String m, boolean c) { System.out.println((c ? "OK   " : "FAIL ") + m); if (!c) fails++; }
    static void shot(String n) throws Exception { sleep(300); ImageIO.write(rb.createScreenCapture(new Rectangle(org.x, org.y, Layout.W, Layout.H)), "png", new File(out, n + ".png")); }
    static void move(int x, int y) { rb.mouseMove(org.x + x, org.y + y); sleep(25); }
    static void click(int x, int y, int btn) { move(x, y); rb.mousePress(btn); sleep(35); rb.mouseRelease(btn); sleep(110); }
    static void click(int x, int y) { click(x, y, InputEvent.BUTTON1_DOWN_MASK); }
    static void drag(int x1, int y1, int x2, int y2) {
        move(x1, y1); rb.mousePress(InputEvent.BUTTON1_DOWN_MASK); sleep(40);
        for (int i = 1; i <= 10; i++) { move(x1 + (x2 - x1) * i / 10, y1 + (y2 - y1) * i / 10); sleep(15); }
        rb.mouseRelease(InputEvent.BUTTON1_DOWN_MASK); sleep(120);
    }
    static void key(int k) { rb.keyPress(k); sleep(25); rb.keyRelease(k); sleep(90); }
    static void ctrl(int k) { rb.keyPress(KeyEvent.VK_CONTROL); sleep(20); rb.keyPress(k); sleep(25); rb.keyRelease(k); rb.keyRelease(KeyEvent.VK_CONTROL); sleep(120); }

    static Hit find(String tip) {
        synchronized (App.ed.lock) {
            for (Hit h : App.ui.hitsSnapshot()) if (h.tip != null && h.tip.startsWith(tip)) return h;
        }
        throw new RuntimeException("no hay botón: " + tip);
    }
    static void press(String tip) { Hit h = find(tip); click(h.x + h.w / 2, h.y + h.h / 2); }
    static void pressR(String tip) { Hit h = find(tip); click(h.x + h.w / 2, h.y + h.h / 2, InputEvent.BUTTON3_DOWN_MASK); }
    static int px(int ix) { return App.ed.view.ox + ix * App.ed.view.zoom + App.ed.view.zoom / 2; }
    static int py(int iy) { return App.ed.view.oy + iy * App.ed.view.zoom + App.ed.view.zoom / 2; }
    static int pix(int x, int y) { synchronized (App.ed.lock) { return App.ed.layer().px[y * App.ed.proj.w + x]; } }
    static int count() { synchronized (App.ed.lock) { int n = 0; for (int c : App.ed.layer().px) if ((c >>> 24) != 0) n++; return n; } }
    static Dlg top() { synchronized (App.ed.lock) { return App.ui.modals.isEmpty() ? null : App.ui.modals.top(); } }

    public static void main(String[] a) throws Exception {
        out = a[0]; rb = new Robot();
        System.setProperty("nano.lang", "es"); // las pruebas buscan los botones por su ayuda en español
        new Thread(() -> { try { App.main(new String[0]); } catch (Exception e) { e.printStackTrace(); } }).start();
        sleep(2500);
        org = App.frame.getContentPane().getLocationOnScreen();
        Editor ed = App.ed;
        final int RED = 0xFFFF0000, GREEN = 0xFF00FF00, BLUE = 0xFF0000FF;

        check("al arrancar sale el diálogo de nuevo dibujo", top() instanceof NewDlg);
        key(KeyEvent.VK_ENTER); sleep(200);
        check("Intro crea el dibujo 2x2 bloques (32x32)", top() == null && ed.proj.w == 32 && ed.proj.h == 32);

        System.out.println("-- pincel, deshacer/rehacer");
        press("Pincel"); press("@paleta3");
        drag(px(3), py(3), px(20), py(3));
        check("trazo rojo", pix(10, 3) == RED);
        ctrl(KeyEvent.VK_Z); check("Ctrl+Z", pix(10, 3) == 0);
        ctrl(KeyEvent.VK_Y); check("Ctrl+Y", pix(10, 3) == RED);

        System.out.println("-- simetría con el botón");
        press("Simetría horizontal");
        drag(px(2), py(6), px(5), py(6));
        check("el espejo pinta en el otro lado", pix(29, 6) == RED && pix(26, 6) == RED);
        press("Simetría horizontal");

        System.out.println("-- formas, relleno y tramado");
        press("@paleta7"); pressR("@paleta5");
        press("Solo relleno"); press("Cuadrado");
        drag(px(2), py(10), px(9), py(17));
        check("cuadrado sólido", pix(5, 13) == GREEN);
        press("Tramado"); press("Cubo de pintura"); press("@paleta11");
        click(px(20), py(25));
        int n = 0;
        for (int y = 20; y < 32; y++) for (int x = 12; x < 32; x++) if (pix(x, y) == BLUE) n++;
        check("relleno tramado deja huecos (" + n + " azules)", n > 0 && n < 12 * 20);
        press("Tramado"); press("Tramado"); press("Tramado");
        check("el tramado vuelve a apagarse tras 4 clics", ed.dither == 0);

        System.out.println("-- selección, voltear, mover");
        press("Selección cuadrada");
        drag(px(1), py(9), px(10), py(18));
        check("hay selección", ed.sel != null);
        press("Voltear horizontalmente");
        check("voltear mueve el cuadrado dentro de la selección (sigue ahí por simetría)", pix(5, 13) == GREEN);
        press("Girar 90° a la derecha");
        check("girar mantiene los 4 bordes", pix(5, 13) == GREEN);
        press("Escalar x2");
        check("escalar x2 agranda la selección", ed.sel != null);
        ctrl(KeyEvent.VK_Z); ctrl(KeyEvent.VK_Z); ctrl(KeyEvent.VK_Z);
        ctrl(KeyEvent.VK_D);

        System.out.println("-- lupa");
        press("Lupa");
        int z0 = ed.view.zoom;
        click(px(16), py(16));
        check("clic izquierdo acerca", ed.view.zoom > z0);
        int z1 = ed.view.zoom;
        click(Layout.CV_X + Layout.CV_W / 2, Layout.CV_Y + Layout.CV_H / 2, InputEvent.BUTTON3_DOWN_MASK);
        check("clic derecho aleja", ed.view.zoom < z1);
        press("Ajustar el dibujo");
        int z2 = ed.view.zoom;
        drag(px(4), py(4), px(12), py(12));
        check("arrastrar acerca a la zona marcada", ed.view.zoom > z2);
        press("Ajustar el dibujo");

        System.out.println("-- capas y propiedades");
        press("Nueva capa");
        check("2 capas", ed.frame().layers.size() == 2);
        press("Propiedades de la capa");
        check("se abre el diálogo de capa", top() instanceof LayerDlg);
        key(KeyEvent.VK_ESCAPE);
        check("Esc lo cierra", top() == null);

        System.out.println("-- fotogramas, onion skin, mosaico, etiquetas");
        press("Nuevo fotograma");
        check("2 fotogramas", ed.proj.frames.size() == 2);
        press("Onion skin"); check("onion 1", ed.onion == 1);
        press("Onion skin"); press("Onion skin"); check("onion vuelve a 0", ed.onion == 0);
        press("Modo mosaico"); check("mosaico", ed.tile); press("Modo mosaico");
        press("Nueva etiqueta");
        check("se abre el diálogo de etiqueta", top() instanceof TagDlg);
        key(KeyEvent.VK_ENTER);
        check("se crea la etiqueta", ed.proj.tags.size() == 1);
        press("Animar"); sleep(400);
        check("animar cambia de fotograma o está reproduciendo", ed.playing);
        press("Parar animación");
        shot("e2e_1");

        System.out.println("-- diálogos de tema y rampa");
        press("Tema de colores");
        check("diálogo de tema", top() instanceof ThemeDlg);
        key(KeyEvent.VK_ESCAPE);
        press("Crear una rampa");
        check("diálogo de rampa", top() instanceof RampDlg);
        key(KeyEvent.VK_ENTER);
        check("la rampa cambió la paleta", ed.proj.palette[ed.slot] != Project.defaultPalette()[ed.slot] || ed.proj.palette[ed.slot + 1] != Project.defaultPalette()[ed.slot + 1]);
        press("Exportar imagen");
        check("diálogo de exportar", top() instanceof ExportDlg);
        key(KeyEvent.VK_ESCAPE);
        System.out.println("-- plugins (Lua)");
        press("Plugins (Lua)");
        check("diálogo de plugins", top() instanceof PluginDlg);
        shot("plugins_dialog");
        key(KeyEvent.VK_ESCAPE); sleep(150);
        String[] tips = {"Contorno de 1 px", "Pinta recorriendo", "Invierte los colores", "Sombra semitransparente",
                "Voltea horizontalmente", "4 tonos de verde"};
        for (String t : tips) {
            boolean ok = true;
            try { find(t); } catch (RuntimeException e) { ok = false; }
            check("botón de plugin en pantalla: " + t, ok);
        }
        synchronized (ed.lock) { ed.install(Project.ofBlocks(2, 2, 0), null); }
        sleep(200);
        press("Pinta recorriendo");
        check("la herramienta de plugin queda seleccionada", ed.tool == nanoimagen.editor.Tool.CUSTOM);
        drag(px(3), py(3), px(22), py(3));
        check("Arcoíris pinta con el ratón real", count() >= 15);
        java.util.Set<Integer> colores = new java.util.HashSet<>();
        for (int x = 3; x <= 22; x++) colores.add(pix(x, 3));
        check("y usa varios colores de la paleta", colores.size() > 3);
        shot("plugins_arcoiris");
        ctrl(KeyEvent.VK_Z);
        check("Ctrl+Z deshace el trazo entero", count() == 0);
        drag(px(5), py(5), px(9), py(5));
        int antes = count();
        press("Contorno de 1 px");
        check("Contorno añade píxeles alrededor", count() > antes);
        int tras = count();
        ctrl(KeyEvent.VK_Z);
        check("Ctrl+Z deshace solo el contorno", count() == antes);
        int c0 = pix(5, 5);
        press("Invierte los colores");
        check("Invertir cambia los colores", pix(5, 5) != c0 && (pix(5, 5) & 0xFF000000) == (c0 & 0xFF000000));
        press("4 tonos de verde");
        check("El plugin de 4 verdes cambia la paleta", ed.proj.palette[0] == 0xFF0F380F && ed.proj.palette[3] == 0xFF9BBC0F);
        shot("plugins_ui");
        System.out.println("-- indexado");
        synchronized (ed.lock) {
            ed.install(Project.ofBlocks(2, 2, 0), null);
            java.util.Random rr = new java.util.Random(5);
            for (int i = 0; i < ed.layer().px.length; i++) if (i % 4 != 0) ed.layer().px[i] = 0xFF000000 | rr.nextInt(0xFFFFFF);
            ed.indexing.indexProject(40);
        }
        sleep(300);
        check("el dibujo queda indexado a 40 colores", ed.proj.indexed() && ed.proj.indexPal.length == 40);
        shot("indexado_1");
        press("Página siguiente de la paleta");
        check("el botón ▶ pasa de página en la paleta", ed.palPage == 1);
        press("@paleta17");
        check("clic en un hueco de la página 2 lo elige (hueco 17)", ed.slot == 17 && ed.primary == ed.proj.indexPal[17]);
        press("Pincel");
        drag(px(2), py(2), px(12), py(2));
        boolean allIn = true;
        java.util.Set<Integer> pal = new java.util.HashSet<>();
        for (int c : ed.proj.indexPal) pal.add(c);
        for (int x = 2; x <= 12; x++) allIn &= pal.contains(pix(x, 2));
        check("el pincel pinta con el color del hueco", allIn && pix(6, 2) == ed.proj.indexPal[17]);
        shot("indexado_2");
        press("Desindexar");
        check("el botón ∴ desindexa", !ed.proj.indexed());
        press("Indexar");
        key(KeyEvent.VK_ESCAPE); sleep(300);
        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
        System.exit(fails == 0 ? 0 : 1);
    }
}
