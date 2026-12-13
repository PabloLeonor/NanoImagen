package nanoimagen.io.code;

import static nanoimagen.io.code.CodeText.*;

/** Objeto de Python. */
public final class PythonEmitter implements CodeEmitter {
    @Override
    public String emit(CodeData d) {
        String n = pascal(d.name);
        StringBuilder sb = new StringBuilder("# " + HEAD + "\n\n\nclass " + n + ":\n");
        sb.append("    WIDTH = ").append(d.w).append("\n    HEIGHT = ").append(d.h).append("\n    FRAMES = ").append(d.frames).append("\n");
        if (d.palette == null) {
            sb.append("    # PIXELS[frame][y * WIDTH + x] = 0xAARRGGBB\n    PIXELS = [\n");
            for (int[] fr : d.argb) sb.append("        [\n").append(list(fr, true, false, "            ")).append("\n        ],\n");
            sb.append("    ]\n\n    @staticmethod\n    def pixel(frame, x, y):\n        return ").append(n).append(".PIXELS[frame][y * ").append(n).append(".WIDTH + x]\n");
        } else {
            sb.append("    PALETTE = [\n").append(list(d.palette, true, false, "        ")).append("\n    ]\n    INDICES = [\n");
            for (int[] fr : d.indices) sb.append("        [\n").append(list(fr, false, false, "            ")).append("\n        ],\n");
            sb.append("    ]\n\n    @staticmethod\n    def pixel(frame, x, y):\n        return ").append(n).append(".PALETTE[").append(n)
                    .append(".INDICES[frame][y * ").append(n).append(".WIDTH + x]]\n");
        }
        return sb.toString();
    }
}
