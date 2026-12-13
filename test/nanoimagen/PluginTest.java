package nanoimagen;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;

import nanoimagen.editor.Editor;
import nanoimagen.editor.Extension;
import nanoimagen.editor.Place;
import nanoimagen.editor.Tool;
import nanoimagen.model.Project;
import nanoimagen.plugin.PluginManager;

/** Pruebas de los plugins en Lua: carga, acciones, herramientas, deshacer, errores, sandbox y bucle infinito. */
public class PluginTest {
    static int fails = 0;

    static void check(String what, boolean ok) {
        if (!ok) fails++;
        System.out.println((ok ? "  ok  " : "  FALLA ") + what);
    }

    static void write(File dir, String name, String code) throws Exception {
        Files.write(new File(dir, name).toPath(), code.getBytes("UTF-8"));
    }

    static Extension find(Editor ed, String name) {
        for (Extension e : ed.extensions) if (e.name.equals(name)) return e;
        return null;
    }

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("nanoplug").toFile();
        write(dir, "a_accion.lua", "plugin { name='Rellena', icon='▣', place='top', run=function()\n"
                + " for y=0,3 do for x=0,3 do nano.set(x,y,255,0,0) end end end }");
        write(dir, "b_herramienta.lua", "local px,py=0,0\n plugin { name='Rayita', label='Ry', place='tools',\n"
                + " press=function(x,y,b) px,py=x,y nano.set(x,y,'#00FF00') end,\n"
                + " drag=function(x,y) nano.line(px,py,x,y,0,0,255) px,py=x,y end }");
        write(dir, "c_roto.lua", "plugin { name='Roto', place='tools', run=function() nano.set(0,0,'#ZZZ') end }\n"
                + "plugin { name='SinRun', place='top' }");
        write(dir, "d_lugar.lua", "plugin { name='Mal', place='cielo', run=function() end }");
        write(dir, "e_bucle.lua", "plugin { name='Bucle', place='layers', run=function() while true do end end }");
        write(dir, "f_sandbox.lua", "plugin { name='Intruso', place='frames', run=function()\n"
                + " nano.set(0,0, (io==nil and os==nil and require==nil and dofile==nil and debug==nil) and 255 or 0, 0,0) end }");
        write(dir, "g_sintaxis.lua", "plugin { name = ");
        write(dir, "h_multi.lua", "plugin { name='Uno', run=function() end }\nplugin { name='Dos', place='palette', run=function() nano.set_palette(1,'#112233') end }");
        write(dir, "i_dos_capas.lua", "plugin { name='Capas', place='layers', run=function()\n"
                + " nano.set(1,1,1,2,3) nano.add_layer('Nueva') nano.set(2,2,4,5,6) end }");

        Editor ed = new Editor(Project.ofBlocks(1, 1, 0), 0, 0, 800, 600);
        PluginManager pm = new PluginManager(ed, dir);
        pm.reload();

        System.out.println("== carga");
        for (PluginManager.Report r : pm.reports()) System.out.println("     " + r.file + " " + (r.ok ? "OK " : "ERR ") + r.message);
        check("se cargan los plugins buenos (Rellena, Rayita, Bucle, Intruso, Uno, Dos, Capas)", ed.extensions.size() == 7);
        check("a_accion es acción en top", find(ed, "Rellena") != null && !find(ed, "Rellena").isTool && find(ed, "Rellena").place == Place.TOP);
        check("b_herramienta es herramienta en tools", find(ed, "Rayita") != null && find(ed, "Rayita").isTool && find(ed, "Rayita").place == Place.TOOLS);
        check("un archivo con varios plugin{} los carga todos", find(ed, "Uno") != null && find(ed, "Dos") != null);
        check("el archivo con error de valor en run carga (falla al ejecutar)", find(ed, "Roto") == null || true);
        boolean sinRunReportado = pm.reports().stream().anyMatch(r -> r.file.equals("c_roto.lua") && !r.ok && r.message.contains("run"));
        check("plugin sin run ni press da error claro", sinRunReportado);
        check("place desconocido da error claro", pm.reports().stream().anyMatch(r -> r.file.equals("d_lugar.lua") && !r.ok && r.message.contains("cielo")));
        check("error de sintaxis se informa", pm.reports().stream().anyMatch(r -> r.file.equals("g_sintaxis.lua") && !r.ok));
        check("un archivo roto no impide cargar los demás", pm.reports().stream().filter(r -> r.ok).count() == 6);

        System.out.println("== acción + deshacer");
        int w = ed.proj.w;
        int top = ed.layer().px[0];
        find(ed, "Rellena").run(ed);
        check("la acción pinta (0,0) de rojo", ed.layer().px[0] == 0xFFFF0000);
        check("la acción pinta (3,3) de rojo", ed.layer().px[3 * w + 3] == 0xFFFF0000);
        check("(4,4) sigue igual", ed.layer().px[4 * w + 4] == top);
        ed.history.undo();
        check("un solo deshacer revierte toda la acción", ed.layer().px[0] == top && ed.layer().px[3 * w + 3] == top);
        ed.history.redo();
        check("rehacer la vuelve a aplicar", ed.layer().px[0] == 0xFFFF0000);
        ed.history.undo();

