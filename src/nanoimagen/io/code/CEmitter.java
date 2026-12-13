package nanoimagen.io.code;

import static nanoimagen.io.code.CodeText.*;

/** Struct de C. */
public final class CEmitter implements CodeEmitter {
    @Override
    public String emit(CodeData d) {
        String n = ident(d.name);
        StringBuilder sb = new StringBuilder("/* " + HEAD + " */\n#include <stdint.h>\n\n");
        if (d.palette == null) {
            sb.append("#ifndef NANO_IMAGE_DEFINED\n#define NANO_IMAGE_DEFINED\ntypedef struct {\n    int width, height, frames;\n")
                    .append("    const uint32_t *pixels; /* frames * width * height, formato 0xAARRGGBB */\n} NanoImage;\n#endif\n\n");
            sb.append("static const uint32_t ").append(n).append("_pixels[").append(d.frames * d.w * d.h).append("] = {\n")
                    .append(list(flatten(d.argb), true, false, "    ")).append("\n};\n\n");
            sb.append("static const NanoImage ").append(n).append(" = { ").append(d.w).append(", ").append(d.h).append(", ")
                    .append(d.frames).append(", ").append(n).append("_pixels };\n");
        } else {
            sb.append("#ifndef NANO_IMAGE_INDEXED_DEFINED\n#define NANO_IMAGE_INDEXED_DEFINED\ntypedef struct {\n    int width, height, frames, paletteSize;\n")
                    .append("    const uint32_t *palette; /* 0xAARRGGBB */\n    const uint8_t *indices;  /* frames * width * height */\n} NanoImageIndexed;\n#endif\n\n");
            sb.append("static const uint32_t ").append(n).append("_palette[").append(d.palette.length).append("] = {\n")
                    .append(list(d.palette, true, false, "    ")).append("\n};\n\n");
            sb.append("static const uint8_t ").append(n).append("_indices[").append(d.frames * d.w * d.h).append("] = {\n")
                    .append(list(flatten(d.indices), false, true, "    ")).append("\n};\n\n");
            sb.append("static const NanoImageIndexed ").append(n).append(" = { ").append(d.w).append(", ").append(d.h).append(", ")
                    .append(d.frames).append(", ").append(d.palette.length).append(", ").append(n).append("_palette, ")
                    .append(n).append("_indices };\n");
        }
        return sb.toString();
    }
}
