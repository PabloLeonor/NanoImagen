package nanoimagen.app;

import nanoimagen.i18n.I18n;
import java.io.File;
import java.io.IOException;

import nanoimagen.io.ImageImport;
import nanoimagen.io.NanoFile;
import nanoimagen.io.SpriteSheet;
import nanoimagen.model.Project;
import nanoimagen.ui.dialogs.NewDlg;
import nanoimagen.ui.dialogs.SheetDlg;

/** Nuevo, abrir, guardar e importar hojas de sprites. */
public final class FileActions {
    private final AppContext cx;

    public FileActions(AppContext cx) { this.cx = cx; }

    /** Pregunta por los cambios sin guardar y, si procede, ejecuta {@code next}. */
    public void runAfterSave(Runnable next) {
        cx.edt(() -> {
            boolean dirty;
            synchronized (cx.ed.lock) { dirty = cx.ed.dirty; }
            if (!dirty) { next.run(); return; }
            int a = Dialogs.askSave(cx.frame);
            if (a == 0) save(false, next);
            else if (a == 1) next.run();
        });
    }

    public void newDrawing() {
        runAfterSave(() -> {
            synchronized (cx.ed.lock) {
                cx.ui.modals.push(new NewDlg(false, s -> cx.ed.install(Project.ofBlocks(s.bw, s.bh, s.bg), null), null));
            }
        });
    }

    public void open() {
        runAfterSave(() -> {
            File f = Dialogs.chooseFile(cx.frame, false, cx.lastDir, null, FileFilters.images());
            if (f == null) return;
            cx.lastDir = f.getParentFile();
            cx.io.execute(() -> {
                try {
                    Project p = ImageImport.open(f);
                    boolean isNano = f.getName().toLowerCase().endsWith(".nano");
                    boolean keepIndexed = false;
                    if (!isNano && p.indexOut != null) {
                        boolean[] keep = new boolean[1];
                        int n = p.indexOut.length;
                        javax.swing.SwingUtilities.invokeAndWait(() -> keep[0] = Dialogs.askKeepIndexed(cx.frame, n));
                        keepIndexed = keep[0];
                        p.indexOut = null;
                    }
                    synchronized (cx.ed.lock) {
                        cx.ed.install(p, isNano ? f : null);
                        if (keepIndexed) ImageImport.applyIndexed(p, f, cx.ed.indexing);
                    }
                    if (!isNano && (p.w % Project.BLOCK != 0 || p.h % Project.BLOCK != 0)) warnBlocks(p.w, p.h);
                } catch (IOException | RuntimeException | InterruptedException | java.lang.reflect.InvocationTargetException ex) {
                    cx.fail("No se pudo abrir el archivo", ex);
                }
            });
        });
    }

    /** Abre una imagen y la corta en celdas: cada una será un fotograma de un dibujo nuevo. */
    public void importSheet() {
        runAfterSave(() -> {
            File f = Dialogs.chooseFile(cx.frame, false, cx.lastDir, null, FileFilters.images());
            if (f == null) return;
            cx.lastDir = f.getParentFile();
            cx.io.execute(() -> {
                try {
                    Project src = ImageImport.open(f);
                    synchronized (cx.ed.lock) {
                        cx.ui.modals.push(new SheetDlg(f.getName(), src.w, src.h, (size, skip) -> cx.io.execute(() -> {
                            try {
                                Project p = SpriteSheet.importSheet(src, size[0], size[1], skip);
                                synchronized (cx.ed.lock) { cx.ed.install(p, null); cx.ed.toast(I18n.f("{0} fotogramas importados", p.frames.size())); }
                            } catch (IOException | RuntimeException ex) {
                                cx.fail("No se pudo cortar la hoja", ex);
                            }
                        })));
                    }
                } catch (IOException | RuntimeException ex) {
                    cx.fail("No se pudo abrir la imagen", ex);
                }
            });
        });
    }

    /** Aviso cuando una imagen abierta no encaja en los bloques de 16x16. */
    private void warnBlocks(int w, int h) {
        StringBuilder sb = new StringBuilder(I18n.f("Esta imagen mide {0} x {1} píxeles.", w, h)).append('\n');
        if (w % 16 != 0) sb.append(I18n.f("Tiene más de {0} y menos de {1} píxeles de ancho.", w / 16 * 16, (w / 16 + 1) * 16)).append('\n');
        if (h % 16 != 0) sb.append(I18n.f("Tiene más de {0} y menos de {1} píxeles de alto.", h / 16 * 16, (h / 16 + 1) * 16)).append('\n');
        sb.append(I18n.t("No afectará al guardado ni al archivo, pero conviene tenerlo en cuenta."));
        cx.edt(() -> Dialogs.info(cx.frame, sb.toString()));
    }

    /** Guarda como .nano (con capas y fotogramas). */
    public void save(boolean saveAs, Runnable after) {
        cx.edt(() -> {
            File target;
            Project snapshot;
            synchronized (cx.ed.lock) { target = cx.ed.file; }
            if (target == null || saveAs) {
                String name = target != null ? target.getName() : "dibujo.nano";
                target = Dialogs.chooseFile(cx.frame, true, target != null ? target.getParentFile() : cx.lastDir, name, FileFilters.nano());
                if (target == null) return;
                cx.lastDir = target.getParentFile();
            }
            synchronized (cx.ed.lock) { snapshot = cx.ed.proj.copy(); }
            final File out = target;
            cx.io.execute(() -> {
                try {
                    NanoFile.save(snapshot, out);
                    synchronized (cx.ed.lock) {
                        cx.ed.file = out;
                        cx.ed.dirty = false;
                        cx.ed.toast(I18n.f("Guardado: {0}", out.getName()));
                    }
                    if (after != null) cx.edt(after);
                } catch (IOException ex) {
                    cx.fail("No se pudo guardar", ex);
                }
            });
        });
    }
}
