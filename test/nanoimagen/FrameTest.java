package nanoimagen;

import java.io.File;
import java.util.List;

import nanoimagen.editor.Editor;
import nanoimagen.editor.Tool;
import nanoimagen.editor.Transforms;
import nanoimagen.io.NanoFile;
import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Project;

/** Línea de tiempo: capas comunes, celdas enlazadas, lo que sale del marco, interpolación, deshacer y guardado. */
public class FrameTest {
    static int fails = 0;
    static void check(boolean c, String m) { System.out.println((c ? "OK   " : "FAIL ") + m); if (!c) fails++; }
    static Editor ed;
    static final int R = 0xFFFF0000, G = 0xFF00FF00, B = 0xFF0000FF;

    static void fresh() { ed = new Editor(Project.ofBlocks(1, 1, 0), 0, 0, 800, 600); ed.view.zoom = 1; ed.view.ox = 0; ed.view.oy = 0; ed.size = 1; ed.tool = Tool.PENCIL; }
    /** Color del píxel (x, y) del marco en la capa li del fotograma fi (0 si cae fuera del mundo). */
    static int px(int fi, int li, int x, int y) {
        int i = ed.proj.widx(x, y);
        return i < 0 ? 0 : ed.proj.frames.get(fi).layers.get(li).px[i];
    }
    static int px(int x, int y) { return px(ed.fi, ed.li, x, y); }
    static void tap(int x, int y) { ed.pointer.press(x, y, 1, false, false); ed.pointer.release(x, y, 1); }
    static int count(int fi, int li) { int n = 0; for (int c : ed.proj.frames.get(fi).layers.get(li).px) if ((c >>> 24) != 0) n++; return n; }

