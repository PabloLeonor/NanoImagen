package nanoimagen.io;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;

import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Project;

/** Abrir imágenes (PNG, JPG, BMP, GIF animado) y archivos .nano como un dibujo. */
public final class ImageImport {
    private ImageImport() {}

    public static Project open(File f) throws IOException {
        String n = f.getName().toLowerCase();
        if (n.endsWith(".nano")) return NanoFile.load(f);
        if (n.endsWith(".gif")) {
            Project g = importGif(f);
            if (g != null) return g;
        }
        BufferedImage bi = ImageIO.read(f);
        if (bi == null) throw new IOException("Formato de imagen no reconocido");
        List<BufferedImage> one = new ArrayList<>();
        one.add(bi);
        Project p = fromImages(one, new ArrayList<>());
        if (bi.getColorModel() instanceof IndexColorModel) p.indexOut = paletteOf(f, (IndexColorModel) bi.getColorModel());
        return p;
    }

    /**
     * Paleta de una imagen indexada. El lector de Java rellena las paletas hasta 2^bits huecos; en un PNG se lee
     * del archivo cuántos huecos tiene de verdad.
     */
    private static int[] paletteOf(File f, IndexColorModel cm) {
        int n = cm.getMapSize();
        int real = pngPaletteSize(f);
        if (real >= 1 && real <= n) n = real;
        int[] pal = new int[n];
        for (int i = 0; i < n; i++) pal[i] = cm.getRGB(i);
        return pal;
    }

    /** Huecos de la paleta (chunk PLTE) de un PNG, leyendo los trozos del archivo; 0 si no es PNG o no se sabe. */
    private static int pngPaletteSize(File f) {
        try (java.io.DataInputStream in = new java.io.DataInputStream(new java.io.BufferedInputStream(new java.io.FileInputStream(f)))) {
            byte[] sig = new byte[8];
            in.readFully(sig);
            if ((sig[1] & 255) != 'P' || sig[2] != 'N' || sig[3] != 'G') return 0;
            while (true) {
                int len = in.readInt();
                byte[] type = new byte[4];
                in.readFully(type);
                String t = new String(type, java.nio.charset.StandardCharsets.US_ASCII);
                if (t.equals("PLTE")) return len / 3;
                if (t.equals("IDAT") || t.equals("IEND")) return 0;
                in.skipBytes(len + 4);
            }
        } catch (java.io.IOException e) {
            return 0;
        }
    }

    /**
     * Para una imagen indexada abierta con {@link #open}: pasa el dibujo a editarse indexado. Vuelve a leer los índices
     * de cada píxel para respetarlos aunque la paleta tenga colores repetidos.
     */
    public static void applyIndexed(Project p, File f, nanoimagen.editor.IndexOps ops) throws IOException {
        BufferedImage bi = ImageIO.read(f);
        if (bi == null || !(bi.getColorModel() instanceof IndexColorModel)) throw new IOException("La imagen no está indexada");
        int[] out = paletteOf(f, (IndexColorModel) bi.getColorModel());
        int[] pal = nanoimagen.model.Indexing.uniquify(out);
        int[] px = p.frames.get(0).layers.get(0).px;
        for (int y = 0; y < bi.getHeight(); y++) {
            for (int x = 0; x < bi.getWidth(); x++) {
                int k = bi.getRaster().getSample(x, y, 0);
                px[y * p.w + x] = k < pal.length ? pal[k] : 0;
            }
        }
        ops.enter(out);
    }

    private static Project fromImages(List<BufferedImage> imgs, List<Integer> delays) {
        int w = 1, h = 1;
        for (BufferedImage b : imgs) {
            w = Math.max(w, b.getWidth());
            h = Math.max(h, b.getHeight());
        }
        Project p = new Project(w, h, 0, false);
        for (int i = 0; i < imgs.size(); i++) {
            BufferedImage b = imgs.get(i);
            FrameData fr = new FrameData();
            if (i < delays.size()) fr.delayMs = Math.max(20, delays.get(i));
            Layer l = new Layer("Capa 1", w, h, 0);
            int[] argb = b.getRGB(0, 0, b.getWidth(), b.getHeight(), null, 0, b.getWidth());
            for (int y = 0; y < b.getHeight(); y++) System.arraycopy(argb, y * b.getWidth(), l.px, y * w, b.getWidth());
            fr.layers.add(l);
            p.frames.add(fr);
        }
        return p;
    }

    /** GIF animado: reconstruye cada fotograma completo respetando posición y método de descarte. */
    private static Project importGif(File f) throws IOException {
        Iterator<ImageReader> it = ImageIO.getImageReadersByFormatName("gif");
        if (!it.hasNext()) return null;
        ImageReader rd = it.next();
        try (ImageInputStream in = ImageIO.createImageInputStream(f)) {
            rd.setInput(in, false);
            int n = rd.getNumImages(true);
            if (n < 2) return null;
            int sw = 0, sh = 0;
            try {
                IIOMetadataNode root = (IIOMetadataNode) rd.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0");
                IIOMetadataNode lsd = (IIOMetadataNode) root.getElementsByTagName("LogicalScreenDescriptor").item(0);
                sw = Integer.parseInt(lsd.getAttribute("logicalScreenWidth"));
                sh = Integer.parseInt(lsd.getAttribute("logicalScreenHeight"));
            } catch (Exception ignored) {
                // se usa el tamaño del primer fotograma
            }
            if (sw <= 0 || sh <= 0) {
                BufferedImage first = rd.read(0);
                sw = first.getWidth();
                sh = first.getHeight();
            }
            BufferedImage canvas = new BufferedImage(sw, sh, BufferedImage.TYPE_INT_ARGB);
            List<BufferedImage> frames = new ArrayList<>();
            List<Integer> delays = new ArrayList<>();
            BufferedImage previous = null;
            for (int i = 0; i < n; i++) {
                BufferedImage fr = rd.read(i);
                int left = 0, top = 0, delay = 100;
                String disposal = "none";
                try {
                    IIOMetadataNode root = (IIOMetadataNode) rd.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                    IIOMetadataNode id = (IIOMetadataNode) root.getElementsByTagName("ImageDescriptor").item(0);
                    left = Integer.parseInt(id.getAttribute("imageLeftPosition"));
                    top = Integer.parseInt(id.getAttribute("imageTopPosition"));
                    IIOMetadataNode gce = (IIOMetadataNode) root.getElementsByTagName("GraphicControlExtension").item(0);
                    delay = Integer.parseInt(gce.getAttribute("delayTime")) * 10;
                    disposal = gce.getAttribute("disposalMethod");
                } catch (Exception ignored) {
                    // valores por defecto
                }
                if ("restoreToPrevious".equals(disposal)) previous = copyOf(canvas);
                Graphics2D g = canvas.createGraphics();
                g.drawImage(fr, left, top, null);
                g.dispose();
                frames.add(copyOf(canvas));
                delays.add(delay <= 0 ? 100 : delay);
                if ("restoreToBackgroundColor".equals(disposal)) {
                    Graphics2D c = canvas.createGraphics();
                    c.setComposite(AlphaComposite.Clear);
                    c.fillRect(left, top, fr.getWidth(), fr.getHeight());
                    c.dispose();
                } else if ("restoreToPrevious".equals(disposal) && previous != null) {
                    canvas = copyOf(previous);
                }
            }
            return fromImages(frames, delays);
        } finally {
            rd.dispose();
        }
    }

    private static BufferedImage copyOf(BufferedImage src) {
        BufferedImage c = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = c.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return c;
    }
}
