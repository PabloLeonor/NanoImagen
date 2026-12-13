package nanoimagen.io.code;

import static nanoimagen.io.code.CodeText.*;

/** Objeto de JavaScript. */
public final class JsEmitter implements CodeEmitter {
    @Override
    public String emit(CodeData d) {
        String n = pascal(d.name);
        StringBuilder sb = new StringBuilder("// " + HEAD + "\nconst " + n + " = {\n");
        sb.append("  width: ").append(d.w).append(",\n  height: ").append(d.h).append(",\n  frames: [\n");
        for (int f = 0; f < d.frames; f++) {
            int[] v = d.palette == null ? d.argb[f] : d.indices[f];
            sb.append("    new ").append(d.palette == null ? "Uint32Array" : "Uint8Array").append("([\n")
                    .append(list(v, d.palette == null, false, "      ")).append("\n    ])").append(f < d.frames - 1 ? "," : "").append("\n");
        }
        sb.append("  ],\n");
        if (d.palette != null) sb.append("  palette: new Uint32Array([\n").append(list(d.palette, true, false, "    ")).append("\n  ]),\n");
        sb.append("  pixel(frame, x, y) {\n    return ")
                .append(d.palette == null ? "this.frames[frame][y * this.width + x]" : "this.palette[this.frames[frame][y * this.width + x]]")
                .append(";\n  }\n};\n");
        return sb.toString();
    }
}
