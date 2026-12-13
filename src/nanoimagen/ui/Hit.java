package nanoimagen.ui;

/** Zona pulsable de la interfaz (se registra al dibujar, en cada fotograma). */
public final class Hit {
    public int x, y, w, h;
    public Runnable left, right, dbl;
    /** Texto de ayuda; las pruebas automáticas usan marcas como "@capa2" para localizar zonas. */
    public String tip;

    public boolean contains(int px, int py) { return px >= x && py >= y && px < x + w && py < y + h; }
}
