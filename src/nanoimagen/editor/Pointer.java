package nanoimagen.editor;

import java.util.ArrayList;
import java.util.List;

import nanoimagen.model.Project;

/** Ratón sobre el lienzo: pintar, formas, selecciones, cuentagotas, lupa, mover vista y tiradores de tamaño. */
public final class Pointer {
    public static final int NONE = 0, PAINT = 1, PAN = 2, RESIZE = 3;

    private final Editor ed;

    /** Qué se está arrastrando ahora (NONE, PAINT, PAN o RESIZE) y con qué botón. */
    public int drag = NONE, button;
    /** Tirador de tamaño y tamaño propuesto (en píxeles). */
    public int handle, rw, rh;
    /** Inicio y último punto del trazo (en píxeles de imagen). */
    public int sx, sy, lx, ly;
    /** Operación de selección: 0 reemplaza, 1 suma (Shift), 2 resta (Ctrl). */
    public int selOp;
    /** Posición de pantalla del inicio del paneo y esquinas del rectángulo de la lupa. */
    public int panX, panY, zx, zy, zx2, zy2;
    public boolean spraying;
    public final List<int[]> lasso = new ArrayList<>();
    private int[] base;
    // herramienta Mover: qué se hace con el arrastre (mover, escalar, girar o mover el punto de giro)
    private static final int M_NONE = 0, M_MOVE = 1, M_ROT = 2, M_PIVOT = 3, M_SCALE = 4;
    private int mvMode = M_NONE, pressX, pressY, hnd;
    private int[] sbox;
    private double pivX0, pivY0;
    private boolean lifted;
    private double rotA0;
    public Pointer(Editor ed) { this.ed = ed; }

    private int col() { return button == 3 ? ed.secondary : ed.primary; }

    public void press(int x, int y, int btn, boolean shift, boolean ctrl) {
        ViewPort v = ed.view;
        ed.mx = x;
        ed.my = y;
        ed.need();
        ed.playing = false;
        if (btn == 2) { drag = PAN; button = 2; panX = x; panY = y; return; }
        if (btn != 1 && btn != 3) return;
        int hd = btn == 1 ? v.handleAt(x, y) : 0;
        if (hd != 0) { drag = RESIZE; button = 1; handle = hd; rw = ed.proj.w; rh = ed.proj.h; return; }
        if (ed.tool == Tool.ZOOM) {
            if (btn == 3) { v.zoomStep(x, y, -1); return; }
            drag = PAINT;
            button = 1;
            zx = zx2 = x;
            zy = zy2 = y;
            return;
        }
        int ix = v.toX(x), iy = v.toY(y);
        button = btn;
        sx = lx = ix;
        sy = ly = iy;
        ed.hx = ix;
        ed.hy = iy;
        selOp = shift ? 1 : (ctrl ? 2 : 0);
        if (ed.tool != Tool.MOVE) ed.modMode = false;
        if (ed.tool.paints && !ed.layer().visible) { ed.toast("La capa está oculta: actívala para dibujar"); return; }
        if (ed.tool.paints && ed.tool != Tool.MOVE) reach(ix, iy, ix, iy);
        Raster r = ed.painter.bind();
        History h = ed.history;
        switch (ed.tool) {
            case PENCIL: h.beginPaint(); r.stamp(ix, iy, col()); ed.painter.changed(); drag = PAINT; break;
            case ERASER: h.beginPaint(); r.stamp(ix, iy, ed.eraseColor()); ed.painter.changed(); drag = PAINT; break;
            case SPRAY: h.beginPaint(); spraying = true; drag = PAINT; break;
            case FILL: h.beginPaint(); r.fill(ix, iy, col()); ed.painter.changed(); h.endPaint(); break;
            case PICKER: pick(ix, iy, btn); break;
            case LINE: case RECT: case ELLIPSE: case TRIANGLE:
                h.beginPaint();
                base = ed.layer().px.clone();
                drag = PAINT;
                shape(ix, iy, shift);
                break;
            case SEL_RECT: case SEL_FREE:
                drag = PAINT;
                lasso.clear();
                lasso.add(new int[]{ix, iy});
                break;
            case WAND: wand(ix, iy); break;
            case MOVE: pressMove(x, y, ix, iy, btn); break;
            case CUSTOM:
                if (ed.activeExtension != null) { drag = PAINT; ed.activeExtension.press(ed, ix, iy, btn); }
                break;
            default: break;
        }
    }

