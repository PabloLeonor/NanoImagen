package nanoimagen;

import nanoimagen.editor.Editor;
import nanoimagen.editor.Tool;
import nanoimagen.editor.Transforms;
import nanoimagen.model.Project;

public class Feat {
    static int fails = 0;
    static void check(boolean c, String m) { System.out.println((c ? "OK   " : "FAIL ") + m); if (!c) fails++; }
    static Editor ed;
    static void fresh() { ed = new Editor(Project.ofBlocks(1, 1, 0), 0, 0, 800, 600); ed.view.zoom = 1; ed.view.ox = 0; ed.view.oy = 0; ed.size = 1; ed.tool = Tool.PENCIL; }
    static int px(int x, int y) { return ed.layer().px[y * ed.proj.w + x]; }
    static void tap(int x, int y) { ed.pointer.press(x, y, 1, false, false); ed.pointer.release(x, y, 1); }
    static int count() { int n = 0; for (int c : ed.layer().px) if ((c >>> 24) != 0) n++; return n; }
    static void sel(int x0, int y0, int x1, int y1) {
        ed.tool = Tool.SEL_RECT; ed.pointer.press(x0, y0, 1, false, false); ed.pointer.drag(x1, y1, false); ed.pointer.release(x1, y1, 1);
    }

    public static void main(String[] a) {
        int R = 0xFFFF0000;
        // simetría
        fresh(); ed.primary = R; ed.symH = true; tap(2, 3);
        check(px(2, 3) == R && px(13, 3) == R && px(2, 12) == 0, "simetría H: espeja izquierda-derecha");
        fresh(); ed.primary = R; ed.symV = true; tap(2, 3);
        check(px(2, 3) == R && px(2, 12) == R && px(13, 3) == 0, "simetría V: espeja arriba-abajo");
        fresh(); ed.primary = R; ed.symH = true; ed.symV = true; tap(2, 3);
        check(count() == 4 && px(13, 12) == R, "simetría H+V: 4 puntos");
        ed.history.undo(); check(count() == 0, "deshacer quita los 4 a la vez");
        // tramado
        fresh(); ed.primary = R; ed.dither = 1; ed.tool = Tool.RECT; ed.shapeMode = 1;
        ed.pointer.press(0, 0, 1, false, false); ed.pointer.drag(15, 15, false); ed.pointer.release(15, 15, 1);
        check(count() == 128, "tramado 50%: " + count() + " de 256 píxeles");
        fresh(); ed.primary = R; ed.dither = 2; ed.tool = Tool.FILL; tap(5, 5);
        check(count() == 64, "relleno tramado 25%: " + count());
        fresh(); ed.primary = R; ed.dither = 3; ed.tool = Tool.FILL; tap(5, 5);
        check(count() == 192, "relleno tramado 75%: " + count());
        // voltear
        fresh(); ed.primary = R; tap(1, 1); sel(0, 0, 3, 3);
        ed.transforms.apply(Transforms.FLIP_H);
        check(px(2, 1) == R && px(1, 1) == 0, "voltear H de la selección");
        check(ed.sel != null && ed.sel[1 * 16 + 2], "la selección se mantiene");
        ed.history.undo(); check(px(1, 1) == R && px(2, 1) == 0, "deshacer volteo");
        fresh(); ed.primary = R; tap(0, 0); ed.transforms.apply(Transforms.FLIP_V);
        check(px(0, 15) == R && px(0, 0) == 0, "voltear V de toda la capa");
        // girar
        fresh(); ed.primary = R; tap(0, 0); ed.tool = Tool.PENCIL; tap(1, 0); sel(0, 0, 1, 1);
        ed.transforms.apply(Transforms.ROT_CW);
        check(px(1, 0) == R && px(1, 1) == R && count() == 2, "girar 90° derecha (2x2): (0,0),(1,0) -> (1,0),(1,1)");
        ed.transforms.apply(Transforms.ROT_CCW);
        check(px(0, 0) == R && px(1, 0) == R && count() == 2, "girar a la izquierda lo devuelve");
        // escalar
        fresh(); ed.primary = R; tap(4, 4); sel(4, 4, 5, 5);
        ed.transforms.apply(Transforms.SCALE_UP);
        check(count() == 4, "escalar x2: 1 -> 4 píxeles");
        ed.transforms.apply(Transforms.SCALE_DOWN);
        check(count() == 1, "escalar a la mitad: 4 -> 1");
        // reemplazar
        fresh(); ed.primary = R; ed.secondary = 0xFF0000FF; tap(3, 3); tap(4, 4);
        ed.transforms.replaceColor();
        check(px(3, 3) == 0xFF0000FF && px(4, 4) == 0xFF0000FF, "reemplazar color 1 por 2");
        ed.history.undo(); check(px(3, 3) == R, "deshacer reemplazo");
        // rampa
        fresh(); ed.primary = 0xFF000000; ed.secondary = 0xFFFFFFFF; ed.slot = 4; ed.palette.makeRamp(5, false);
        check(ed.proj.palette[4] == 0xFF000000 && ed.proj.palette[8] == 0xFFFFFFFF && (ed.proj.palette[6] & 255) >= 126 && (ed.proj.palette[6] & 255) <= 129, "rampa RGB 5 pasos en los huecos 5-9");
        fresh(); ed.primary = 0xFFFF0000; ed.secondary = 0xFF0000FF; ed.slot = 0; ed.palette.makeRamp(3, true);
        check(ed.proj.palette[1] != 0xFF800080, "rampa por tono no pasa por morado plano: " + Integer.toHexString(ed.proj.palette[1]));
        fresh(); ed.proj.paletteLocked = true; int before = ed.proj.palette[0]; ed.palette.makeRamp(4, false);
        check(ed.proj.palette[0] == before, "paleta fijada: no cambia");
        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
    }
}
