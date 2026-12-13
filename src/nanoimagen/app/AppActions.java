package nanoimagen.app;

import nanoimagen.editor.AppCommands;
import java.util.ArrayList;
import java.util.List;

import nanoimagen.plugin.PluginManager;
import nanoimagen.ui.dialogs.PluginDlg;
import nanoimagen.ui.dialogs.ThemeDlg;

/** Reúne todas las acciones de la aplicación detrás de {@link AppCommands} (lo que usan la interfaz y el teclado). */
public final class AppActions implements AppCommands {
    private final AppContext cx;
    public final FileActions files;
    private final ExportActions exports;
    private final ColorActions colors;
    private final PluginManager plugins;

    public AppActions(AppContext cx, PluginManager plugins) {
        this.cx = cx;
        this.plugins = plugins;
        files = new FileActions(cx);
        exports = new ExportActions(cx);
        colors = new ColorActions(cx);
    }

    @Override public void save(boolean saveAs) { files.save(saveAs, null); }

    @Override public void open() { files.open(); }

    @Override public void newDrawing() { files.newDrawing(); }

    @Override public void export() { exports.export(); }

    @Override public void importSheet() { files.importSheet(); }

    @Override public void themeDialog() {
        synchronized (cx.ed.lock) { cx.ui.modals.push(new ThemeDlg()); }
    }

    @Override public void editColor() { colors.editColor(); }

    @Override public void savePalette() { colors.savePalette(); }

    @Override public void loadPalette() { colors.loadPalette(); }

    @Override public void languageDialog() {
        synchronized (cx.ed.lock) {
            cx.ui.modals.push(new nanoimagen.ui.dialogs.LangDlg(() -> {
                nanoimagen.i18n.SwingLocale.apply(nanoimagen.i18n.I18n.lang());
                cx.ed.need();
            }));
        }
    }

    @Override public void aboutDialog() {
        cx.edt(() -> Dialogs.about(cx.frame));
    }

    @Override public void toggleIndexed() { colors.toggleIndexed(); }

    @Override public void loadReference() { colors.loadReference(); }

    @Override public void pluginsDialog() {
        synchronized (cx.ed.lock) {
            List<String> folders = new ArrayList<>();
            plugins.folders().forEach(f -> folders.add(f.getAbsolutePath()));
            cx.ui.modals.push(new PluginDlg(folders, () -> {
                List<PluginDlg.Entry> list = new ArrayList<>();
                for (PluginManager.Report r : plugins.reports()) list.add(new PluginDlg.Entry(r.file, r.ok, r.message));
                return list;
            }, plugins::reload));
        }
    }
}
