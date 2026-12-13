package nanoimagen;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import javax.imageio.*;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;

import nanoimagen.io.GifExport;
import nanoimagen.io.ImageExport;
import nanoimagen.io.ImageImport;
import nanoimagen.io.NanoFile;
import nanoimagen.io.PaletteFile;
import nanoimagen.io.code.CodeExport;
import nanoimagen.io.code.CodeLang;
import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Project;

public class IoTest {
    static int fails = 0;
    static void check(String w, boolean ok) { System.out.println((ok ? "  ok   " : "  FALLA ") + w); if (!ok) fails++; }

    static Project sample(int w, int h, boolean manyColors) {
        Project p = new Project(w, h, 0, false);
        int[] cols = {0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0x80FFFFFF, 0xFF123456, 0x40FF00FF};
        Random r = new Random(7);
        for (int f = 0; f < 2; f++) {
            FrameData fr = new FrameData();
            fr.delayMs = 120 + f * 100;
            for (int l = 0; l < 2; l++) {
                Layer L = new Layer("Capa " + (l + 1) + " ñ", w, h, 0);
                for (int i = 0; i < w * h; i++) {
                    if (r.nextInt(3) == 0) L.px[i] = manyColors ? (0xFF000000 | r.nextInt(0xFFFFFF)) : cols[r.nextInt(cols.length)];
                }
                fr.layers.add(L);
            }
            fr.layers.get(1).visible = false;
            p.frames.add(fr);
        }
        return p;
    }
    static int[] flat(Project p, int f) { return FrameData.compose(p.frames.get(f).layers, p.w, p.h); }

