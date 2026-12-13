package nanoimagen;

import nanoimagen.editor.Editor;
import nanoimagen.model.Project;

public class Feat3 {
    static int fails = 0;
    static void check(boolean c, String m) { System.out.println((c ? "OK   " : "FAIL ") + m); if (!c) fails++; }
    public static void main(String[] a) {
        Editor ed = new Editor(Project.ofBlocks(1, 1, 0), 0, 0, 800, 600);
        ed.view.zoom = 1; ed.view.ox = 0; ed.view.oy = 0;
        for (int i = 0; i < 5; i++) ed.frames.add();               // 6 fotogramas
        check(ed.proj.frames.size() == 6, "6 fotogramas");
        ed.tags.add("andar", 1, 3); ed.tags.add("saltar", 4, 5);
        check(ed.proj.tags.size() == 2, "2 etiquetas");
        ed.frames.select(0); ed.frames.add();                        // inserta en el índice 1
        Project.Tag t0 = ed.proj.tags.get(0), t1 = ed.proj.tags.get(1);
        check(t0.from == 2 && t0.to == 4 && t1.from == 5 && t1.to == 6, "insertar antes desplaza etiquetas: " + t0.from + "-" + t0.to + ", " + t1.from + "-" + t1.to);
        ed.frames.select(3); ed.frames.add();                        // inserta dentro de 'andar' (índice 4)
        t0 = ed.proj.tags.get(0); t1 = ed.proj.tags.get(1);
        check(t0.from == 2 && t0.to == 5 && t1.from == 6 && t1.to == 7, "insertar dentro amplía la etiqueta");
        ed.history.undo();
        t0 = ed.proj.tags.get(0); t1 = ed.proj.tags.get(1);
        check(t0.to == 4 && t1.from == 5, "deshacer restaura las etiquetas");
        ed.frames.select(2); ed.frames.delete();
        t0 = ed.proj.tags.get(0); t1 = ed.proj.tags.get(1);
        check(t0.from == 2 && t0.to == 3 && t1.from == 4 && t1.to == 5, "borrar dentro encoge la etiqueta: " + t0.from + "-" + t0.to + ", " + t1.from + "-" + t1.to);
        ed.tags.edit(0, "caminar", 0, 1);
        check(ed.proj.tags.get(0).name.equals("caminar") && ed.proj.tags.get(0).to == 1, "editar etiqueta");
        ed.tags.delete(0);
        check(ed.proj.tags.size() == 1 && ed.proj.tags.get(0).name.equals("saltar"), "borrar etiqueta");
        ed.history.undo();
        check(ed.proj.tags.size() == 2, "deshacer borrar etiqueta");
        // vista previa
        Editor e2 = new Editor(Project.ofBlocks(1, 1, 0), 0, 0, 800, 600);
        e2.frames.add(); e2.frames.add();
        e2.proj.frames.get(0).delayMs = 100; e2.proj.frames.get(1).delayMs = 200; e2.proj.frames.get(2).delayMs = 100;
        check(e2.frames.previewFrame(50) == 0 && e2.frames.previewFrame(150) == 1 && e2.frames.previewFrame(350) == 2 && e2.frames.previewFrame(420) == 0, "vista previa respeta los retardos");
        e2.tags.add("solo2", 1, 1); e2.previewTag = 0;
        check(e2.frames.previewFrame(0) == 1 && e2.frames.previewFrame(999) == 1, "vista previa de una etiqueta");
        // mosaico: pintar fuera del borde sale por el otro lado
        Editor e3 = new Editor(Project.ofBlocks(1, 1, 0), 0, 0, 800, 600);
        e3.view.zoom = 1; e3.view.ox = 0; e3.view.oy = 0; e3.primary = 0xFFFF0000; e3.size = 3; e3.tile = true;
        e3.pointer.press(0, 0, 1, false, false); e3.pointer.release(0, 0, 1);
        int n = 0; for (int c : e3.layer().px) if ((c >>> 24) != 0) n++;
        check(e3.layer().px[15] != 0 && e3.layer().px[15 * 16] != 0, "mosaico: pincel de 3 en la esquina cruza a los bordes opuestos (" + n + " px)");
        Editor e4 = new Editor(Project.ofBlocks(1, 1, 0), 0, 0, 800, 600);
        e4.view.zoom = 1; e4.view.ox = 0; e4.view.oy = 0; e4.primary = 0xFFFF0000; e4.size = 3;
        e4.pointer.press(0, 0, 1, false, false); e4.pointer.release(0, 0, 1);
        check(e4.layer().px[15] == 0 && e4.layer().px[255] == 0, "sin mosaico no cruza");
        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
    }
}