    public void drag(int x, int y, boolean shift) {
        ViewPort v = ed.view;
        ed.mx = x;
        ed.my = y;
        ed.hx = v.toX(x);
        ed.hy = v.toY(y);
        ed.need();
        if (drag == PAN) { v.pan(x - panX, y - panY); panX = x; panY = y; return; }
        if (drag == RESIZE) {
            if (handle == 1 || handle == 3) rw = CanvasSize.snapToBlocks((x - v.ox) / (double) v.zoom);
            if (handle == 2 || handle == 3) rh = CanvasSize.snapToBlocks((y - v.oy) / (double) v.zoom);
            return;
        }
        if (drag != PAINT) return;
        int ix = ed.hx, iy = ed.hy;
        if (ed.tool.paints && ed.tool != Tool.MOVE) reach(Math.min(lx, ix), Math.min(ly, iy), Math.max(lx, ix), Math.max(ly, iy));
        if (base != null && (ed.tool == Tool.LINE || ed.tool == Tool.RECT || ed.tool == Tool.ELLIPSE || ed.tool == Tool.TRIANGLE)) {
            reach(Math.min(sx, ix), Math.min(sy, iy), Math.max(sx, ix), Math.max(sy, iy));
        }
        Raster r = ed.painter.bind();
        switch (ed.tool) {
            case PENCIL: r.line(lx, ly, ix, iy, col()); ed.painter.changed(); break;
            case ERASER: r.line(lx, ly, ix, iy, ed.eraseColor()); ed.painter.changed(); break;
            case LINE: case RECT: case ELLIPSE: case TRIANGLE:
                System.arraycopy(base, 0, ed.layer().px, 0, base.length);
                shape(ix, iy, shift);
                break;
            case SEL_FREE: lasso.add(new int[]{ix, iy}); break;
            case ZOOM: zx2 = x; zy2 = y; break;
            case MOVE: dragMove(x, y, ix, iy, shift); break;
            case CUSTOM: if (ed.activeExtension != null) ed.activeExtension.drag(ed, ix, iy); break;
            default: break;
        }
        lx = ix;
        ly = iy;
    }

    public void release(int x, int y, int btn) {
        if (drag == NONE || btn != button) return;
        int d = drag;
        drag = NONE;
        spraying = false;
        ed.need();
        if (d == PAN) return;
        if (d == RESIZE) { ed.canvas.resizeTo(rw, rh); return; }
        switch (ed.tool) {
            case ZOOM: ed.view.zoomToRect(zx, zy, zx2, zy2); break;
            case MOVE: releaseMove(); break;
            case SEL_RECT: ed.selection.selectRect(sx, sy, lx, ly, selOp); break;
            case SEL_FREE: ed.selection.selectPolygon(lasso, selOp); lasso.clear(); break;
            case CUSTOM: if (ed.activeExtension != null) ed.activeExtension.release(ed, lx, ly); break;
            default: ed.history.endPaint(); base = null; break;
        }
    }

    private double fx(int sx) { return (sx - ed.view.ox) / (double) ed.view.zoom; }

    private double fy(int sy) { return (sy - ed.view.oy) / (double) ed.view.zoom; }

    private static double half(double v) { return Math.rint(v * 2) / 2.0; }

    private boolean onSelection(int ix, int iy) {
        int wi = ed.proj.widx(ix, iy);
        return ed.sel != null && wi >= 0 && ed.sel[wi];
    }

    /** Pantalla (x, y) del tirador id (0..7: esquinas y lados de la caja de la selección), o null. */
    public int[] handlePos(int id) {
        int[] b = ed.selection.box();
        if (b == null) return null;
        int hx = id % 3 - 1 + (id >= 4 ? 1 : 0), hy = 0;
        // ids: 0 TL, 1 T, 2 TR, 3 L, 4 R, 5 BL, 6 B, 7 BR
        int[][] d = {{-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}, {1, 1}};
        hx = d[id][0];
        hy = d[id][1];
        double x = hx < 0 ? b[0] : hx > 0 ? b[2] : (b[0] + b[2]) / 2.0, y = hy < 0 ? b[1] : hy > 0 ? b[3] : (b[1] + b[3]) / 2.0;
        return new int[]{ed.view.ox + (int) Math.round(x * ed.view.zoom), ed.view.oy + (int) Math.round(y * ed.view.zoom), hx, hy};
    }

