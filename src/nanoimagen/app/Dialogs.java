package nanoimagen.app;

import nanoimagen.i18n.I18n;
import java.awt.Component;
import java.io.File;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Cuadros de diálogo de Swing. Siempre se llaman desde el hilo de eventos (EDT). */
public final class Dialogs {
    private Dialogs() {}

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Nano imagen", JOptionPane.INFORMATION_MESSAGE);
    }

    public static final String VERSION = "7.10";

    /** "Acerca de": un JOptionPane sencillo con el nombre, el año y las dependencias. */
    public static void about(Component parent) {
        String msg = "Nano imagen " + VERSION + " \u00A9 2026 Pablo Leonor\n" + I18n.t("Editor de imágenes y sprites gratuito") + "\n" + I18n.t("Desarrollado con la ayuda de Claude (Anthropic)") + "\n\n"
                + I18n.t("Con la tecnología de:") + "\n"
                + "  \u2022 Java \u00B7 EasyScreenEngine (github.com/PabloLeonor/easyScreenEngine)\n"
                + "  \u2022 LuaJ (MIT)\n  \u2022 Inter (SIL OFL 1.1)\n  \u2022 Noto Sans CJK (SIL OFL 1.1)\n\n"
                + "Apache License 2.0 (LICENSE)\n" + I18n.t("Licencias completas en THIRD-PARTY-NOTICES.txt");
        JOptionPane.showMessageDialog(parent, msg, I18n.t("Acerca de"), JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Nano imagen", JOptionPane.ERROR_MESSAGE);
    }

    /** @return 0 = sí, 1 = no, 2 = cancelar */
    public static int askSave(Component parent) {
        int r = JOptionPane.showConfirmDialog(parent, I18n.t("Hay cambios sin guardar. ¿Guardarlos?"), "Nano imagen",
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        return r == JOptionPane.YES_OPTION ? 0 : r == JOptionPane.NO_OPTION ? 1 : 2;
    }

    /** @return true = editarla con su paleta indexada; false = desindexarla (colores libres) */
    public static boolean askKeepIndexed(Component parent, int colors) {
        Object[] opts = {I18n.t("Desindexar"), I18n.t("Editar con su paleta")};
        int r = JOptionPane.showOptionDialog(parent,
                I18n.f("Esta imagen tiene los colores indexados ({0} colores).\n¿Quieres desindexarlos?\n\nDesindexar: podrás usar cualquier color.\nEditar con su paleta: solo podrás trabajar con esa paleta.", colors),
                "Nano imagen", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null, opts, opts[1]);
        return r != 0;
    }

    /** Pregunta a cuántos colores indexar. @return null si se cancela */
    public static Integer askColors(Component parent) {
        Object[] opts = {"2", "4", "8", "16", "32", "64", "128", "256"};
        Object r = JOptionPane.showInputDialog(parent, I18n.t("¿A cuántos colores quieres indexar el dibujo?"), I18n.t("Indexar"),
                JOptionPane.QUESTION_MESSAGE, null, opts, "16");
        return r == null ? null : Integer.valueOf((String) r);
    }

    public static File chooseFile(Component parent, boolean save, File dir, String suggested, FileNameExtensionFilter... filters) {
        JFileChooser fc = new JFileChooser(dir);
        fc.setAcceptAllFileFilterUsed(false);
        for (FileNameExtensionFilter f : filters) fc.addChoosableFileFilter(f);
        if (filters.length > 0) fc.setFileFilter(filters[0]);
        if (suggested != null) fc.setSelectedFile(new File(dir, suggested));
        int r = save ? fc.showSaveDialog(parent) : fc.showOpenDialog(parent);
        if (r != JFileChooser.APPROVE_OPTION) return null;
        File f = fc.getSelectedFile();
        if (save && filters.length > 0 && fc.getFileFilter() instanceof FileNameExtensionFilter) {
            String[] exts = ((FileNameExtensionFilter) fc.getFileFilter()).getExtensions();
            String n = f.getName().toLowerCase();
            boolean ok = false;
            for (String e : exts) ok |= n.endsWith("." + e);
            if (!ok) f = new File(f.getParentFile(), f.getName() + "." + exts[0]);
        }
        if (save && f.exists()) {
            int r2 = JOptionPane.showConfirmDialog(parent, I18n.f("\"{0}\" ya existe. ¿Sobrescribir?", f.getName()), "Nano imagen", JOptionPane.YES_NO_OPTION);
            if (r2 != JOptionPane.YES_OPTION) return null;
        }
        return f;
    }
}
