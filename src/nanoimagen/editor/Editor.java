package nanoimagen.editor;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import nanoimagen.model.FrameData;
import nanoimagen.model.Layer;
import nanoimagen.model.Project;

/**
 * Estado del documento abierto y punto de entrada a las operaciones de edición (cada una vive en su clase:
 * {@link History}, {@link LayerOps}, {@link FrameOps}, {@link Pointer}...). Todo se toca bajo {@link #lock}.
 */
public final class Editor {
    // ---------- documento ----------
    public final Object lock = new Object();
    public Project proj;
    /** Fotograma y capa actuales. */
    public int fi, li;
    /** Modo modificar de la selección (escalar con clic izquierdo, girar con clic derecho): se gira alrededor de (pivX, pivY), en coordenadas continuas del marco (esquina sup. izq. del píxel 0,0 = 0,0). */
    public boolean modMode;
    public double pivX, pivY, rotAngle;
    /** Mientras se escala: tamaño nuevo en píxeles (para mostrarlo). */
    public int scaleW, scaleH;
    /** ¿Se ve y se puede usar el modo modificar ahora mismo? */
    public boolean modifyActive() { return modMode && sel != null && tool == Tool.MOVE; }
    /** Fotogramas elegidos además del actual (selección múltiple en la línea de tiempo). */
    public final java.util.TreeSet<Integer> fsel = new java.util.TreeSet<>();
    /** Modificadores del último clic (los pone la entrada de ratón). */
    public boolean shiftHeld, ctrlHeld;
    private int fanchor;

    /** Fotogramas sobre los que actúan las operaciones "por fotograma": la selección, o solo el actual. */
    public java.util.List<Integer> selFrames() {
        java.util.TreeSet<Integer> s = new java.util.TreeSet<>();
        for (int i : fsel) if (i >= 0 && i < proj.frames.size()) s.add(i);
        s.add(fi);
        return new java.util.ArrayList<>(s);
    }

    /** Clic en un fotograma: normal = solo ese; Mayús = rango desde el último; Ctrl = añadir o quitar. */
    public void clickFrame(int i) {
        i = Math.max(0, Math.min(i, proj.frames.size() - 1));
        if (shiftHeld) {
            fsel.clear();
            for (int k = Math.min(fanchor, i); k <= Math.max(fanchor, i); k++) fsel.add(k);
        } else if (ctrlHeld) {
            java.util.List<Integer> cur = selFrames();
            fsel.clear();
            fsel.addAll(cur);
            fanchor = i;
            if (fsel.contains(i) && fsel.size() > 1) {      // quitar: el fotograma actual pasa a otro de los elegidos
                fsel.remove(i);
                frames.select(fsel.floor(i) != null ? fsel.floor(i) : fsel.first());
                return;
            }
            fsel.add(i);
        } else {
            fsel.clear();
            fanchor = i;
        }
        frames.select(i);
    }
    public File file;
    public boolean dirty;

    // ---------- herramientas y ajustes ----------
    public Tool tool = Tool.PENCIL;
    public int primary = 0xFF000000, secondary = 0xFFFFFFFF, slot = 0;
    /** Página de 16 colores que se ve en la paleta cuando hay más de 16 (dibujo indexado). */
    public int palPage;
    public int size = 1, shapeMode = 0, tol = 0, dither = 0;
    public boolean symH, symV;
    public boolean showPixelGrid = true, showBlockGrid = true;
    /** Modo mosaico: se ve el dibujo repetido y al pintar por un borde sale por el opuesto. */
    public boolean tile;
    /** Fotogramas fantasma: 0 apagado, 1 = uno antes y uno después, 2 = dos. */
    public int onion;

    // ---------- plugins ----------
    /** Botones y herramientas añadidos por plugins. */
    public final List<Extension> extensions = new ArrayList<>();
    /** La herramienta de plugin en uso cuando {@code tool == Tool.CUSTOM}. */
    public Extension activeExtension;

    // ---------- animación ----------
    public boolean playing;
    public long nextFrameAt;
    /** Etiqueta elegida para la vista previa (-1 = todos los fotogramas). */
    public int previewTag = -1;