    private void pressMove(int x, int y, int ix, int iy, int btn) {
        mvMode = M_NONE;
        lifted = false;
        if (ed.sel == null) return;
        pressX = x;
        pressY = y;
        if (ed.modifyActive()) {
            double sx = ed.view.ox + ed.pivX * ed.view.zoom, sy = ed.view.oy + ed.pivY * ed.view.zoom;
            drag = PAINT;
            if (btn == 3) {                                       // clic derecho: girar alrededor del punto
                mvMode = M_ROT;
                rotA0 = Math.atan2(fy(y) - ed.pivY, fx(x) - ed.pivX);
                return;
            }
            if (Math.hypot(x - sx, y - sy) <= 7) { mvMode = M_PIVOT; return; }
            for (int id = 0; id < 8; id++) {
                int[] h = handlePos(id);
                if (h != null && Math.abs(x - h[0]) <= 7 && Math.abs(y - h[1]) <= 7) {
                    mvMode = M_SCALE;
                    hnd = id;
                    sbox = ed.selection.box().clone();
                    return;
                }
            }
            if (onSelection(ix, iy)) { mvMode = M_MOVE; pivX0 = ed.pivX; pivY0 = ed.pivY; return; }
            drag = NONE;
        } else if (btn == 1 && onSelection(ix, iy)) {
            mvMode = M_MOVE;
            drag = PAINT;
        }
    }

    private void dragMove(int x, int y, int ix, int iy, boolean shift) {
        switch (mvMode) {
            case M_MOVE:
                if (!lifted && (ix != sx || iy != sy)) { ed.selection.lift(); lifted = true; }
                if (lifted) {
                    ed.selection.moveTo(ix - sx, iy - sy);
                    if (ed.modMode) { ed.pivX = pivX0 + ix - sx; ed.pivY = pivY0 + iy - sy; }
                }
                break;
            case M_PIVOT:
                ed.pivX = half(fx(x));
                ed.pivY = half(fy(y));
                break;
            case M_ROT:
                if (!lifted && Math.hypot(x - pressX, y - pressY) > 3) { ed.selection.lift(); lifted = true; }
                if (lifted) {
                    double a = Math.atan2(fy(y) - ed.pivY, fx(x) - ed.pivX) - rotA0;
                    if (shift) a = Math.rint(a / (Math.PI / 12)) * (Math.PI / 12);
                    ed.rotAngle = a;
                    ed.selection.rotateTo(a, ed.pivX, ed.pivY);
                }
                break;
            case M_SCALE:
                if (!lifted && Math.hypot(x - pressX, y - pressY) > 3) { ed.selection.lift(); lifted = true; }
                if (lifted) scaleDrag(x, y, shift);
                break;
            default: break;
        }
    }

    /** Escala lo levantado: el lado o esquina opuestos al tirador quedan fijos; pasar de ellos voltea. */
    private void scaleDrag(int x, int y, boolean shift) {
        int[] h = handlePos(hnd);
        int hx = h[2], hy = h[3];
        int W = sbox[2] - sbox[0], H = sbox[3] - sbox[1];
        int cx = (int) Math.rint(fx(x)), cy = (int) Math.rint(fy(y));
        int wn = W, hn = H, ax = sbox[0], ay = sbox[1];
        if (hx > 0) { wn = cx - sbox[0]; ax = sbox[0]; } else if (hx < 0) { wn = sbox[2] - cx; ax = sbox[2]; }
        if (hy > 0) { hn = cy - sbox[1]; ay = sbox[1]; } else if (hy < 0) { hn = sbox[3] - cy; ay = sbox[3]; }
        if (wn == 0) wn = 1;
        if (hn == 0) hn = 1;
        if (shift && hx != 0 && hy != 0) {                             // esquina con Mayús: proporcional
            double k = Math.max(Math.abs(wn) / (double) W, Math.abs(hn) / (double) H);
            wn = (wn < 0 ? -1 : 1) * Math.max(1, (int) Math.round(W * k));
            hn = (hn < 0 ? -1 : 1) * Math.max(1, (int) Math.round(H * k));
        }
        wn = Math.max(-4096, Math.min(4096, wn));
        hn = Math.max(-4096, Math.min(4096, hn));
        ed.scaleW = Math.abs(wn);
        ed.scaleH = Math.abs(hn);
        ed.selection.scaleTo(wn / (double) W, hn / (double) H, ax, ay);
    }

