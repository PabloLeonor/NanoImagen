package nanoimagen.io.code;

import static nanoimagen.io.code.CodeText.*;

/** Objeto de C++. */
public final class CppEmitter implements CodeEmitter {
    @Override
    public String emit(CodeData d) {
        String n = pascal(d.name);
        StringBuilder sb = new StringBuilder("// " + HEAD + "\n#pragma once\n#include <cstdint>\n\nstruct " + n + " {\n");
        sb.append("    static constexpr int WIDTH = ").append(d.w).append(", HEIGHT = ").append(d.h)
                .append(", FRAMES = ").append(d.frames).append(";\n");
        if (d.palette == null) {
            sb.append("    // PIXELS[frame * WIDTH * HEIGHT + y * WIDTH + x] = 0xAARRGGBB\n");
            sb.append("    static constexpr uint32_t PIXELS[FRAMES * WIDTH * HEIGHT] = {\n").append(list(flatten(d.argb), true, false, "        ")).append("\n    };\n");
            sb.append("    static constexpr uint32_t pixel(int frame, int x, int y) { return PIXELS[frame * WIDTH * HEIGHT + y * WIDTH + x]; }\n");
        } else {
            sb.append("    static constexpr int PALETTE_SIZE = ").append(d.palette.length).append(";\n");
            sb.append("    static constexpr uint32_t PALETTE[PALETTE_SIZE] = {\n").append(list(d.palette, true, false, "        ")).append("\n    };\n");
            sb.append("    static constexpr uint8_t INDICES[FRAMES * WIDTH * HEIGHT] = {\n").append(list(flatten(d.indices), false, true, "        ")).append("\n    };\n");
            sb.append("    static constexpr uint32_t pixel(int frame, int x, int y) { return PALETTE[INDICES[frame * WIDTH * HEIGHT + y * WIDTH + x]]; }\n");
        }
        return sb.append("};\n").toString();
    }
}