    // ---------- selección y ratón ----------
    /** Máscara de selección (null = sin selección). */
    public boolean[] sel;
    public int mx, my, hx = -1, hy = -1;

    // ---------- aviso temporal y redibujado ----------
    public String msg = "";
    private long msgUntil;
    public volatile boolean needRedraw = true;
    private long lastPrev, lastAnt;

    /** Acciones de la aplicación (guardar, abrir...) que pide el teclado. Las pone App. */
    public AppCommands commands;

    // ---------- piezas del editor ----------
    public final History history = new History(this);
    public final Painter painter = new Painter(this);
    public final ViewPort view;
    public final LayerOps layers = new LayerOps(this);
    public final FrameOps frames = new FrameOps(this);
    public final TagOps tags = new TagOps(this);
    public final CelOps cels = new CelOps(this);
    public final Selection selection = new Selection(this);
    public final Clipboard clipboard = new Clipboard(this);
    public final Transforms transforms = new Transforms(this);
    public final PaletteOps palette = new PaletteOps(this);
    public final IndexOps indexing = new IndexOps(this);
    public final CanvasSize canvas = new CanvasSize(this);
    public final Reference ref = new Reference();
    public final Pointer pointer = new Pointer(this);
    public final Keys keys = new Keys(this);

    /** @param areaX,areaY,areaW,areaH zona de la pantalla donde se dibuja el lienzo */
    public Editor(Project p, int areaX, int areaY, int areaW, int areaH) {
        view = new ViewPort(this, areaX, areaY, areaW, areaH);
        install(p, null);
    }

    public void need() { needRedraw = true; }

    public void toast(String s) {
        msg = s;
        msgUntil = System.currentTimeMillis() + 4000;
        need();
    }

    /** Número de colores de la paleta que se está usando (16, o los de la paleta indexada). */
    public int palSize() { return proj.indexed() ? proj.indexPal.length : 16; }

    public int palColor(int i) { return proj.indexed() ? proj.indexPal[i] : proj.palette[i]; }

    public FrameData frame() { return proj.frames.get(fi); }

    public Layer layer() { return frame().layers.get(li); }

    /** La goma pinta el color del lienzo en la capa inferior y transparente en las demás. */
    public int eraseColor() { return li == 0 ? proj.bg : 0; }

    /** Elige una herramienta de plugin. */
    public void selectExtension(Extension e) {
        activeExtension = e;
        tool = Tool.CUSTOM;
        need();
    }

    /**
     * Se asegura de que el mundo cubra el rectángulo (coordenadas del marco). Si hay que agrandarlo, recoloca todo lo que
     * depende de él (selección, trazos en curso). Devuelve false si no cabe (límite de tamaño).
     */
    public boolean growTo(int x0, int y0, int x1, int y1) {
        Project.Grow g = proj.grow(x0, y0, x1, y1);
        if (g != null) {
            sel = g.mask(sel);
            selection.onGrow(g);
            pointer.onGrow(g);
            need();
        }
        return proj.widx(x0, y0) >= 0 && proj.widx(x1, y1) >= 0;
    }

    /** Marca todos los fotogramas para volver a aplanarlos y pide dibujar. */
    public void touch() {
        for (FrameData f : proj.frames) f.dirty = true;
        need();
    }

    /** Empieza a trabajar con un dibujo nuevo o recién abierto. */
    public void install(Project p, File f) {
        proj = p;
        fi = 0;
        li = p.frames.get(0).layers.size() - 1;
        history.clear();
        sel = null;
        file = f;
        dirty = false;
        playing = false;
        slot = 0;
        palPage = 0;
        for (FrameData fr : p.frames) fr.dirty = true;
        view.fit();
        need();
    }

    /** Llamado ~60 veces por segundo por el hilo de dibujo. */
    public void tick() {
        long now = System.currentTimeMillis();
        pointer.tick();
        frames.tickPlayback(now);
        if (proj.frames.size() > 1 && now / 50 != lastPrev) { lastPrev = now / 50; need(); }
        if (sel != null && now / 120 != lastAnt) { lastAnt = now / 120; need(); }
        if (msgUntil != 0 && now > msgUntil) {
            msg = "";
            msgUntil = 0;
            need();
        }
    }
}
