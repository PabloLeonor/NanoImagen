package nanoimagen.plugin;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LoadState;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.Bit32Lib;
import org.luaj.vm2.lib.BaseLib;
import org.luaj.vm2.lib.DebugLib;
import org.luaj.vm2.lib.MathLib;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.TableLib;
import org.luaj.vm2.lib.VarArgFunction;

/**
 * Un intérprete de Lua cerrado: solo tiene las librerías base, table, string, math y bit32. No hay io, os, require,
 * dofile ni coroutines, así que un plugin no puede tocar archivos ni el sistema. Cada llamada tiene un límite de
 * tiempo: si un plugin se queda en un bucle infinito se corta con un error en vez de congelar el editor.
 * (Está pensado para evitar accidentes, no para frenar a alguien malicioso.)
 */
final class LuaSandbox {
    /** Tiempo máximo que puede tardar una llamada a un plugin. */
    static final long TIME_LIMIT_MS = 2000;
    private static final int HOOK_EVERY = 2000;

    final Globals globals = new Globals();
    private long deadline = Long.MAX_VALUE;

    LuaSandbox() {
        globals.load(new BaseLib());
        globals.load(new TableLib());
        globals.load(new StringLib());
        globals.load(new MathLib());
        globals.load(new Bit32Lib());
        DebugLib debug = new DebugLib();
        globals.load(debug);
        LoadState.install(globals);
        LuaC.install(globals);
        // El límite de tiempo: un gancho que se ejecuta cada pocas instrucciones.
        LuaValue sethook = globals.get("debug").get("sethook");
        LuaValue hook = new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                if (System.currentTimeMillis() > deadline) {
                    throw new LuaError("el plugin tardó más de " + TIME_LIMIT_MS / 1000 + " s y se ha cortado (¿bucle infinito?)");
                }
                return NONE;
            }
        };
        sethook.invoke(LuaValue.varargsOf(new LuaValue[]{hook, LuaValue.valueOf(""), LuaValue.valueOf(HOOK_EVERY)}));
        // Fuera lo que no debe usarse desde un plugin.
        for (String name : new String[]{"debug", "dofile", "loadfile", "collectgarbage", "require", "package"}) {
            globals.set(name, LuaValue.NIL);
        }
    }

    /** Compila y ejecuta un trozo de código (el archivo del plugin). */
    void runSource(String source, String chunkName) {
        LuaValue chunk = globals.load(source, chunkName);
        call(chunk, LuaValue.NONE);
    }

    /** Llama a una función de Lua con límite de tiempo. */
    Varargs call(LuaValue f, Varargs args) {
        deadline = System.currentTimeMillis() + TIME_LIMIT_MS;
        try {
            return f.invoke(args);
        } finally {
            deadline = Long.MAX_VALUE;
        }
    }
}
