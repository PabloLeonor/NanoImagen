package nanoimagen.model;


/** Utilidades de color ARGB (0xAARRGGBB, alfa NO premultiplicado). */
public final class Pix {
    private Pix() {}

    /** Compone src sobre dst (operador "over"). */
    public static int over(int dst, int src) {
        int sa = src >>> 24;
        if (sa == 255) return src;
        if (sa == 0) return dst;
        int da = dst >>> 24;
        if (da == 0) return src;
        int ia = 255 - sa;
        int oa = sa + (da * ia + 127) / 255;
        int r = ((src >> 16 & 255) * sa * 255 + (dst >> 16 & 255) * da * ia) / (oa * 255);
        int g = ((src >> 8 & 255) * sa * 255 + (dst >> 8 & 255) * da * ia) / (oa * 255);
        int b = ((src & 255) * sa * 255 + (dst & 255) * da * ia) / (oa * 255);
        return oa << 24 | r << 16 | g << 8 | b;
    }

    /** Distancia entre dos colores: la mayor diferencia de canal (0..255), alfa incluido. */
    public static int dist(int a, int b) {
        int d = Math.abs((a >>> 24) - (b >>> 24));
        d = Math.max(d, Math.abs((a >> 16 & 255) - (b >> 16 & 255)));
        d = Math.max(d, Math.abs((a >> 8 & 255) - (b >> 8 & 255)));
        return Math.max(d, Math.abs((a & 255) - (b & 255)));
    }

    public static String hex(int c) {
        return String.format("#%08X", c);
    }

    /** Mezcla lineal de dos colores ARGB (t de 0 a 1). */
    public static int lerp(int a, int b, double t) {
        int r = 0;
        for (int sh = 0; sh <= 24; sh += 8) {
            int ca = a >>> sh & 255, cb = b >>> sh & 255;
            r |= (int) Math.round(ca + (cb - ca) * t) << sh;
        }
        return r;
    }

    /** Mezcla pasando por el tono (camino más corto por la rueda de color); el alfa se mezcla linealmente. */
    public static int lerpHsv(int a, int b, double t) {
        float[] ha = rgbToHsv(a), hb = rgbToHsv(b);
        float h0 = ha[0], h1 = hb[0];
        if (ha[1] == 0 || ha[2] == 0) h0 = h1;
        if (hb[1] == 0 || hb[2] == 0) h1 = h0;
        float dh = h1 - h0;
        if (dh > 0.5f) dh -= 1; else if (dh < -0.5f) dh += 1;
        float h = (float) (h0 + dh * t), s = (float) (ha[1] + (hb[1] - ha[1]) * t), v = (float) (ha[2] + (hb[2] - ha[2]) * t);
        int al = (int) Math.round((a >>> 24) + ((b >>> 24) - (a >>> 24)) * t);
        return al << 24 | hsvToRgb(h, s, v);
    }

    public static final String[] BLEND_NAMES = {"Normal", "Multiplicar", "Pantalla", "Aclarar", "Oscurecer"};

    private static int chan(int b, int s, int mode) {
        switch (mode) {
            case 1: return b * s / 255;
            case 2: return 255 - (255 - b) * (255 - s) / 255;
            case 3: return Math.max(b, s);
            case 4: return Math.min(b, s);
            default: return s;
        }
    }

    /** Compone src sobre dst con un modo de mezcla (0 normal, 1 multiplicar, 2 pantalla, 3 aclarar, 4 oscurecer) y opacidad 0..255. */
    public static int blend(int dst, int src, int mode, int opacity) {
        int sa = ((src >>> 24) * opacity + 127) / 255;
        if (sa == 0) return dst;
        int da = dst >>> 24;
        if (mode != 0 && da != 0) {
            int r = chan(dst >> 16 & 255, src >> 16 & 255, mode), g = chan(dst >> 8 & 255, src >> 8 & 255, mode),
                    b = chan(dst & 255, src & 255, mode);
            r = ((src >> 16 & 255) * (255 - da) + r * da) / 255;
            g = ((src >> 8 & 255) * (255 - da) + g * da) / 255;
            b = ((src & 255) * (255 - da) + b * da) / 255;
            return over(dst, sa << 24 | r << 16 | g << 8 | b);
        }
        return over(dst, sa << 24 | (src & 0xFFFFFF));
    }

    /** Color RGB (sin alfa) a {tono, saturación, valor}, todo entre 0 y 1. */
    public static float[] rgbToHsv(int c) {
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        float mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b)), d = mx - mn, h;
        if (d == 0) h = 0;
        else if (mx == r) h = ((g - b) / d + 6) % 6;
        else if (mx == g) h = (b - r) / d + 2;
        else h = (r - g) / d + 4;
        return new float[]{h / 6f, mx == 0 ? 0 : d / mx, mx};
    }

    public static int hsvToRgb(float h, float s, float v) {
        float hh = (h - (float) Math.floor(h)) * 6f;
        int i = (int) hh;
        float f = hh - i, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float r, g, b;
        switch (i) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }
}
