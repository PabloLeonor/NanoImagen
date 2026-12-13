package nanoimagen.editor;

/** Zonas de la ventana donde un plugin puede poner su botón. */
public enum Place {
    TOOLS("tools"), TOP("top"), LAYERS("layers"), FRAMES("frames"), PALETTE("palette");

    /** Nombre que se escribe en el archivo del plugin (place = "tools"). */
    public final String id;

    Place(String id) { this.id = id; }

    /** @return la zona con ese nombre, o null si no existe. */
    public static Place of(String id) {
        if (id == null) return null;
        for (Place p : values()) if (p.id.equalsIgnoreCase(id.trim())) return p;
        return null;
    }

    /** Nombres válidos, para los mensajes de error. */
    public static String names() {
        StringBuilder sb = new StringBuilder();
        for (Place p : values()) sb.append(sb.length() == 0 ? "" : ", ").append(p.id);
        return sb.toString();
    }
}
