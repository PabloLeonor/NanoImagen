package nanoimagen;

import java.util.HashSet;
import java.util.Set;

import nanoimagen.editor.Editor;
import nanoimagen.editor.Tool;
import nanoimagen.model.Project;

/** Selección: clic sobre ella = modo modificar, punto de giro arrastrable y giro sin inventar píxeles. */
public class RotTest {
    static int fails = 0;
    static void check(boolean c, String m) { System.out.println((c ? "OK   " : "FAIL ") + m); if (!c) fails++; }
    static Editor ed;
    static int BTN = 1;

    static void fresh() {
        ed = new Editor(Project.ofBlocks(2, 2, 0), 0, 0, 800, 600);
        ed.view.zoom = 8; ed.view.ox = 0; ed.view.oy = 0; ed.size = 1; ed.tool = Tool.PENCIL;
    }
    static int px(int x, int y) { int i = ed.proj.widx(x, y); return i < 0 ? 0 : ed.layer().px[i]; }
    static void put(int x, int y, int c) { int i = ed.proj.widx(x, y); ed.layer().px[i] = c; }
    static int count() { int n = 0; for (int c : ed.layer().px) if ((c >>> 24) != 0) n++; return n; }
    /** Pantalla = 8 por píxel; las posiciones se dan en píxeles de imagen (centro del píxel). */
    static int S(int v) { return v * 8 + 4; }
    static void click(int x, int y) { ed.pointer.press(S(x), S(y), 1, false, false); ed.pointer.release(S(x), S(y), 1); }
    static void dragTo(int x0, int y0, int x1, int y1, boolean shift) { dragScreen(S(x0), S(y0), S(x1), S(y1), shift); }
    static void dragScreen(int x0, int y0, int x1, int y1, boolean shift) {
        ed.pointer.press(x0, y0, BTN, false, false);
        int n = 8;
        for (int k = 1; k <= n; k++) ed.pointer.drag(x0 + (x1 - x0) * k / n, y0 + (y1 - y0) * k / n, shift);
        ed.pointer.release(x1, y1, BTN);
    }
    /** Un sprite de colores distintos (y uno semitransparente) en un rectángulo 6x4 y la selección encima. */
    static void sprite() {
        fresh();
        int k = 0;
        for (int y = 10; y < 14; y++) for (int x = 10; x < 16; x++) put(x, y, 0xFF000000 | (0x20 + 7 * k++) << 16 | (0x90 - 3 * k) << 8 | 0x40 + k);
        put(11, 11, 0x80FF0000);
        ed.selection.selectRect(10, 10, 15, 13, 0);
        ed.tool = Tool.MOVE;
    }
    static Set<Integer> colors() { Set<Integer> s = new HashSet<>(); for (int c : ed.layer().px) if ((c >>> 24) != 0) s.add(c); return s; }

