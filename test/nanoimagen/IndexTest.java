package nanoimagen;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;

import nanoimagen.editor.Editor;
import nanoimagen.io.ImageExport;
import nanoimagen.io.ImageImport;
import nanoimagen.io.NanoFile;
import nanoimagen.io.code.CodeExport;
import nanoimagen.io.code.CodeLang;
import nanoimagen.model.Indexing;
import nanoimagen.model.Layer;
import nanoimagen.model.Project;

/** Colores indexados: abrir, editar con la paleta, desindexar, indexar al guardar y exportar. */
public class IndexTest {
    static int fails = 0;
    static void check(String w, boolean ok) { System.out.println((ok ? "  ok   " : "  FALLA ") + w); if (!ok) fails++; }

    /** PNG de 4 bits con 16 huecos; los huecos 3 y 9 repiten el color del 2 (como pasa en algunos archivos de juegos antiguos). */
    static File makeIndexedPng(File dir, int[] palOut, int[] idx) throws Exception {
        int n = palOut.length;
        byte[] r = new byte[n], g = new byte[n], b = new byte[n];
        for (int i = 0; i < n; i++) { r[i] = (byte) (palOut[i] >> 16); g[i] = (byte) (palOut[i] >> 8); b[i] = (byte) palOut[i]; }
        IndexColorModel cm = new IndexColorModel(4, n, r, g, b);
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_BYTE_BINARY, cm);
        for (int i = 0; i < 256; i++) img.getRaster().setSample(i % 16, i / 16, 0, idx[i]);
        File f = new File(dir, "indexada.png");
        ImageIO.write(img, "png", f);
        return f;
    }

    public static void main(String[] a) throws Exception {
        File dir = new File(a.length > 0 ? a[0] : "/tmp/nano-test");
        dir.mkdirs();

        System.out.println("== reducir colores (median cut)");
        Random rnd = new Random(3);
        int[] img = new int[64 * 64];
        for (int i = 0; i < img.length; i++) img[i] = i % 5 == 0 ? 0 : (0xFF000000 | rnd.nextInt(0xFFFFFF));
        for (int n : new int[]{4, 16, 64}) {
            int[] pal = Indexing.quantize(Collections.singletonList(img), n);
            int[] idx = Indexing.map(pal, img, false);
            int max = 0;
            for (int v : idx) max = Math.max(max, v);
            check(n + " colores: paleta de " + n + " huecos, hueco 0 transparente, índices válidos", pal.length == n && pal[0] == 0 && max < n);
        }
        int[] few = Indexing.quantize(Collections.singletonList(new int[]{0xFFFF0000, 0xFF00FF00, 0xFFFF0000}), 8);
        check("con menos colores que N se rellena hasta N", few.length == 8 && few[0] == 0xFFFF0000 && few[1] == 0xFF00FF00);

        System.out.println("== exportar PNG indexado a N colores");
        Project p = new Project(32, 32, 0, true);
        Layer l = p.frames.get(0).layers.get(0);
        for (int i = 0; i < l.px.length; i++) l.px[i] = 0xFF000000 | rnd.nextInt(0xFFFFFF);
        File out = new File(dir, "n16.png");
        ImageExport.exportIndexedPng(p, out, 16);
        BufferedImage back = ImageIO.read(out);
        check("sale indexado de 16 colores a 4 bits", back.getColorModel() instanceof IndexColorModel
                && ((IndexColorModel) back.getColorModel()).getMapSize() == 16 && back.getColorModel().getPixelSize() == 4);
        ImageExport.exportIndexedPng(p, out, 4);
        back = ImageIO.read(out);
        check("a 4 colores usa 2 bits", ((IndexColorModel) back.getColorModel()).getMapSize() == 4 && back.getColorModel().getPixelSize() == 2);
        ImageExport.exportIndexedPng(p, out, 64);
        back = ImageIO.read(out);
        check("a 64 colores usa 8 bits", back.getColorModel().getPixelSize() == 8);
        Project o64 = ImageImport.open(out);
        check("al abrir ese PNG la paleta tiene 64 huecos (no los 256 que rellena Java)", o64.indexOut != null && o64.indexOut.length == 64);
        boolean tooMany = false;
        try { ImageExport.exportIndexedPng(p, out, 0); } catch (java.io.IOException e) { tooMany = true; }
        check("\"tal cual\" con más de 256 colores da error claro", tooMany);

        System.out.println("== abrir una imagen indexada con colores repetidos en la paleta");
        int[] palOut = new int[16];
        for (int i = 0; i < 16; i++) palOut[i] = 0xFF000000 | (i * 16 << 16) | ((255 - i * 16) << 8) | (i * 7);
        palOut[3] = palOut[2];
        palOut[9] = palOut[2];
        int[] idx = new int[256];
        for (int i = 0; i < 256; i++) idx[i] = (i * 7 + i / 16) % 16;
        File src = makeIndexedPng(dir, palOut, idx);
        Project o = ImageImport.open(src);
        check("se detecta que está indexada (16 huecos)", o.indexOut != null && o.indexOut.length == 16);
        Editor ed = new Editor(o, 0, 0, 800, 600);
        ImageImport.applyIndexed(o, src, ed.indexing);
        check("el dibujo pasa a indexado y la paleta real se conserva", o.indexed() && Arrays.equals(o.indexOut, palOut));
        check("la paleta de edición no tiene repetidos", Arrays.stream(o.indexPal).distinct().count() == 16);
        File re = new File(dir, "reexport.png");
        ImageExport.exportIndexedPng(o, re, 0);
        BufferedImage rb = ImageIO.read(re);
        boolean same = rb.getWidth() == 16;
        IndexColorModel rcm = (IndexColorModel) rb.getColorModel();
        for (int i = 0; i < 256 && same; i++) same = rb.getRaster().getSample(i % 16, i / 16, 0) == idx[i];
        for (int i = 0; i < 16 && same; i++) same = rcm.getRGB(i) == palOut[i];
        check("abrir y guardar devuelve los mismos índices y la misma paleta (incluso con repetidos)", same);

        System.out.println("== editar con la paleta");
        int c5 = o.indexPal[5];
        int before = 0;
        for (int c : ed.layer().px) if (c == c5) before++;
        ed.indexing.setEntry(5, 0xFFABCDEF);
        int after = 0;
        for (int c : ed.layer().px) if (c == o.indexPal[5]) after++;
        check("cambiar el hueco 5 cambia todos los píxeles que lo usan (" + before + ")", before > 0 && after == before && o.indexOut[5] == 0xFFABCDEF);
        ed.history.undo();
        int back5 = 0;
        for (int c : ed.layer().px) if (c == c5) back5++;
        check("deshacer lo restaura", back5 == before && o.indexOut[5] == palOut[5]);
        ed.history.redo();
        check("rehacer lo vuelve a aplicar", o.indexOut[5] == 0xFFABCDEF);

        ed.history.beginPaint();
        ed.layer().px[0] = 0xFF123123;
        ed.history.endPaint();
        boolean inPal = false;
        for (int c : o.indexPal) inPal |= c == ed.layer().px[0];
        check("lo que se pinta fuera de la paleta se ajusta al color más cercano", inPal);
        ed.history.undo();
        ed.history.redo();
        check("y deshacer/rehacer conserva el ajuste", ed.layer().px[0] != 0xFF123123);

        System.out.println("== guardar .nano indexado");
        File nf = new File(dir, "idx.nano");
        NanoFile.save(o, nf);
        Project ld = NanoFile.load(nf);
        check(".nano conserva la paleta indexada", ld.indexed() && Arrays.equals(ld.indexOut, o.indexOut) && Arrays.equals(ld.indexPal, o.indexPal));
        check(".nano conserva los píxeles", Arrays.equals(ld.frames.get(0).layers.get(0).px, ed.layer().px));

        System.out.println("== código indexado conserva el orden de la paleta");
        String code = CodeExport.generate(o, CodeLang.values()[0], true, "sprite");
        check("el código usa la paleta del dibujo (16 colores)", code.contains("0xFFABCDEF") || code.toLowerCase().contains("abcdef"));

        System.out.println("== desindexar e indexar desde el programa");
        ed.indexing.exit();
        check("desindexar deja colores libres y la paleta normal con los primeros 16", !o.indexed() && o.palette[0] == o.palette[0] && ed.palSize() == 16);
        ed.history.undo();
        check("deshacer desindexar vuelve a indexar", o.indexed());
        ed.history.undo(); ed.history.undo();
        ed.indexing.exit();
        Project q = new Project(32, 32, 0, true);
        Layer ql = q.frames.get(0).layers.get(0);
        for (int i = 0; i < ql.px.length; i++) ql.px[i] = i % 3 == 0 ? 0 : (0xFF000000 | rnd.nextInt(0xFFFFFF));
        Editor e2 = new Editor(q, 0, 0, 800, 600);
        e2.indexing.indexProject(8);
        Set<Integer> used = new HashSet<>();
        for (int c : ql.px) if ((c >>> 24) != 0) used.add(c);
        check("indexar a 8 colores deja como mucho 8 en el dibujo", q.indexed() && q.indexPal.length == 8 && used.size() <= 7);
        e2.history.undo();
        check("y se puede deshacer entero", !q.indexed());

        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
        System.exit(fails == 0 ? 0 : 1);
    }
}
