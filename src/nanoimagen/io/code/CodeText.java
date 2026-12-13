package nanoimagen.io.code;

/** Utilidades de texto comunes a los exportadores de código. */
public final class CodeText {
    private CodeText() {}

    /** Identificador válido: letras, dígitos y guion bajo; no empieza por dígito. */
    public static String ident(String s) {
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) sb.append(Character.isLetterOrDigit(ch) && ch < 128 ? ch : '_');
        if (sb.length() == 0 || Character.isDigit(sb.charAt(0))) sb.insert(0, "img_");
        return sb.toString();
    }

    public static String pascal(String s) {
        String id = ident(s);
        return Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }

    public static String hex8(int c) { return String.format("0x%08X", c); }

    /** Lista numérica con 12 valores por línea. */
    public static String list(int[] v, boolean hexValues, boolean hex2, String indent) {
        StringBuilder sb = new StringBuilder(indent);
        for (int i = 0; i < v.length; i++) {
            if (i > 0) sb.append(i % 12 == 0 ? ",\n" + indent : ", ");
            sb.append(hexValues ? hex8(v[i]) : hex2 ? String.format("0x%02X", v[i]) : String.valueOf(v[i]));
        }
        return sb.toString();
    }

    public static int[] flatten(int[][] a) {
        int n = a.length == 0 ? 0 : a[0].length;
        int[] out = new int[a.length * n];
        for (int i = 0; i < a.length; i++) System.arraycopy(a[i], 0, out, i * n, n);
        return out;
    }

    public static final String HEAD = "Generado con Nano imagen";

    // ---------- texto ----------

    public static String chunks(int[] v, boolean twoDigits, String indent) {
        StringBuilder all = new StringBuilder();
        for (int c : v) all.append(twoDigits ? String.format("%02X", c) : String.format("%08X", c));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < all.length(); i += 4000) {
            sb.append(indent).append(i > 0 ? "," : " ").append('"').append(all, i, Math.min(all.length(), i + 4000)).append("\"\n");
        }
        return sb.toString();
    }
}