    public static void main(String[] a) throws Exception {
        File dir = new File(a[0]);
        Project p = sample(48, 32, false);

        System.out.println(".nano ida y vuelta");
        File nano = new File(dir, "t.nano");
        NanoFile.save(p, nano);
        Project q = NanoFile.load(nano);
        check("tamaño y fotogramas", q.w == 48 && q.h == 32 && q.frames.size() == 2);
        check("nombres UTF-8, visibilidad y retardo", q.frames.get(1).layers.get(0).name.endsWith("ñ") && !q.frames.get(1).layers.get(1).visible && q.frames.get(1).delayMs == 220);
        check("píxeles idénticos", Arrays.equals(flat(p, 0), flat(q, 0)) && Arrays.equals(flat(p, 1), flat(q, 1))
                && Arrays.equals(p.frames.get(0).layers.get(1).px, q.frames.get(0).layers.get(1).px));

        System.out.println("PNG / JPG / indexado");
        List<File> png = ImageExport.exportImages(p, new File(dir, "dib.png"), "png");
        check("2 fotogramas → 'dib (fotograma 1).png' y '(fotograma 2)'", png.get(0).getName().equals("dib (fotograma 1).png") && png.get(1).getName().equals("dib (fotograma 2).png") && png.get(1).exists());
        BufferedImage bi = ImageIO.read(png.get(0));
        int[] got = bi.getRGB(0, 0, 48, 32, null, 0, 48), exp = flat(p, 0);
        boolean same = true; for (int i = 0; i < got.length; i++) if (((got[i] >>> 24) == 0 && (exp[i] >>> 24) == 0) ? false : got[i] != exp[i]) same = false;
        check("PNG conserva alfa y colores", same);
        Project one = new Project(16, 16, 0, true);
        one.frames.get(0).layers.get(0).px[5] = 0xFFAA5500;
        check("1 fotograma → sin '(fotograma x)'", ImageExport.exportImages(one, new File(dir, "uno.png"), "png").get(0).getName().equals("uno.png"));
        File jpg = ImageExport.exportImages(one, new File(dir, "uno.jpg"), "jpg").get(0);
        check("JPG se escribe y se lee", ImageIO.read(jpg).getWidth() == 16);
        List<File> idx = ImageExport.exportIndexedPng(p, new File(dir, "idx.png"));
        BufferedImage ib = ImageIO.read(idx.get(0));
        check("PNG indexado es de paleta", Files.readAllBytes(idx.get(0).toPath())[25] == 3);
        int[] ig = ib.getRGB(0, 0, 48, 32, null, 0, 48); boolean s2 = true;
        for (int i = 0; i < ig.length; i++) if ((exp[i] >>> 24) != 0 && ig[i] != exp[i]) s2 = false;
        check("indexado conserva los colores opacos y semitransparentes", s2);
        boolean tooMany = false;
        try { ImageExport.exportIndexedPng(sample(48, 32, true), new File(dir, "x.png")); } catch (Exception e) { tooMany = e.getMessage().contains("256"); }
        check("indexado avisa si hay más de 256 colores", tooMany);

        System.out.println("GIF animado");
        File gif = new File(dir, "anim.gif");
        Project gp = new Project(32, 32, 0, false);
        for (int f = 0; f < 3; f++) {
            FrameData fr = new FrameData(); fr.delayMs = 200;
            Layer L = new Layer("c", 32, 32, 0);
            for (int y = 4; y < 12; y++) for (int x = 4 + f * 8; x < 12 + f * 8; x++) L.px[y * 32 + x] = 0xFFFF0000;
            fr.layers.add(L); gp.frames.add(fr);
        }
        GifExport.export(gp, gif);
        ImageReader rd = ImageIO.getImageReadersByFormatName("gif").next();
        try (ImageInputStream in = ImageIO.createImageInputStream(gif)) {
            rd.setInput(in);
            check("GIF tiene 3 fotogramas", rd.getNumImages(true) == 3);
            IIOMetadataNode root = (IIOMetadataNode) rd.getImageMetadata(1).getAsTree("javax_imageio_gif_image_1.0");
            IIOMetadataNode gce = (IIOMetadataNode) root.getElementsByTagName("GraphicControlExtension").item(0);
            check("retardo 200 ms = 20 cs", gce.getAttribute("delayTime").equals("20"));
        }
        Project back = ImageImport.open(gif);
        check("GIF se abre como 3 fotogramas de 32x32", back.frames.size() == 3 && back.w == 32);
        int[] f1 = FrameData.compose(back.frames.get(1).layers, back.w, back.h);
        check("GIF conserva transparencia y el cuadrado rojo del fotograma 2", (f1[0] >>> 24) == 0 && f1[6 * 32 + 14] == 0xFFFF0000 && (f1[6 * 32 + 5] >>> 24) == 0);

        System.out.println("Abrir imagen que no encaja en bloques");
        BufferedImage odd = new BufferedImage(50, 37, BufferedImage.TYPE_INT_ARGB); odd.setRGB(49, 36, 0xFF00FF00);
        File oddf = new File(dir, "raro.png"); ImageIO.write(odd, "png", oddf);
        Project op = ImageImport.open(oddf);
        check("50x37 se abre tal cual", op.w == 50 && op.h == 37 && op.frames.get(0).layers.get(0).px[36 * 50 + 49] == 0xFF00FF00);

        System.out.println("Paleta");
        File pal = new File(dir, "p.npal"); PaletteFile.save(p.palette, pal);
        check("paleta ida y vuelta", Arrays.equals(PaletteFile.load(pal), p.palette));
        Files.write(new File(dir, "p6.npal").toPath(), ("NANOPAL\n#FF8800\n").getBytes(StandardCharsets.UTF_8));
        check("#RRGGBB se lee como opaco", PaletteFile.load(new File(dir, "p6.npal"))[0] == 0xFFFF8800);

        System.out.println("Código: genera archivos");
        for (boolean indexed : new boolean[]{false, true}) {
            for (CodeLang l : CodeLang.values()) {
                String name = CodeExport.suggestedStem(l, "img") + (indexed ? "_idx" : "");
                Files.write(new File(dir, name + "." + l.ext).toPath(), CodeExport.generate(p, l, indexed, name).getBytes(StandardCharsets.UTF_8));
            }
        }
        // valor esperado para el chequeo cruzado
        int[] e1 = flat(p, 1);
        System.out.println("ESPERADO " + String.format("%08X %08X %08X", e1[2 * 48 + 3], e1[31 * 48 + 47], flat(p, 0)[10 * 48 + 20]));
        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
        System.exit(fails == 0 ? 0 : 1);
    }
}
