package nanoimagen.app;

import nanoimagen.i18n.I18n;
import java.io.File;
import java.io.IOException;

import nanoimagen.editor.Editor;
import nanoimagen.io.ImageImport;
import nanoimagen.io.PaletteFile;
import nanoimagen.model.FrameData;
import nanoimagen.model.Project;
import nanoimagen.ui.dialogs.ColorDlg;

/** Color, paletas e imagen de referencia. */
public final class ColorActions {
    private final AppContext cx;

    public ColorActions(AppContext cx) { this.cx = cx; }

    public void editColor() {
        Editor ed = cx.ed;
        synchronized (ed.lock) {
            if (ed.proj.indexed()) {
                final int i = ed.slot;
                cx.ui.modals.push(new ColorDlg(ed.proj.indexOut[i], c -> {
                    ed.indexing.setEntry(i, c);
                    if (ed.slot == i) ed.primary = ed.proj.indexPal[i];
                    ed.need();
                }));
                return;
            }
            boolean locked = ed.proj.paletteLocked;
            cx.ui.modals.push(new ColorDlg(ed.primary, c -> {
                ed.primary = c;
                if (locked) ed.toast("Paleta fijada: el color solo se usa como principal");
                else { ed.proj.palette[ed.slot] = c; ed.dirty = true; }
                ed.need();
            }));
        }
    }

    /** Indexa el dibujo (pregunta a cuántos colores) o, si ya lo está, lo desindexa. */
    public void toggleIndexed() {
        cx.edt(() -> {
            boolean on;
            synchronized (cx.ed.lock) { on = cx.ed.proj.indexed(); }
            if (on) {
                synchronized (cx.ed.lock) { cx.ed.indexing.exit(); cx.ed.toast("Desindexado: ya puedes usar cualquier color"); }
                return;
            }
            Integer n = Dialogs.askColors(cx.frame);
            if (n == null) return;
            synchronized (cx.ed.lock) {
                cx.ed.indexing.indexProject(n);
                cx.ed.toast(I18n.f("Indexado a {0} colores", n));
            }
        });
    }

    public void savePalette() {
        cx.edt(() -> {
            int[] pal;
            synchronized (cx.ed.lock) { pal = cx.ed.proj.indexed() ? cx.ed.proj.indexOut.clone() : cx.ed.proj.palette.clone(); }
            File f = Dialogs.chooseFile(cx.frame, true, cx.lastDir, "paleta.npal", FileFilters.palette());
            if (f == null) return;
            cx.lastDir = f.getParentFile();
            cx.io.execute(() -> {
                try {
                    PaletteFile.save(pal, f);
                    cx.done(I18n.f("Paleta guardada: {0}", f.getName()));
                } catch (IOException ex) {
                    cx.fail("No se pudo guardar la paleta", ex);
                }
            });
        });
    }

    public void loadPalette() {
        cx.edt(() -> {
            synchronized (cx.ed.lock) {
                if (cx.ed.proj.indexed()) { cx.ed.toast("Dibujo indexado: desindexa para cargar otra paleta"); return; }
                if (cx.ed.proj.paletteLocked) { cx.ed.toast("La paleta está fijada: desfíjala para cargar otra"); return; }
            }
            File f = Dialogs.chooseFile(cx.frame, false, cx.lastDir, null, FileFilters.palette());
            if (f == null) return;
            cx.lastDir = f.getParentFile();
            cx.io.execute(() -> {
                try {
                    int[] pal = PaletteFile.load(f);
                    synchronized (cx.ed.lock) {
                        System.arraycopy(pal, 0, cx.ed.proj.palette, 0, 16);
                        cx.ed.dirty = true;
                        cx.ed.toast(I18n.f("Paleta cargada: {0}", f.getName()));
                    }
                } catch (IOException ex) {
                    cx.fail("No se pudo cargar la paleta", ex);
                }
            });
        });
    }

    /** Carga la imagen de referencia (se ajusta al lienzo, no se guarda en el dibujo). */
    public void loadReference() {
        cx.edt(() -> {
            File f = Dialogs.chooseFile(cx.frame, false, cx.lastDir, null, FileFilters.images());
            if (f == null) return;
            cx.lastDir = f.getParentFile();
            cx.io.execute(() -> {
                try {
                    Project p = ImageImport.open(f);
                    int[] flat = FrameData.compose(p.frames.get(0).layers, p);
                    synchronized (cx.ed.lock) { cx.ed.ref.set(flat, p.w, p.h); cx.ed.toast(I18n.f("Referencia: {0}", f.getName())); }
                    cx.ed.need();
                } catch (IOException | RuntimeException ex) {
                    cx.fail("No se pudo abrir la imagen de referencia", ex);
                }
            });
        });
    }
}
