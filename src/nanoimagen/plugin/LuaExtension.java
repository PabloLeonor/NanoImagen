package nanoimagen.plugin;

import nanoimagen.i18n.I18n;
import nanoimagen.editor.Editor;
import nanoimagen.editor.Extension;
import nanoimagen.editor.Place;

import org.luaj.vm2.LuaValue;

/** Un botón o herramienta cuya lógica está escrita en Lua. */
final class LuaExtension extends Extension {
    private final LuaSandbox sandbox;
    private final PixelEdit edit;
    private final LuaValue runFn, pressFn, dragFn, releaseFn;
    /** Si la herramienta falló en este trazo, se ignora el resto hasta soltar. */
    private boolean failed;
    private PluginText text = new PluginText();

    void text(PluginText t) { this.text = t; }

    @Override public String shown(String s) {
        String r = text.tr(s);
        return r != null && r.equals(s) ? I18n.t(s) : r;
    }

    LuaExtension(String name, String icon, String label, String tip, Place place, boolean isTool, LuaSandbox sandbox,
                 PixelEdit edit, LuaValue run, LuaValue press, LuaValue drag, LuaValue release) {
        super(name, icon, label, tip, place, isTool);
        this.sandbox = sandbox;
        this.edit = edit;
        this.runFn = run;
        this.pressFn = press;
        this.dragFn = drag;
        this.releaseFn = release;
    }

    @Override
    public void run(Editor ed) {
        if (!usable(ed)) return;
        try {
            sandbox.call(runFn, LuaValue.NONE);
        } catch (RuntimeException e) {
            fail(ed, e);
        } finally {
            edit.commit();
        }
    }

    @Override
    public void press(Editor ed, int x, int y, int button) {
        failed = !usable(ed);
        if (failed) return;
        invoke(ed, pressFn, x, y, button);
    }

    @Override
    public void drag(Editor ed, int x, int y) {
        if (!failed) invoke(ed, dragFn, x, y, 0);
    }

    @Override
    public void release(Editor ed, int x, int y) {
        if (!failed) invoke(ed, releaseFn, x, y, 0);
        edit.commit();
        failed = false;
    }

    private void invoke(Editor ed, LuaValue fn, int x, int y, int button) {
        if (fn == null || fn.isnil()) return;
        try {
            sandbox.call(fn, LuaValue.varargsOf(new LuaValue[]{LuaValue.valueOf(x), LuaValue.valueOf(y), LuaValue.valueOf(button)}));
        } catch (RuntimeException e) {
            failed = true;
            fail(ed, e);
        }
    }

    private boolean usable(Editor ed) {
        if (ed.layer().visible) return true;
        ed.toast(I18n.f("La capa está oculta: actívala para usar \"{0}\"", shown(name)));
        return false;
    }

    private void fail(Editor ed, RuntimeException e) {
        String m = Messages.clean(e);
        ed.toast(shown(name) + ": " + (m.length() > 150 ? m.substring(0, 150) + "…" : m));
    }
}
