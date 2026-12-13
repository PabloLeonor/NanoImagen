package nanoimagen.io;

import java.util.ArrayList;
import java.util.List;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Pix;
import nanoimagen.model.Project;

/** Formato propio .nano (con capas, fotogramas, etiquetas y paleta). */
public final class NanoFile {
    private NanoFile() {}

    private static final int MAGIC = 0x4E414E4F; // "NANO"
    private static final int VERSION = 4;

    public static void save(Project p, File f) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new BufferedOutputStream(new FileOutputStream(f))))) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeInt(p.w);
            out.writeInt(p.h);
            out.writeInt(p.bg);
            out.writeInt(p.ww);
            out.writeInt(p.wh);
            out.writeInt(p.fx);
            out.writeInt(p.fy);
            out.writeBoolean(p.paletteLocked);
            for (int c : p.palette) out.writeInt(c);
            // las capas son las mismas en todos los fotogramas: sus propiedades se guardan una vez
            FrameData first = p.frames.get(0);
            out.writeInt(first.layers.size());
            for (Layer l : first.layers) {
                out.writeUTF(l.name);
                out.writeBoolean(l.visible);
                out.writeInt(l.opacity);
                out.writeInt(l.blend);
            }
            // píxeles: cada array distinto una vez (las celdas enlazadas apuntan al mismo)
            java.util.IdentityHashMap<int[], Integer> ids = new java.util.IdentityHashMap<>();
            List<int[]> arrays = new ArrayList<>();
            for (FrameData fr : p.frames) {
                for (Layer l : fr.layers) {
                    if (!ids.containsKey(l.px)) { ids.put(l.px, arrays.size()); arrays.add(l.px); }
                }
            }
            out.writeInt(arrays.size());
            for (int[] a : arrays) {
                ByteBuffer bb = ByteBuffer.allocate(a.length * 4);
                bb.asIntBuffer().put(a);
                out.write(bb.array());
            }
            out.writeInt(p.frames.size());
            for (FrameData fr : p.frames) {
                out.writeInt(fr.delayMs);
                for (Layer l : fr.layers) out.writeInt(ids.get(l.px));
            }
            out.writeInt(p.tags.size());
            for (Project.Tag t : p.tags) {
                out.writeUTF(t.name);
                out.writeInt(t.from);
                out.writeInt(t.to);
            }
            out.writeBoolean(p.indexed());
            if (p.indexed()) {
                out.writeInt(p.indexOut.length);
                for (int c : p.indexOut) out.writeInt(c);
            }
        }
    }

    public static Project load(File f) throws IOException {
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(new BufferedInputStream(new FileInputStream(f))))) {
            if (in.readInt() != MAGIC) throw new IOException("No es un archivo de Nano imagen");
            int ver = in.readInt();
            if (ver > VERSION) throw new IOException("Archivo de una versión más nueva (" + ver + ")");
            int w = in.readInt(), h = in.readInt(), bg = in.readInt();
            if (w < 1 || h < 1 || w > 8192 || h > 8192 || (long) w * h > 64_000_000L) throw new IOException("Tamaño no válido");
            Project p = new Project(w, h, bg, false);
            if (ver >= 4) {
                p.ww = in.readInt();
                p.wh = in.readInt();
                p.fx = in.readInt();
                p.fy = in.readInt();
                if (p.ww < w || p.wh < h || p.ww > Project.MAX_WORLD || p.wh > Project.MAX_WORLD || p.fx < 0 || p.fy < 0
                        || p.fx + w > p.ww || p.fy + h > p.wh) throw new IOException("Tamaño no válido");
            }
            p.paletteLocked = in.readBoolean();
            for (int i = 0; i < p.palette.length; i++) p.palette[i] = in.readInt();
            if (ver >= 4) {
                int nl = in.readInt();
                if (nl < 1 || nl > 1000) throw new IOException("Número de capas no válido");
                List<Layer> proto = new ArrayList<>();
                for (int j = 0; j < nl; j++) {
                    Layer l = new Layer(in.readUTF(), 0, 0, 0);
                    l.visible = in.readBoolean();
                    l.opacity = Math.max(0, Math.min(255, in.readInt()));
                    l.blend = Math.max(0, Math.min(Pix.BLEND_NAMES.length - 1, in.readInt()));
                    proto.add(l);
                }
                int na = in.readInt();
                if (na < 0 || na > 1_000_000) throw new IOException("Datos no válidos");
                List<int[]> arrays = new ArrayList<>();
                for (int i = 0; i < na; i++) {
                    byte[] raw = new byte[p.ww * p.wh * 4];
                    in.readFully(raw);
                    int[] a = new int[p.ww * p.wh];
                    ByteBuffer.wrap(raw).asIntBuffer().get(a);
                    arrays.add(a);
                }
                int nf = in.readInt();
                for (int i = 0; i < nf; i++) {
                    FrameData fr = new FrameData();
                    fr.delayMs = in.readInt();
                    for (int j = 0; j < nl; j++) {
                        int id = in.readInt();
                        if (id < 0 || id >= arrays.size()) throw new IOException("Datos no válidos");
                        Layer l = new Layer(proto.get(j).name, 0, 0, 0);
                        l.copyProps(proto.get(j));
                        l.px = arrays.get(id);
                        l.ww = p.ww; l.wh = p.wh; l.fx = p.fx; l.fy = p.fy;
                        fr.layers.add(l);
                    }
                    p.frames.add(fr);
                }
            } else {
                int nf = in.readInt();
                for (int i = 0; i < nf; i++) {
                    FrameData fr = new FrameData();
                    fr.delayMs = in.readInt();
                    int nl = in.readInt();
                    for (int j = 0; j < nl; j++) {
                        Layer l = new Layer(in.readUTF(), 0, 0, 0);
                        l.visible = in.readBoolean();
                        if (ver >= 2) {
                            l.opacity = Math.max(0, Math.min(255, in.readInt()));
                            l.blend = Math.max(0, Math.min(Pix.BLEND_NAMES.length - 1, in.readInt()));
                        }
                        byte[] raw = new byte[w * h * 4];
                        in.readFully(raw);
                        l.px = new int[w * h];
                        ByteBuffer.wrap(raw).asIntBuffer().get(l.px);
                        l.ww = w; l.wh = h;
                        fr.layers.add(l);
                    }
                    if (fr.layers.isEmpty()) fr.layers.add(new Layer("Capa 1", w, h, bg));
                    p.frames.add(fr);
                }
                // en los archivos viejos cada fotograma tenía sus capas: ahora son comunes, se igualan al máximo
                int max = 0;
                for (FrameData fr : p.frames) max = Math.max(max, fr.layers.size());
                for (FrameData fr : p.frames) {
                    while (fr.layers.size() < max) fr.layers.add(new Layer("Capa " + (fr.layers.size() + 1), w, h, 0));
                }
                for (int j = 0; j < max; j++) {
                    Layer proto = null;
                    for (FrameData fr : p.frames) { if (fr.layers.get(j).name != null) { proto = fr.layers.get(j); break; } }
                    for (FrameData fr : p.frames) if (proto != null) fr.layers.get(j).copyProps(proto);
                }
            }
            if (p.frames.isEmpty()) p.frames.add(p.blankFrame());
            if (ver >= 2) {
                int nt = in.readInt();
                for (int i = 0; i < nt && i < 10_000; i++) {
                    String name = in.readUTF();
                    int from = in.readInt(), to = in.readInt();
                    from = Math.max(0, Math.min(p.frames.size() - 1, from));
                    to = Math.max(from, Math.min(p.frames.size() - 1, to));
                    p.tags.add(new Project.Tag(name, from, to));
                }
            }
            if (ver >= 3 && in.readBoolean()) {
                int n = in.readInt();
                if (n < 1 || n > 256) throw new IOException("Paleta indexada no válida");
                int[] out = new int[n];
                for (int i = 0; i < n; i++) out[i] = in.readInt();
                p.indexOut = out;
                p.indexPal = nanoimagen.model.Indexing.uniquify(out);
            }
            return p;
        }
    }
}