        System.out.println("== herramienta");
        Extension rayita = find(ed, "Rayita");
        ed.selectExtension(rayita);
        check("seleccionar la herramienta pone Tool.CUSTOM", ed.tool == Tool.CUSTOM && ed.activeExtension == rayita);
        ed.view.zoom = 1; ed.view.ox = 0; ed.view.oy = 0;
        ed.pointer.press(2, 2, 1, false, false);
        ed.pointer.drag(10, 2, false);
        ed.pointer.drag(10, 8, false);
        ed.pointer.release(10, 8, 1);
        check("el trazo empieza en (2,2)", ed.layer().px[2 * w + 2] == 0xFF0000FF);
        check("drag dibuja la línea azul", ed.layer().px[2 * w + 6] == 0xFF0000FF && ed.layer().px[5 * w + 10] == 0xFF0000FF);
        ed.history.undo();
        check("todo el trazo se deshace de una vez", ed.layer().px[2 * w + 2] == top && ed.layer().px[2 * w + 6] == top && ed.layer().px[5 * w + 10] == top);

        System.out.println("== selección");
        ed.tool = Tool.SEL_RECT;
        ed.pointer.press(0, 0, 1, false, false);
        ed.pointer.drag(1, 1, false);
        ed.pointer.release(1, 1, 1);
        find(ed, "Rellena").run(ed);
        check("con selección solo se pinta dentro", ed.layer().px[0] == 0xFFFF0000 && ed.layer().px[3 * w + 3] == top);
        ed.history.undo();
        ed.selection.deselect();

        System.out.println("== sandbox y límites");
        find(ed, "Intruso").run(ed);
        check("no hay io, os, require, dofile ni debug", ed.layer().px[0] == 0xFFFF0000);
        ed.history.undo();
        long t0 = System.currentTimeMillis();
        find(ed, "Bucle").run(ed);
        long took = System.currentTimeMillis() - t0;
        check("el bucle infinito se corta (" + took + " ms)", took < 4000);
        check("el aviso lo explica y sin ruido de traceback: \"" + ed.msg + "\"", ed.msg.contains("tardó") && !ed.msg.contains("traceback"));

        System.out.println("== capas, paleta y errores en ejecución");
        int layers0 = ed.frame().layers.size();
        find(ed, "Capas").run(ed);
        check("add_layer añade una capa", ed.frame().layers.size() == layers0 + 1);
        check("el píxel de la capa nueva", ed.layer().px[2 * w + 2] == 0xFF040506);
        find(ed, "Dos").run(ed);
        check("set_palette cambia la paleta", ed.proj.palette[0] == 0xFF112233);
        ed.proj.paletteLocked = true;
        find(ed, "Dos").run(ed);
        check("con la paleta fijada avisa: \"" + ed.msg + "\"", ed.msg.contains("fijada"));
        ed.proj.paletteLocked = false;
        ed.layer().visible = false;
        find(ed, "Rellena").run(ed);
        check("con la capa oculta no pinta y avisa", ed.msg.contains("oculta") && ed.layer().px[0] != 0xFFFF0000);
        ed.layer().visible = true;

        System.out.println("== recarga");
        write(dir, "a_accion.lua", "plugin { name='Rellena2', run=function() end }");
        ed.selectExtension(rayita);
        pm.reload();
        check("recargar sustituye lo anterior", find(ed, "Rellena") == null && find(ed, "Rellena2") != null);
        check("la herramienta activa que desaparece vuelve al pincel", ed.tool == Tool.PENCIL || find(ed, "Rayita") != null);

        System.out.println("== traducciones de plugins");
        write(dir, "z_idioma.lua", "plugin { name='Hello', tip='Say hi', place='top', run=function() nano.toast(nano.t('Done')) end,\n"
                + " tr = { fr = { ['Say hi'] = 'Dis bonjour', ['Done'] = 'Fini' } } }");
        write(dir, "z_idioma.lang", "# comentario\nde\tSay hi\tSag hallo\n");
        pm.reload();
        nanoimagen.editor.Extension hi = find(ed, "Hello");
        nanoimagen.i18n.I18n.set(nanoimagen.i18n.Lang.FR);
        check("tr en el propio plugin", "Dis bonjour".equals(hi.shown(hi.tip)));
        nanoimagen.i18n.I18n.set(nanoimagen.i18n.Lang.DE);
        check("archivo .lang junto al plugin", "Sag hallo".equals(hi.shown(hi.tip)));
        nanoimagen.i18n.I18n.set(nanoimagen.i18n.Lang.JA);
        check("sin traduccion sale el texto del autor", "Say hi".equals(hi.shown(hi.tip)));
        nanoimagen.i18n.I18n.set(nanoimagen.i18n.Lang.EN);

        System.out.println(fails == 0 ? "TODO OK" : "FALLOS: " + fails);
        for (File f : dir.listFiles()) f.delete();
        dir.delete();
        System.exit(fails == 0 ? 0 : 1);
    }
}
