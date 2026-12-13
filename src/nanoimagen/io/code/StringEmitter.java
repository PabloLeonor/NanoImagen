package nanoimagen.io.code;

import static nanoimagen.io.code.CodeText.*;

/** Texto plano (formato NANOSTRING). */
public final class StringEmitter implements CodeEmitter {
    @Override
    public String emit(CodeData d) {
        StringBuilder sb = new StringBuilder();
        sb.append("NANOSTRING ").append(d.w).append(' ').append(d.h).append(' ').append(d.frames)
                .append(d.palette != null ? " INDEXED\n" : " ARGB\n");
        if (d.palette != null) {
            for (int i = 0; i < d.palette.length; i++) sb.append(i > 0 ? "," : "").append(String.format("%08X", d.palette[i]));
            sb.append('\n');
        }
        for (int f = 0; f < d.frames; f++) {
            if (d.palette != null) for (int v : d.indices[f]) sb.append(String.format("%02X", v));
            else for (int v : d.argb[f]) sb.append(String.format("%08X", v));
            sb.append('\n');
        }
        return sb.toString();
    }
}
