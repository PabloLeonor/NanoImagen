package nanoimagen.io;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import nanoimagen.model.FrameData;
import nanoimagen.model.Indexing;
import nanoimagen.model.Pix;
import nanoimagen.model.Project;

/** Exportar el dibujo como imágenes PNG, JPG y PNG indexado. */
public final class ImageExport {
    private ImageExport() {}

    /** Nombre del archivo de un fotograma: si hay varios, "nombre (fotograma x).ext". */
    public static File frameFile(File target, String ext, int index, int count) {
        String base = target.getName();
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        String name = count == 1 ? base + "." + ext : base + " (fotograma " + (index + 1) + ")." + ext;
        return new File(target.getParentFile(), name);
    }

    public static BufferedImage toImage(int[] flat, int w, int h, boolean opaqueOver, int matte) {
        BufferedImage img = new BufferedImage(w, h, opaqueOver ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
        int[] data = flat;
        if (opaqueOver) {
            data = new int[flat.length];
            for (int i = 0; i < flat.length; i++) data[i] = Pix.over(matte, flat[i]) & 0xFFFFFF;
        }
        img.setRGB(0, 0, w, h, data, 0, w);
        return img;
    }


    /** @param fmt "png" o "jpg" */
    public static List<File> exportImages(Project p, File target, String fmt) throws IOException {
        List<File> out = new ArrayList<>();
        int n = p.frames.size();
        for (int i = 0; i < n; i++) {
            int[] flat = FrameData.compose(p.frames.get(i).layers, p);
            File f = frameFile(target, fmt, i, n);
            if (fmt.equals("jpg")) {
                int matte = (p.bg >>> 24) == 255 ? p.bg : 0xFFFFFFFF;
                writeJpg(toImage(flat, p.w, p.h, true, matte), f);
            } else {
                if (!ImageIO.write(toImage(flat, p.w, p.h, false, 0), "png", f)) throw new IOException("No se pudo escribir PNG");
            }
            out.add(f);
        }
        return out;
    }

    private static void writeJpg(BufferedImage img, File f) throws IOException {
        ImageWriter w = ImageIO.getImageWritersByFormatName("jpg").next();
        try (ImageOutputStream os = ImageIO.createImageOutputStream(f)) {
            ImageWriteParam pr = w.getDefaultWriteParam();
            pr.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            pr.setCompressionQuality(0.95f);
            w.setOutput(os);
            w.write(null, new IIOImage(img, null, null), pr);
        } finally {
            w.dispose();
        }
    }

    public static List<File> exportIndexedPng(Project p, File target) throws IOException {
        return exportIndexedPng(p, target, 0);
    }

    /**
     * PNG indexado: una paleta para todo el dibujo. Con 16 colores o menos usa 4, 2 o 1 bit por píxel.
     * @param colors ver {@link IndexedData#of}
     */
    public static List<File> exportIndexedPng(Project p, File target, int colors) throws IOException {
        List<File> out = new ArrayList<>();
        IndexedData d = IndexedData.of(p, colors);
        int n = d.idx.length;
        int bits = Indexing.bitsFor(d.pal.length);
        int size = Math.max(2, d.pal.length);
        byte[] r = new byte[size], g = new byte[size], b = new byte[size], a = new byte[size];
        for (int k = 0; k < d.pal.length; k++) {
            int c = d.pal[k];
            a[k] = (byte) (c >>> 24);
            r[k] = (byte) (c >> 16);
            g[k] = (byte) (c >> 8);
            b[k] = (byte) c;
        }
        IndexColorModel cm = new IndexColorModel(bits, size, r, g, b, a);
        for (int i = 0; i < n; i++) {
            BufferedImage img = new BufferedImage(p.w, p.h, bits == 8 ? BufferedImage.TYPE_BYTE_INDEXED : BufferedImage.TYPE_BYTE_BINARY, cm);
            for (int y = 0; y < p.h; y++) for (int x = 0; x < p.w; x++) img.getRaster().setSample(x, y, 0, d.idx[i][y * p.w + x]);
            File f = frameFile(target, "png", i, n);
            if (!ImageIO.write(img, "png", f)) throw new IOException("No se pudo escribir PNG indexado");
            out.add(f);
        }
        return out;
    }
}
