package nanoimagen.io.code;

import static nanoimagen.io.code.CodeText.*;

/** Objeto de Kotlin. */
public final class KotlinEmitter implements CodeEmitter {
    @Override
    public String emit(CodeData d) {
        String n = pascal(d.name);
        boolean idx = d.palette != null;
        StringBuilder sb = new StringBuilder("// " + HEAD + "\n\nobject " + n + " {\n");
        sb.append("    const val WIDTH = ").append(d.w).append("\n    const val HEIGHT = ").append(d.h).append("\n    const val FRAMES = ").append(d.frames).append("\n");
        if (idx) {
            sb.append("    val PALETTE = intArrayOf(\n").append(list(d.palette, true, false, "        ").replaceAll("(0x[0-9A-F]{8})", "$1.toInt()")).append("\n    )\n");
        }
        sb.append(idx ? "    /** INDICES[frame][y * WIDTH + x] = posición en PALETTE */\n    val INDICES: Array<IntArray> = decode(arrayOf(\n"
                : "    /** PIXELS[frame][y * WIDTH + x] = 0xAARRGGBB */\n    val PIXELS: Array<IntArray> = decode(arrayOf(\n");
        for (int f = 0; f < d.frames; f++) {
            sb.append("        arrayOf(\n").append(chunks(idx ? d.indices[f] : d.argb[f], idx, "            ")).append("        )").append(f < d.frames - 1 ? "," : "").append("\n");
        }
        sb.append("    ), ").append(idx ? 2 : 8).append(")\n\n");
        sb.append("    private fun decode(data: Array<Array<String>>, digits: Int): Array<IntArray> =\n        Array(data.size) { f ->\n")
                .append("            val all = data[f].joinToString(\"\")\n            IntArray(WIDTH * HEIGHT) { i -> all.substring(i * digits, (i + 1) * digits).toLong(16).toInt() }\n        }\n\n");
        sb.append("    fun pixel(frame: Int, x: Int, y: Int): Int = ")
                .append(idx ? "PALETTE[INDICES[frame][y * WIDTH + x]]" : "PIXELS[frame][y * WIDTH + x]").append("\n}\n");
        return sb.toString();
    }
}
