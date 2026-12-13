package nanoimagen;

import java.io.File;

import nanoimagen.editor.Editor;
import nanoimagen.io.NanoFile;
import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Project;

public class Feat2 {
    static int fails = 0;
    static void check(boolean c, String m) { System.out.println((c ? "OK   " : "FAIL ") + m); if (!c) fails++; }
    public static void main(String[] a) throws Exception {
        Project p = Project.ofBlocks(1, 1, 0xFFFFFFFF);
        FrameData f = p.frames.get(0);
        Layer top = new Layer("Sombra", 16, 16, 0xFF808080);
        f.layers.add(top);
        int[] flat = FrameData.compose(f.layers, 16, 16);
        check(flat[0] == 0xFF808080, "normal: tapa");
        top.blend = 1; flat = FrameData.compose(f.layers, 16, 16);
        check(flat[0] == 0xFF808080, "multiplicar gris sobre blanco = gris: " + Integer.toHexString(flat[0]));
        p.frames.get(0).layers.get(0).px[0] = 0xFF0000FF;
        flat = FrameData.compose(f.layers, 16, 16);
        check((flat[0] & 255) == 0x80 && (flat[0] >> 8 & 255) == 0, "multiplicar gris x azul: " + Integer.toHexString(flat[0]));
        top.blend = 2; flat = FrameData.compose(f.layers, 16, 16);
        check((flat[1] & 255) == 255, "pantalla sobre blanco = blanco: " + Integer.toHexString(flat[1]));
        top.blend = 3; top.opacity = 255; flat = FrameData.compose(f.layers, 16, 16);
        check(flat[1] == 0xFFFFFFFF, "aclarar: max(blanco, gris) = blanco");
        top.blend = 4; flat = FrameData.compose(f.layers, 16, 16);
        check(flat[1] == 0xFF808080, "oscurecer: min = gris");
        top.blend = 0; top.opacity = 128; flat = FrameData.compose(f.layers, 16, 16);
        int g = flat[1] & 255;
        check(g >= 191 && g <= 193 && (flat[1] >>> 24) == 255, "opacidad 50% gris sobre blanco ~ C0: " + Integer.toHexString(flat[1]));
        // opacidad sobre transparente
        Layer lone = new Layer("x", 16, 16, 0xFFFF0000); lone.opacity = 100;
        Project q = Project.ofBlocks(1, 1, 0); q.frames.get(0).layers.set(0, lone);
        flat = FrameData.compose(q.frames.get(0).layers, 16, 16);
        check((flat[0] >>> 24) == 100, "opacidad sobre transparente = alfa 100");
        // guardar / cargar
        p.tags.add(new Project.Tag("andar", 0, 0));
        top.blend = 1; top.opacity = 200;
        File t = File.createTempFile("nano", ".nano");
        NanoFile.save(p, t);
        Project r = NanoFile.load(t);
        Layer rl = r.frames.get(0).layers.get(1);
        check(rl.blend == 1 && rl.opacity == 200 && rl.name.equals("Sombra"), ".nano v2 guarda mezcla y opacidad");
        check(r.tags.size() == 1 && r.tags.get(0).name.equals("andar"), ".nano v2 guarda etiquetas");
        // editor: propiedades con deshacer
        Editor ed = new Editor(Project.ofBlocks(1, 1, 0), 0, 0, 800, 600);
        Layer l = ed.layer();
        ed.layers.setProps(l, "Fondo", 100, 2);
        check(l.name.equals("Fondo") && l.opacity == 100 && l.blend == 2, "setLayerProps");
        ed.history.undo();
        check(l.name.equals("Capa 1") && l.opacity == 255 && l.blend == 0, "deshacer propiedades de capa");
        ed.history.redo();
        check(l.opacity == 100, "rehacer propiedades de capa");
        ed.layers.setProps(l, "   ", 100, 2);
        check(l.name.equals("Fondo"), "nombre vacío se ignora");
        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
    }
}