    public static void main(String[] a) throws Exception {
        System.out.println("== capas comunes a todos los fotogramas");
        fresh();
        ed.frames.add(); ed.frames.add();
        check(ed.proj.frames.size() == 3, "tres fotogramas");
        ed.layers.add();
        boolean same = true;
        for (FrameData f : ed.proj.frames) same &= f.layers.size() == 2;
        check(same, "añadir capa la añade en todos los fotogramas");
        ed.layers.setProps(ed.layer(), "Fondo", 128, 0);
        same = true;
        for (FrameData f : ed.proj.frames) same &= f.layers.get(1).name.equals("Fondo") && f.layers.get(1).opacity == 128;
        check(same, "nombre y opacidad iguales en todos");
        ed.layers.toggleVisible(1);
        check(!ed.proj.frames.get(2).layers.get(1).visible, "ocultar capa la oculta en todos");
        ed.history.undo();
        ed.layers.toggleVisible(1); ed.layers.toggleVisible(1);
        ed.layers.delete();
        same = true;
        for (FrameData f : ed.proj.frames) same &= f.layers.size() == 1;
        check(same, "borrar capa la borra en todos");
        ed.history.undo();
        same = true;
        for (FrameData f : ed.proj.frames) same &= f.layers.size() == 2;
        check(same, "deshacer borrar capa la devuelve en todos");

        System.out.println("== celdas enlazadas");
        fresh();
        ed.primary = R;
        ed.frames.add(); ed.frames.add();           // 3 fotogramas
        ed.frames.select(0);
        tap(2, 2);
        ed.cels.extend(); ed.cels.extend();         // la celda dura los 3 fotogramas
        check(ed.proj.frames.size() == 3 && ed.fi == 2, "extender no crea fotogramas de más");
        check(ed.cels.heldFromPrev(1, 0) && ed.cels.heldFromPrev(2, 0) && ed.cels.runLength(0, 0) == 3, "la celda dura 3 fotogramas");
        check(px(1, 0, 2, 2) == R && px(2, 0, 2, 2) == R, "los tres fotogramas tienen la imagen");
        ed.frames.select(1); ed.primary = G; tap(5, 5);
        check(px(0, 0, 5, 5) == G && px(2, 0, 5, 5) == G, "pintar en uno pinta en todos los enlazados");
        ed.history.undo();
        check(px(0, 0, 5, 5) == 0 && px(1, 0, 5, 5) == 0, "deshacer se ve en todos");
        ed.history.redo();
        ed.cels.unlink();
        check(!ed.cels.isLinked(1, 0) && px(1, 0, 5, 5) == G, "separar deja una copia con lo mismo");
        ed.primary = B; tap(7, 7);
        check(px(1, 0, 7, 7) == B && px(0, 0, 7, 7) == 0 && px(2, 0, 7, 7) == 0, "tras separar, editar no afecta a las demás");
        ed.history.undo(); ed.history.undo();
        check(ed.cels.heldFromPrev(1, 0), "deshacer la separación vuelve a enlazar");
        ed.frames.select(2);
        ed.cels.extend();                          // crea el 4º fotograma
        check(ed.proj.frames.size() == 4 && ed.cels.heldFromPrev(3, 0), "extender al final crea el fotograma");
        ed.history.undo();
        check(ed.proj.frames.size() == 3, "deshacer extender quita el fotograma creado");
        ed.frames.duplicate();
        check(!ed.cels.isLinked(ed.fi, 0), "duplicar fotograma da imágenes propias");

        System.out.println("== lo que sale del marco sigue existiendo");
        fresh();
        check(ed.proj.ww == 16 && ed.proj.fx == 0, "al principio el mundo es el marco");
        ed.primary = R; tap(-5, 3);
        check(px(-5, 3) == R && ed.proj.fx >= 5, "pintar fuera del marco agranda el mundo y se queda: fx=" + ed.proj.fx);
        tap(40, 3);
        check(px(40, 3) == R && px(-5, 3) == R, "pintar a la derecha también");
        ed.history.undo();
        check(px(40, 3) == 0 && px(-5, 3) == R, "deshacer lo pintado fuera");
        ed.history.undo();
        check(px(-5, 3) == 0, "deshacer el primero");
        ed.history.redo(); ed.history.redo();
        check(px(-5, 3) == R && px(40, 3) == R, "rehacer ambos tras crecer el mundo");
        // varios fotogramas: el mundo crece para todos
        fresh();
        ed.frames.add(); ed.frames.select(0); ed.primary = R; tap(30, 2);
        check(ed.proj.frames.get(1).layers.get(0).px.length == ed.proj.ww * ed.proj.wh, "las capas de todos los fotogramas siguen al mundo");
        // mover una selección fuera del marco y traerla de vuelta
        fresh();
        ed.primary = R; tap(2, 2);
        ed.selection.selectAll(); ed.tool = Tool.MOVE;
        ed.pointer.press(2, 2, 1, false, false); ed.pointer.drag(32, 2, false); ed.pointer.release(32, 2, 1);
        check(px(32, 2) == R && px(2, 2) == 0, "mover fuera del marco no pierde el píxel");
        ed.selection.deselect();
        ed.selection.selectRect(30, 0, 40, 5, 0);
        ed.pointer.press(32, 2, 1, false, false); ed.pointer.drag(4, 2, false); ed.pointer.release(4, 2, 1);
        check(px(4, 2) == R && px(32, 2) == 0, "se puede seleccionar fuera del marco y traerlo de vuelta");
        // cambiar el tamaño del marco no destruye nada
        fresh();
        ed.primary = R; tap(10, 10);
        ed.canvas.resizeTo(16 * 1, 16);
        ed.canvas.resizeTo(32, 32);
        check(px(10, 10) == R && ed.proj.w == 32, "agrandar el marco conserva lo dibujado");
        tap(25, 25);
        ed.canvas.resizeTo(16, 16);
        check(px(25, 25) == R, "encoger el marco no borra lo que queda fuera");
        ed.canvas.resizeTo(32, 32);
        check(px(25, 25) == R, "...y reaparece al agrandarlo");
        ed.history.undo();
        check(ed.proj.w == 16, "deshacer el tamaño");
        // transformar con contenido fuera del marco
        fresh();
        ed.primary = R; tap(2, 2); tap(22, 16);
        ed.transforms.apply(Transforms.FLIP_H);
        check(px(2, 2) == 0 && px(22, 16) == 0, "voltear mueve también lo de fuera del marco");
        int total = 0;
        for (int c : ed.layer().px) if ((c >>> 24) != 0) total++;
        check(total == 2, "siguen los 2 píxeles tras voltear");

        System.out.println("== interpolación de movimiento");
        fresh();
        ed.primary = R; tap(1, 1); tap(2, 1);
        ed.frames.select(0);
        boolean ok = ed.cels.interpolate(0, 0, 10, 40, 10, true);
        check(ok && ed.proj.frames.size() == 11, "crea los fotogramas que faltan");
        check(px(0, 0, 1, 1) == R && px(10, 0, 41, 11) == R && px(10, 0, 42, 11) == R, "el fotograma final tiene la imagen movida");
        check(px(5, 0, 21, 6) == R && px(5, 0, 22, 6) == R, "a mitad de camino está a mitad de camino");
        boolean exact = true;
        for (int k = 0; k <= 10; k++) exact &= count(k, 0) == 2;
        check(exact, "en cada fotograma hay exactamente los 2 píxeles (nada nuevo)");
        boolean onlyRed = true;
        for (FrameData f : ed.proj.frames) for (int c : f.layers.get(0).px) onlyRed &= c == 0 || c == R;
        check(onlyRed, "no aparecen colores ni transparencias nuevas");
        check(!ed.cels.isLinked(3, 0), "cada fotograma intermedio tiene su imagen");
        ed.history.undo();
        check(ed.proj.frames.size() == 1, "deshacer quita lo interpolado y los fotogramas creados");
        ed.history.redo();
        check(ed.proj.frames.size() == 11 && px(10, 0, 41, 11) == R, "rehacer lo devuelve");
        // detección del desplazamiento cuando el final ya está colocado
        fresh();
        ed.primary = R; tap(1, 1);
        ed.frames.add(); ed.frames.add();
        ed.frames.select(2); tap(9, 5);
        int[] off = ed.cels.detectOffset(0, 2, 0);
        check(off != null && off[0] == 8 && off[1] == 4, "calcula el movimiento a partir del fotograma final ya colocado");
        ed.frames.select(0);
        ed.cels.interpolate(0, 0, 2, off[0], off[1], false);
        check(px(1, 0, 5, 3) == R && px(2, 0, 9, 5) == R, "interpola hasta el final colocado a mano (queda como estaba)");

        System.out.println("== exportación: cada fotograma lleva lo suyo");
        fresh();
        ed.primary = R; tap(1, 1);
        ed.frames.select(0);
        ed.cels.interpolate(0, 0, 4, 30, 0, true);
        Project p = ed.proj;
        boolean good = true;
        for (int k = 0; k <= 4; k++) {
            int[] flat = FrameData.compose(p.frames.get(k).layers, p);
            int expectX = 1 + (int) Math.round(30 * k / 4.0);
            int n = 0;
            for (int c : flat) if ((c >>> 24) != 0) n++;
            boolean inside = expectX < p.w;
            good &= flat.length == p.w * p.h && (inside ? flat[1 * p.w + expectX] == R && n == 1 : n == 0);
        }
        check(good, "el fotograma exportado solo tiene lo que cae dentro del marco");

        System.out.println("== fusionar capas solo en algunos fotogramas");
        fresh();
        ed.frames.add(); ed.frames.add();                // 3 fotogramas
        ed.layers.add(); ed.layers.add();                // 3 capas: brazo (0), cuerpo (1), pierna (2)
        for (int fi = 0; fi < 3; fi++) {
            ed.frames.select(fi);
            ed.layers.select(0); ed.primary = R; tap(2, 2 + fi);
            ed.layers.select(1); ed.primary = B; tap(5, 5 + fi);
            ed.layers.select(2); ed.primary = G; tap(8, 8 + fi);
        }
        int[][] before = new int[3][];
        for (int fi = 0; fi < 3; fi++) before[fi] = FrameData.compose(ed.proj.frames.get(fi).layers, ed.proj);
        ed.frames.select(1); ed.layers.select(1);
        ed.cels.flattenSelected();
        check(px(1, 1, 2, 3) == R && px(1, 1, 5, 6) == B && px(1, 1, 8, 9) == G, "el sprite queda entero en la capa actual del fotograma 2");
        check(count(1, 0) == 0 && count(1, 2) == 0, "las otras capas quedan vacías en ese fotograma");
        check(ed.proj.frames.get(1).layers.size() == 3 && ed.proj.frames.get(0).layers.size() == 3, "todos los fotogramas siguen con las mismas capas");
        check(count(0, 0) == 1 && count(0, 1) == 1 && count(0, 2) == 1 && count(2, 0) == 1 && count(2, 2) == 1, "los demás fotogramas no cambian");
        boolean same2 = true;
        for (int fi = 0; fi < 3; fi++) same2 &= java.util.Arrays.equals(before[fi], FrameData.compose(ed.proj.frames.get(fi).layers, ed.proj));
        check(same2, "el dibujo de cada fotograma se ve igual que antes");
        ed.history.undo();
        check(count(1, 0) == 1 && count(1, 2) == 1 && count(1, 1) == 1, "Ctrl+Z lo devuelve todo");
        ed.history.redo();
        check(count(1, 0) == 0 && count(1, 1) == 3, "rehacer vuelve a fusionar");
        ed.history.undo();
        // selección múltiple
        ed.shiftHeld = false; ed.ctrlHeld = false;
        ed.clickFrame(0);
        ed.shiftHeld = true; ed.clickFrame(2);
        check(ed.selFrames().size() == 3, "Mayús+clic elige un rango de fotogramas");
        ed.shiftHeld = false; ed.ctrlHeld = true; ed.clickFrame(1);
        check(ed.selFrames().size() == 2 && !ed.selFrames().contains(1), "Ctrl+clic quita uno");
        ed.ctrlHeld = false;
        ed.layers.select(2);
        ed.cels.mergeDownInSelected();             // la pierna baja al cuerpo en los fotogramas 1 y 3
        check(count(0, 1) == 2 && count(2, 1) == 2 && count(0, 2) == 0 && count(2, 2) == 0, "unir con la de abajo en los fotogramas elegidos");
        check(count(1, 1) == 1 && count(1, 2) == 1, "el fotograma no elegido sigue como estaba");
        ed.clickFrame(0);
        check(ed.selFrames().size() == 1, "un clic normal vuelve a un solo fotograma");
        // celdas enlazadas: fusionar en un fotograma no toca a los que comparten imagen
        fresh();
        ed.layers.add();
        ed.primary = R; ed.layers.select(0); tap(1, 1);
        ed.primary = B; ed.layers.select(1); tap(4, 4);
        ed.frames.select(0); ed.layers.select(0);
        ed.cels.extend(); ed.cels.extend();               // la capa 1 dura 3 fotogramas
        ed.frames.select(1); ed.layers.select(1);
        ed.cels.mergeDownInSelected();
        check(count(1, 0) == 1 && !ed.cels.isLinked(1, 0), "la celda enlazada se separa al fusionar");
        check(px(0, 0, 1, 1) == R && px(2, 0, 1, 1) == R && count(0, 0) == 1 && count(2, 0) == 1, "los fotogramas enlazados no cambian");

        System.out.println("== guardar y abrir");
        fresh();
        ed.primary = R; tap(2, 2); tap(-4, 7);
        ed.layers.add(); ed.layers.setProps(ed.layer(), "Arriba ñ", 200, 1);
        ed.frames.select(0); ed.layers.select(0);
        ed.cels.extend(); ed.cels.extend();
        ed.frames.select(1); ed.layers.select(1); ed.primary = B; tap(9, 9);
        File f = new File(a.length > 0 ? a[0] : "/tmp", "frames.nano");
        NanoFile.save(ed.proj, f);
        Project q = NanoFile.load(f);
        check(q.w == p.w && q.ww == ed.proj.ww && q.wh == ed.proj.wh && q.fx == ed.proj.fx && q.fy == ed.proj.fy, "el mundo se guarda");
        check(q.frames.size() == 3 && q.frames.get(0).layers.size() == 2 && q.frames.get(0).layers.get(1).name.equals("Arriba ñ") && q.frames.get(2).layers.get(1).opacity == 200, "capas comunes");
        check(q.frames.get(0).layers.get(0).px == q.frames.get(1).layers.get(0).px && q.frames.get(1).layers.get(0).px == q.frames.get(2).layers.get(0).px, "las celdas enlazadas siguen enlazadas");
        check(q.frames.get(1).layers.get(0).px != q.frames.get(1).layers.get(1).px, "...y las otras no");
        boolean idem = true;
        for (int i = 0; i < 3; i++) idem &= java.util.Arrays.equals(FrameData.compose(q.frames.get(i).layers, q), FrameData.compose(ed.proj.frames.get(i).layers, ed.proj));
        check(idem, "los fotogramas salen idénticos");
        check(q.frames.get(0).layers.get(0).px[q.widx(-4, 7)] == R, "lo de fuera del marco se conserva en el archivo");

        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
        if (fails > 0) System.exit(1);
    }
}
