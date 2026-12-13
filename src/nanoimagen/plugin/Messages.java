package nanoimagen.plugin;

/** Mensajes de error legibles: LuaJ añade al final un "stack traceback" que a una persona no le sirve de nada. */
final class Messages {
    private Messages() {}

    static String clean(Throwable e) {
        String m = String.valueOf(e.getMessage());
        int cut = m.indexOf("stack traceback");
        if (cut >= 0) m = m.substring(0, cut);
        return m.replace('\n', ' ').replace('\t', ' ').trim();
    }
}
