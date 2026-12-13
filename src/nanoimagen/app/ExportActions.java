package nanoimagen.app;

import nanoimagen.i18n.I18n;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import javax.swing.filechooser.FileNameExtensionFilter;

import nanoimagen.io.GifExport;
import nanoimagen.io.ImageExport;
import nanoimagen.io.SpriteSheet;
import nanoimagen.io.code.CodeExport;
import nanoimagen.model.Project;
import nanoimagen.ui.dialogs.ExportChoice;
import nanoimagen.ui.dialogs.ExportDlg;

/** Exportar: imágenes, GIF, hojas de sprites y código. */
public final class ExportActions {
    private final AppContext cx;

    public ExportActions(AppContext cx) { this.cx = cx; }

    public void export() {
        synchronized (cx.ed.lock) {
            Project snapshot = cx.ed.proj.copy();
            File base = cx.ed.file;
            cx.ui.modals.push(new ExportDlg(snapshot.frames.size(), snapshot.indexed() ? snapshot.indexOut.length : 0, c -> cx.edt(() -> exportTo(snapshot, base, c))));
        }
    }

    private void exportTo(Project snapshot, File base, ExportChoice c) {
        String stem = base == null ? "dibujo" : base.getName().replaceFirst("\\.[^.]*$", "");
        if (c.format.equals("code")) stem = CodeExport.suggestedStem(c.lang, stem);
        String ext = c.format.equals("pngi") || c.format.equals("sheet") ? "png" : c.format.equals("code") ? c.lang.ext : c.format;
        String desc = c.format.equals("code") ? c.lang.label : ext.toUpperCase();
        File target = Dialogs.chooseFile(cx.frame, true, cx.lastDir, stem + "." + ext, new FileNameExtensionFilter(I18n.t(desc) + " (*." + ext + ")", ext));
        if (target == null) return;
        cx.lastDir = target.getParentFile();
        cx.io.execute(() -> {
            try {
                cx.done(write(snapshot, target, c));
            } catch (IOException | RuntimeException ex) {
                cx.fail("No se pudo exportar", ex);
            }
        });
    }

    /** Escribe el archivo y devuelve el mensaje para la barra de estado. */
    private static String write(Project snapshot, File target, ExportChoice c) throws IOException {
        switch (c.format) {
            case "png": return summary(ImageExport.exportImages(snapshot, target, "png"));
            case "jpg": return summary(ImageExport.exportImages(snapshot, target, "jpg"));
            case "pngi": return summary(ImageExport.exportIndexedPng(snapshot, target, c.colors));
            case "sheet": {
                List<File> fs = SpriteSheet.exportSheet(snapshot, target, c.cols, c.pad);
                return I18n.f("Exportado: {0} y {1}", fs.get(0).getName(), fs.get(1).getName());
            }
            case "gif":
                GifExport.export(snapshot, target);
                return I18n.f("Exportado: {0}", target.getName());
            default: {
                String code = CodeExport.generate(snapshot, c.lang, c.indexed, target.getName().replaceFirst("\\.[^.]*$", ""), c.colors);
                Files.write(target.toPath(), code.getBytes(StandardCharsets.UTF_8));
                return I18n.f("Exportado: {0}", target.getName());
            }
        }
    }

    private static String summary(List<File> files) {
        return files.size() == 1 ? I18n.f("Exportado: {0}", files.get(0).getName()) : I18n.f("Exportadas {0} imágenes", files.size());
    }
}
