package nanoimagen;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

import nanoimagen.io.ImageImport;
import nanoimagen.io.SpriteSheet;
import nanoimagen.model.FrameData;
import nanoimagen.model.Project;

public class Feat4 {
    static int fails = 0;
    static void check(boolean c, String m) { System.out.println((c ? "OK   " : "FAIL ") + m); if (!c) fails++; }
    public static void main(String[] a) throws Exception {
        Project p = Project.ofBlocks(1, 1, 0);
        int[] cols = {0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFFFFFF00, 0xFF00FFFF};
        for (int i = 0; i < 5; i++) {
            if (i > 0) p.frames.add(p.blankFrame());
            p.frames.get(i).layers.get(0).px[0] = cols[i];
            p.frames.get(i).delayMs = 100 + i * 10;
        }
        p.tags.add(new Project.Tag("an\"dar", 0, 2));
        File dir = Files.createTempDirectory("sheet").toFile();
        File png = new File(dir, "hoja.png");
        List<File> fs = SpriteSheet.exportSheet(p, png, 3, 2);
        check(fs.size() == 2 && fs.get(1).getName().equals("hoja.json"), "genera png + json");
        java.awt.image.BufferedImage im = javax.imageio.ImageIO.read(png);
        check(im.getWidth() == 3 * 16 + 2 * 2 && im.getHeight() == 2 * 16 + 2, "tamaño de la hoja: " + im.getWidth() + "x" + im.getHeight());
        check(im.getRGB(0, 0) == 0xFFFF0000 && im.getRGB(18, 0) == 0xFF00FF00 && im.getRGB(36, 0) == 0xFF0000FF && im.getRGB(0, 18) == 0xFFFFFF00, "fotogramas en su sitio con separación");
        System.out.println(new String(Files.readAllBytes(fs.get(1).toPath()), "UTF-8"));
        // importar
        Project src = ImageImport.open(png);
        Project q = SpriteSheet.importSheet(src, 16, 16, true);
        check(q.frames.size() == 5 && q.w == 16, "importar con separación no encaja exacto: " + q.frames.size() + " fotogramas (esperado 4-5)");
        // sin separación
        File png2 = new File(dir, "hoja2.png");
        SpriteSheet.exportSheet(p, png2, 3, 0);
        Project q2 = SpriteSheet.importSheet(ImageImport.open(png2), 16, 16, true);
        check(q2.frames.size() == 5, "ida y vuelta sin separación: 5 fotogramas (vacíos saltados)");
        int[] f4 = FrameData.compose(q2.frames.get(3).layers, 16, 16);
        check(f4[0] == 0xFFFFFF00, "contenido del fotograma 4 correcto");
        Project q3 = SpriteSheet.importSheet(ImageImport.open(png2), 16, 16, false);
        check(q3.frames.size() == 6, "sin saltar vacías: 6 celdas");
        try { SpriteSheet.importSheet(src, 999, 16, true); check(false, "celda enorme debe fallar"); } catch (java.io.IOException e) { check(true, "celda que no cabe -> error"); }
        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
    }
}
