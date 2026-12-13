package nanoimagen.ui;

/** Medidas de la ventana y de sus zonas (en píxeles). */
public final class Layout {
    private Layout() {}

    public static final int W = 1280, H = 800, TOP = 38, LEFT = 160, RIGHT = 224, BOTTOM = 256, STATUS = 24;
    /** Línea de tiempo (capas x fotogramas), debajo del lienzo y del panel derecho. */
    public static final int TL_X = LEFT, TL_Y = H - STATUS - BOTTOM, TL_W = W - LEFT, TL_H = BOTTOM;
    /** Zona del lienzo. */
    public static final int CV_X = LEFT, CV_Y = TOP, CV_W = W - LEFT - RIGHT, CV_H = H - TOP - BOTTOM - STATUS;
}