    public static void main(String[] a) {
        System.out.println("== modo modificar con el ratón");
        sprite();
        click(12, 11);
        check(ed.modMode, "un clic sobre la selección pasa a modo modificar");
        check(ed.pivX == 13.0 && ed.pivY == 12.0, "el punto de giro empieza en el centro de la selección");
        click(11, 12);
        check(!ed.modMode, "otro clic sobre la selección vuelve a mover");
        check(count() == 24, "los clics no tocan los píxeles");
        // mover sigue funcionando
        dragTo(12, 11, 22, 21, false);
        check(px(20, 20) != 0 && px(10, 10) == 0, "arrastrar sigue moviendo la selección");
        ed.history.undo();
        check(px(10, 10) != 0, "Ctrl+Z deshace el movimiento");
        check(!ed.modMode, "mover no activa el modo modificar");

        System.out.println("== mover el punto de giro");
        sprite();
        click(12, 11);
        int[] before = ed.layer().px.clone();
        dragScreen(104, 96, 320, 240, false);
        check(ed.pivX == 40.0 && ed.pivY == 30.0, "arrastrar el punto lo mueve (a cualquier sitio de la imagen)");
        check(java.util.Arrays.equals(before, ed.layer().px), "mover el punto no toca la imagen");
        dragScreen(320, 240, 104, 96, false);

        System.out.println("== girar 90 grados: exacto");
        sprite();
        click(12, 11);
        Set<Integer> orig = colors();
        int c10 = px(10, 10), c15 = px(15, 10), c1013 = px(10, 13);
        BTN = 3; dragScreen(104 + 56, 96, 104, 96 + 56, false); BTN = 1;   // de la derecha del punto de giro a debajo: 90° en sentido horario
        check(count() == 24, "sigue habiendo 24 píxeles (nada creado ni perdido)");
        check(colors().equals(orig), "exactamente los mismos colores, con su alfa");
        // esquina sup. izq. (10,10) con centro (13,12) -> 90° horario: va a la esquina sup. der. de la caja girada (4x6)
        check(px(14, 9) == c10 && px(14, 14) == c15 && px(11, 9) == c1013, "las esquinas van exactamente donde toca");
        ed.history.undo();
        check(px(10, 10) == c10 && px(15, 10) == c15 && px(10, 13) == c1013 && count() == 24, "Ctrl+Z deshace el giro entero");

        System.out.println("== girar un ángulo cualquiera: sin colores nuevos");
        sprite();
        click(12, 11);
        orig = colors();
        for (int deg : new int[]{15, 30, 45, 60, 110, 200, 333}) {
            sprite(); click(12, 11);
            ed.selection.lift();
            ed.selection.rotateTo(Math.toRadians(deg), ed.pivX, ed.pivY);
            ed.selection.dropRotate();
            check(colors().size() <= orig.size() && orig.containsAll(colors()), deg + "°: todos los colores existían ya (con su alfa)");
            boolean noMid = true;
            for (int c : colors()) noMid &= (c >>> 24) == 255 || c == 0x80FF0000;
            check(noMid && count() >= 14 && count() <= 36, deg + "°: sin alfas nuevos y con área parecida (" + count() + " píxeles)");
        }

        System.out.println("== girar alrededor de otro punto");
        sprite();
        click(12, 11);
        dragScreen(104, 96, 80, 80, false);                 // punto de giro en la esquina (10,10)
        check(ed.pivX == 10.0 && ed.pivY == 10.0, "punto de giro en la esquina");
        int cc = px(15, 13);
        ed.selection.lift();
        ed.selection.rotateTo(Math.PI, ed.pivX, ed.pivY);
        ed.selection.dropRotate();
        check(px(4, 6) == cc, "180° alrededor de la esquina: lo que estaba en (15,13) acaba en (4,6)");
        check(ed.sel != null && ed.sel[ed.proj.widx(4, 6)], "la selección acompaña al giro");
        check(count() == 24, "sin píxeles de más ni de menos");

        System.out.println("== escalar con los tiradores");
        sprite();
        click(12, 11);
        orig = colors();
        int[] bx = ed.selection.box();
        check(bx[0] == 10 && bx[1] == 10 && bx[2] == 16 && bx[3] == 14, "la caja de la selección es 6x4");
        int cA = px(10, 10), cB = px(15, 13);
        dragScreen(16 * 8, 12 * 8, 22 * 8, 12 * 8, false);            // tirador derecho: el doble de ancho
        bx = ed.selection.box();
        check(bx[0] == 10 && bx[2] == 22 && bx[3] == 14, "el tirador derecho duplica el ancho (caja " + bx[0] + ".." + bx[2] + ")");
        check(count() == 48 && px(10, 10) == cA && px(11, 10) == cA && px(20, 13) == cB && px(21, 13) == cB, "escalado x2 exacto: cada píxel pasa a ser 2 iguales");
        check(colors().equals(orig), "sin colores ni alfas nuevos");
        ed.history.undo();
        check(count() == 24 && px(11, 10) != cA, "Ctrl+Z deshace el escalado");
        dragScreen(16 * 8, 12 * 8, 4 * 8, 12 * 8, false);             // pasar del lado opuesto: voltea
        check(count() == 24 && px(9, 10) == cA && px(4, 13) == cB, "arrastrar más allá del lado opuesto voltea");
        ed.history.undo();
        dragScreen(16 * 8, 12 * 8, 13 * 8, 12 * 8, false);            // reducir a la mitad
        check(count() >= 10 && count() <= 14 && orig.containsAll(colors()), "reducido a la mitad: " + count() + " píxeles, colores ya existentes");
        ed.history.undo();
        dragScreen(16 * 8, 14 * 8, 22 * 8, 15 * 8, true);            // esquina con Mayús: proporcional (x2)
        bx = ed.selection.box();
        check(bx[2] - bx[0] == 12 && bx[3] - bx[1] == 8 && count() == 96, "esquina + Mayús escala proporcional (12x8)");
        ed.history.undo();
        dragScreen(16 * 8, 14 * 8, 22 * 8, 15 * 8, false);           // esquina sin Mayús: libre
        bx = ed.selection.box();
        check(bx[2] - bx[0] == 12 && bx[3] - bx[1] == 5, "esquina sin Mayús: cada eje por separado");
        ed.history.undo();
        // mover en modo modificar: el punto de giro acompaña
        dragTo(11, 12, 19, 22, false);
        check(ed.modMode && ed.pivX == 21.0 && ed.pivY == 22.0 && px(18, 20) != 0, "mover en modo modificar: el punto de giro va con la selección");
        ed.history.undo();
        // clic derecho sin arrastrar no hace nada
        sprite(); click(12, 11);
        int[] snap = ed.layer().px.clone();
        ed.pointer.press(S(30), S(30), 3, false, false); ed.pointer.release(S(30), S(30), 3);
        check(java.util.Arrays.equals(snap, ed.layer().px) && ed.modMode, "clic derecho sin arrastrar no cambia nada");

        System.out.println("== Mayús = pasos de 15 grados");
        sprite();
        click(12, 11);
        ed.pointer.press(104 + 56, 96, 3, false, false);
        ed.pointer.drag(104 + 56, 96 + 20, true);
        ed.pointer.drag(104 + 50, 96 + 30, true);
        double deg = Math.toDegrees(ed.rotAngle);
        ed.pointer.release(104 + 50, 96 + 30, 3);
        check(Math.abs(deg / 15 - Math.rint(deg / 15)) < 1e-6 && Math.abs(deg) > 1, "con Mayús el ángulo va de 15 en 15 (" + Math.round(deg) + "°)");

        System.out.println("== fuera del límite: el espacio crece");
        sprite();
        click(12, 11);
        dragScreen(104, 96, 248, 248, false);                 // punto de giro lejos
        int w0 = ed.proj.ww;
        ed.selection.lift();
        ed.selection.rotateTo(Math.PI / 2, ed.pivX, ed.pivY);
        ed.selection.dropRotate();
        check(count() == 24, "al girar fuera del marco no se pierde nada");

        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
        if (fails > 0) System.exit(1);
    }
}