    private void releaseMove() {
        int m = mvMode;
        mvMode = M_NONE;
        base = null;
        switch (m) {
            case M_MOVE:
                if (lifted) ed.selection.drop(lx - sx, ly - sy);
                else if (ed.modMode) ed.selection.leaveModify();   // otro clic sobre la selección: vuelve a mover
                else ed.selection.enterModify();                   // un clic sobre la selección: modo modificar
                break;
            case M_ROT: case M_SCALE:
                if (lifted) ed.selection.dropRotate();
                ed.rotAngle = 0;
                ed.scaleW = ed.scaleH = 0;
                break;
            default: break;
        }
        lifted = false;
    }

    public void move(int x, int y) {
        ed.mx = x;
        ed.my = y;
        ed.hx = ed.view.toX(x);
        ed.hy = ed.view.toY(y);
        ed.need();
    }

    public void wheel(int x, int y, int rot) { ed.view.zoomStep(x, y, rot < 0 ? 1 : -1); }

    /** El spray sigue pintando mientras se mantiene pulsado aunque el ratón no se mueva. */
    public void tick() {
        if (drag == PAINT && spraying && ed.tool == Tool.SPRAY) {
            reach(ed.hx, ed.hy, ed.hx, ed.hy);
            ed.painter.bind();
            ed.painter.r.spray(ed.hx, ed.hy, col(), ed.painter.rnd);
            ed.painter.changed();
        }
    }

    /** Dibuja la forma activa entre (sx,sy) y (ix,iy) sobre la capa (ya restaurada desde base). */
    private void shape(int ix, int iy, boolean constrain) {
        int c1 = col(), c2 = button == 3 ? ed.primary : ed.secondary;
        int x1 = ix, y1 = iy;
        int dx = x1 - sx, dy = y1 - sy;
        if (constrain) {
            if (ed.tool == Tool.LINE) {
                if (Math.abs(dx) > 2 * Math.abs(dy)) y1 = sy;
                else if (Math.abs(dy) > 2 * Math.abs(dx)) x1 = sx;
                else { int m = Math.max(Math.abs(dx), Math.abs(dy)); x1 = sx + (dx < 0 ? -m : m); y1 = sy + (dy < 0 ? -m : m); }
            } else {
                int m = Math.max(Math.abs(dx), Math.abs(dy));
                x1 = sx + (dx < 0 ? -m : m);
                y1 = sy + (dy < 0 ? -m : m);
            }
        }
        Raster r = ed.painter.bind();
        int minx = Math.min(sx, x1), maxx = Math.max(sx, x1), miny = Math.min(sy, y1), maxy = Math.max(sy, y1);
        switch (ed.tool) {
            case LINE: r.line(sx, sy, x1, y1, c1); break;
            case RECT: r.rect(minx, miny, maxx, maxy, ed.shapeMode, c1, c2); break;
            case ELLIPSE: r.ellipse(minx, miny, maxx, maxy, ed.shapeMode, c1, c2); break;
            case TRIANGLE: r.triangle(minx, miny, maxx, maxy, ed.shapeMode, c1, c2); break;
            default: break;
        }
        ed.painter.changed();
    }

    /** El mundo crece para que quepa lo que se va a pintar en este rectángulo (con el margen de la brocha). */
    private void reach(int x0, int y0, int x1, int y1) {
        if (ed.tile || (ed.proj.widx(x0, y0) >= 0 && ed.proj.widx(x1, y1) >= 0)) return;
        int pad = ed.tool == Tool.SPRAY ? ed.size * 2 + 3 : ed.size + 1;
        ed.growTo(x0 - pad, y0 - pad, x1 + pad, y1 + pad);
    }

    /** El mundo creció durante un trazo: lo guardado se recoloca. */
    void onGrow(nanoimagen.model.Project.Grow g) {
        if (base != null) base = g.px(base, ed.eraseColor());
    }

    private void pick(int ix, int iy, int btn) {
        int wi = ed.proj.widx(ix, iy);
        if (wi < 0) return;
        int c = ed.frame().world(ed.proj)[wi];
        if (btn == 3) ed.secondary = c;
        else ed.primary = c;
        ed.need();
    }

    private void wand(int ix, int iy) {
        Project p = ed.proj;
        if (p.widx(ix, iy) < 0) return;
        boolean[] m = Raster.wand(ed.layer().px, p.ww, p.wh, ix + p.fx, iy + p.fy, ed.tol);
        ed.sel = Raster.combine(ed.sel, m, selOp);
        ed.need();
    }
}
