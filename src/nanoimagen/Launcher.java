package nanoimagen;

/**
 * Punto de entrada del .jar. Está compilada para Java 8 a propósito: así, quien tenga un Java demasiado viejo
 * (el resto del programa necesita Java 11 o superior) ve un aviso claro en vez de un error técnico.
 * No depende de ninguna otra clase del programa: lo arranca por reflexión.
 */
public final class Launcher {
    private Launcher() { }

    static int major(String spec) {
        try {
            return spec.startsWith("1.") ? Integer.parseInt(spec.substring(2)) : Integer.parseInt(spec.split("\\.")[0]);
        } catch (RuntimeException e) {
            return 99;                                   // versión rara: mejor intentarlo que bloquear
        }
    }

    public static void main(String[] args) throws Exception {
        String spec = System.getProperty("java.specification.version", "99");
        if (major(spec) < 11) {
            String msg = "Nano imagen necesita Java 11 o superior (tienes Java " + spec + ").\n"
                    + "Nano imagen needs Java 11 or newer (you have Java " + spec + ").\n\nhttps://adoptium.net";
            System.err.println(msg);
            try {
                javax.swing.JOptionPane.showMessageDialog(null, msg, "Nano imagen", javax.swing.JOptionPane.WARNING_MESSAGE);
            } catch (Throwable ignored) { /* sin pantalla: ya está en la consola */ }
            System.exit(1);
            return;
        }
        try {
            Class.forName("nanoimagen.App").getMethod("main", String[].class).invoke(null, (Object) args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof Exception) throw (Exception) e.getCause();
            if (e.getCause() instanceof Error) throw (Error) e.getCause();
            throw e;
        }
    }
}
