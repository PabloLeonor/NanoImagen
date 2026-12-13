package nanoimagen.editor;

import nanoimagen.model.Project;

/** Zoom y desplazamiento del lienzo, y conversión entre píxeles de pantalla y de imagen. */
public final class ViewPort {
    private static final int MAX_ZOOM = 64, MARGIN = 56;

    private final Editor ed;
    /** Zona de la pantalla donde se dibuja el lienzo. */
    public final int areaX, areaY, areaW, areaH;
    public int zoom = 8, ox, oy;

    public ViewPort(Editor ed, int areaX, int areaY, int areaW, int areaH) {
        this.ed = ed;
        this.areaX = areaX;
        this.areaY = areaY;
        this.areaW = areaW;
        this.areaH = areaH;
    }

    /** Ajusta el zoom para que el dibujo quepa entero y lo centra. */
    public void fit() {
        Project p = ed.proj;
        int zw = (areaW - MARGIN) / p.w, zh = (areaH - MARGIN) / p.h;
        zoom = Math.max(1, Math.min(MAX_ZOOM, Math.min(zw, zh)));
        ox = areaX + (areaW - p.w * zoom) / 2;
        oy = areaY + (areaH - p.h * zoom) / 2;
        ed.need();
    }

    public boolean fits(int w, int h) { return w * zoom <= areaW - MARGIN && h * zoom <= areaH - MARGIN; }

    public void zoomAt(int x, int y, int nz) {
        nz = Math.max(1, Math.min(MAX_ZOOM, nz));
        if (nz == zoom) return;
        double ix = (x - ox) / (double) zoom, iy = (y - oy) / (double) zoom;
        zoom = nz;
        ox = (int) Math.round(x - ix * zoom);
        oy = (int) Math.round(y - iy * zoom);
        ed.need();
    }

    public void zoomStep(int x, int y, int dir) {
        int step = Math.max(1, zoom / 4);
        zoomAt(x, y, zoom + dir * step);
    }

    /** Zoom alrededor del centro de la zona del lienzo. */
    public void zoomCenter(int dir) { zoomStep(areaX + areaW / 2, areaY + areaH / 2, dir); }

    public void pan(int dx, int dy) {
        ox += dx;
        oy += dy;
        ed.need();
    }

    /** Lupa: un clic acerca; arrastrar un rectángulo ajusta el zoom a esa zona (como Flash). */
    public void zoomToRect(int zx, int zy, int zx2, int zy2) {
        int x0 = Math.min(zx, zx2), y0 = Math.min(zy, zy2), w = Math.abs(zx2 - zx), h = Math.abs(zy2 - zy);
        if (w < 6 && h < 6) { zoomStep(zx, zy, 1); return; }
        double ix0 = (x0 - ox) / (double) zoom, iy0 = (y0 - oy) / (double) zoom;
        double iw = Math.max(1, w / (double) zoom), ih = Math.max(1, h / (double) zoom);
        int nz = (int) Math.floor(Math.min(areaW / iw, areaH / ih));
        zoom = Math.max(1, Math.min(MAX_ZOOM, nz));
        ox = (int) Math.round(areaX + areaW / 2.0 - (ix0 + iw / 2) * zoom);
        oy = (int) Math.round(areaY + areaH / 2.0 - (iy0 + ih / 2) * zoom);
        ed.need();
    }

    public int toX(int sx) { return Math.floorDiv(sx - ox, zoom); }

    public int toY(int sy) { return Math.floorDiv(sy - oy, zoom); }

    public boolean inImage(int x, int y) { return x >= 0 && y >= 0 && x < ed.proj.w && y < ed.proj.h; }

    /** Tiradores para cambiar el tamaño: 1 = derecha, 2 = abajo, 3 = esquina. Devuelve {x, y, w, h}. */
    public int[] handleRect(int id) {
        Project p = ed.proj;
        int rx = ox + p.w * zoom, by = oy + p.h * zoom;
        switch (id) {
            case 1: return new int[]{rx + 4, oy + p.h * zoom / 2 - 6, 12, 12};
            case 2: return new int[]{ox + p.w * zoom / 2 - 6, by + 4, 12, 12};
            default: return new int[]{rx + 4, by + 4, 12, 12};
        }
    }

    /** Tirador bajo el punto (x, y), o 0 si no hay ninguno. */
    public int handleAt(int x, int y) {
        for (int id = 1; id <= 3; id++) {
            int[] h = handleRect(id);
            if (x >= h[0] && y >= h[1] && x < h[0] + h[2] && y < h[1] + h[3]) return id;
        }
        return 0;
    }
}
