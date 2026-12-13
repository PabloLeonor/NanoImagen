package nanoimagen.io.code;

import static nanoimagen.io.code.CodeText.*;

/** Clase de Java. */
public final class JavaEmitter implements CodeEmitter {
    @Override
    public String emit(CodeData d) {
        String n = ident(d.name); // igual que el archivo: Java lo exige para clases públicas
        boolean idx = d.palette != null;
        StringBuilder sb = new StringBuilder("// " + HEAD + "\n\npublic final class " + n + " {\n");
        sb.append("    public static final int WIDTH = ").append(d.w).append(", HEIGHT = ").append(d.h).append(", FRAMES = ").append(d.frames).append(";\n");
        if (idx) sb.append("    public static final int[] PALETTE = {\n").append(list(d.palette, true, false, "        ")).append("\n    };\n");
        sb.append(idx ? "    /** INDICES[frame][y * WIDTH + x] = posición en PALETTE */\n    public static final int[][] INDICES = decode(new String[][] {\n"
                : "    /** PIXELS[frame][y * WIDTH + x] = 0xAARRGGBB */\n    public static final int[][] PIXELS = decode(new String[][] {\n");
        for (int f = 0; f < d.frames; f++) {
            sb.append("        {\n").append(chunks(idx ? d.indices[f] : d.argb[f], idx, "            ")).append("        }").append(f < d.frames - 1 ? "," : "").append("\n");
        }
        sb.append("    }, ").append(idx ? 2 : 8).append(");\n\n");
        sb.append("    private static int[][] decode(String[][] data, int digits) {\n        int[][] out = new int[data.length][WIDTH * HEIGHT];\n")
                .append("        for (int f = 0; f < data.length; f++) {\n            String all = String.join(\"\", data[f]);\n")
                .append("            for (int i = 0; i < WIDTH * HEIGHT; i++) out[f][i] = (int) Long.parseLong(all.substring(i * digits, (i + 1) * digits), 16);\n        }\n        return out;\n    }\n\n");
        sb.append("    public static int pixel(int frame, int x, int y) {\n        return ")
                .append(idx ? "PALETTE[INDICES[frame][y * WIDTH + x]]" : "PIXELS[frame][y * WIDTH + x]").append(";\n    }\n}\n");
        return sb.toString();
    }
}
