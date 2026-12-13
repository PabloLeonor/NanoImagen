package nanoimagen.gfx;

import java.util.Map;

/**
 * Iconos de 11x11 píxeles, indexados por su carácter Unicode (por ejemplo 0x270F = ✏).
 * Unos están dibujados con arte ASCII ('#' = píxel) y otros con funciones geométricas.
 */
public final class Icons {
    private Icons() {}

    public static final int SIZE = 11;

    /** Lienzo de 11x11 para construir un icono. */
    private static final class Cv {
        public final boolean[][] p = new boolean[SIZE][SIZE];

        public void set(int x, int y) { if (x >= 0 && y >= 0 && x < SIZE && y < SIZE) p[y][x] = true; }

        public void clear(int x, int y) { if (x >= 0 && y >= 0 && x < SIZE && y < SIZE) p[y][x] = false; }

        public void line(int x0, int y0, int x1, int y1) {
            int dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1, err = dx + dy;
            while (true) {
                set(x0, y0);
                if (x0 == x1 && y0 == y1) break;
                int e2 = 2 * err;
                if (e2 >= dy) { err += dy; x0 += sx; }
                if (e2 <= dx) { err += dx; y0 += sy; }
            }
        }

        public void fill(int x, int y, int w, int h) {
            for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) set(i, j);
        }

        public void rect(int x, int y, int w, int h) {
            for (int i = x; i < x + w; i++) { set(i, y); set(i, y + h - 1); }
            for (int j = y; j < y + h; j++) { set(x, j); set(x + w - 1, j); }
        }

        public void ring(double cx, double cy, double rx, double ry, boolean disc) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    double d = Math.hypot((x - cx) / rx, (y - cy) / ry);
                    if (disc ? d <= 1.0 : Math.abs(d - 1.0) < 0.5 / Math.min(rx, ry)) set(x, y);
                }
            }
        }

        public Cv mirrorX() {
            Cv m = new Cv();
            for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) m.p[y][SIZE - 1 - x] = p[y][x];
            return m;
        }

        public Cv transpose() {
            Cv m = new Cv();
            for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) m.p[x][y] = p[y][x];
            return m;
        }

        public Cv mirrorY() {
            Cv m = new Cv();
            for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) m.p[SIZE - 1 - y][x] = p[y][x];
            return m;
        }
    }

    private static Cv shiftY(Cv c, int dy) {
        Cv m = new Cv();
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) if (c.p[y][x]) m.set(x, y + dy);
        return m;
    }

    private static Cv art(String... rows) {
        Cv c = new Cv();
        for (int y = 0; y < Math.min(SIZE, rows.length); y++) {
            for (int x = 0; x < Math.min(SIZE, rows[y].length()); x++) if (rows[y].charAt(x) == '#') c.p[y][x] = true;
        }
        return c;
    }

    private static void put(Map<Integer, PixelFont.Glyph> m, int cp, Cv c) {
        int[] rows = new int[SIZE];
        for (int y = 0; y < SIZE; y++) {
            int bits = 0;
            for (int x = 0; x < SIZE; x++) if (c.p[y][x]) bits |= 1 << (23 - x);
            rows[y] = bits;
        }
        m.put(cp, new PixelFont.Glyph(SIZE, SIZE + 2, SIZE, (PixelFont.LINE - SIZE) / 2, rows));
    }

    /** Iconos de las funciones añadidas: simetría, girar, escalar, tramado, rampas… */
    private static void extra(Map<Integer, PixelFont.Glyph> m) {
        Cv half = art(
                "...........",
                "...#.......",
                "..##.......",
                ".###.......",
                "####.......",
                ".###.......",
                "..##.......",
                "...#.......",
                "...........",
                "...........",
                "...........");
        Cv sh = new Cv();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) sh.p[y][x] = half.p[y][x] || half.mirrorX().p[y][x];
            if ((y & 1) == 0) sh.set(5, y);
        }
        sh = shiftY(sh, 1);
        put(m, 0x21D4, sh);                 // ⇔ simetría horizontal (espejo izquierda-derecha)
        put(m, 0x21D5, sh.transpose());     // ⇕ simetría vertical
        Cv fl = art(
                "......#....",
                ".......#...",
                "###########",
                ".......#...",
                "......#....",
                "...........",
                "....#......",
                "...#.......",
                "###########",
                "...#.......",
                "....#......");
        put(m, 0x21C6, fl);                 // ⇆ voltear horizontal
        put(m, 0x21C5, fl.transpose());     // ⇅ voltear vertical
        Cv rot = new Cv();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double d = Math.hypot(x - 4.5, y - 5.5);
                double ang = Math.toDegrees(Math.atan2(y - 5.5, x - 4.5));
                if (Math.abs(d - 4.0) < 0.5 && !(ang > -85 && ang < -5)) rot.set(x, y);
            }
        }
        for (int x = 5; x <= 10; x++) rot.set(x, 1);
        rot.set(8, 0); rot.set(9, 0); rot.set(7, 2);
        rot.clear(5, 1);
        put(m, 0x21BB, rot);                // ↻ girar 90° a la derecha
        put(m, 0x21BA, rot.mirrorX());      // ↺ girar 90° a la izquierda
        Cv up = new Cv();
        up.line(1, 9, 9, 1);
        for (int i = 0; i < 5; i++) { up.set(9 - i, 1); up.set(9, 1 + i); up.set(1 + i, 9); up.set(1, 9 - i); }
        put(m, 0x2922, up);                 // ⤢ escalar x2
        Cv dn = new Cv();
        dn.rect(0, 0, 11, 11);
        dn.fill(4, 4, 3, 3);
        put(m, 0x2921, dn);                 // ⤡ escalar a la mitad
        put(m, 0x21CC, art(                 // ⇌ reemplazar color
                "...........",
                ".........#.",
                "..........#",
                "###########",
                "..........#",
                "...........",
                "...........",
                "#..........",
                "###########",
                "#..........",
                "..........."));
        put(m, 0x2699, art(                 // ⚙ propiedades
                "....###....",
                ".#..###..#.",
                ".###...###.",
                "..#.....#..",
                "###.....###",
                "###.....###",
                "###.....###",
                "..#.....#..",
                ".###...###.",
                ".#..###..#.",
                "....###...."));
        put(m, 0x1F5BC, art(                // 🖼 imagen
                "###########",
                "#.........#",
                "#.##......#",
                "#.##...#..#",
                "#.....###.#",
                "#....######",
                "#...#######",
                "#..########",
                "#.#########",
                "###########",
                "..........."));
        Cv on = new Cv();
        on.rect(0, 0, 8, 8);
        on.rect(3, 3, 8, 8);
        put(m, 0x29C8, on);                 // ⧈ onion skin
        Cv tl = new Cv();
        tl.rect(0, 0, 5, 5);
        tl.rect(6, 0, 5, 5);
        tl.rect(0, 6, 5, 5);
        tl.rect(6, 6, 5, 5);
        put(m, 0x25A5, tl);                 // ▥ mosaico
        put(m, 0x1F3F7, art(                // 🏷 etiqueta
                "...........",
                "..#######..",
                ".#.......#.",
                "#..##.....#",
                "#..##.....#",
                "#.........#",
                ".#.......#.",
                "..#######..",
                "...........",
                "...........",
                "..........."));
        put(m, 0x1F39E, art(                // 🎞 hoja de sprites
                "###########",
                "#.#.....#.#",
                "###.###.###",
                "#.#.#.#.#.#",
                "###.###.###",
                "#.#.....#.#",
                "###.###.###",
                "#.#.#.#.#.#",
                "###.###.###",
                "#.#.....#.#",
                "###########"));
        put(m, 0x1F9E9, art(                // 🧩 plugins (pieza de puzle)
                "....###....",
                "...#...#...",
                "...#...#...",
                "#####...###",
                "#.........#",
                "#.........#",
                "#####...###",
                "....#...#..",
                "....#...#..",
                "....#####..",
                "..........."));
        Cv dit = new Cv();
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) if (((x + y) & 1) == 0) dit.set(x, y);
        put(m, 0x2592, dit);                // ▒ tramado
        Cv rb = new Cv();
        rb.ring(5, 9, 5, 5, false);
        rb.ring(5, 9, 3, 3, false);
        for (int x = 0; x < SIZE; x++) for (int y = 10; y < SIZE; y++) rb.clear(x, y);
        rb.set(5, 9); rb.set(5, 8);
        put(m, 0x1F308, rb);                // 🌈 rampa de color
    }

    public static void register(Map<Integer, PixelFont.Glyph> m) {
        extra(m);
        // ---------- herramientas ----------
        put(m, 0x270F, art( // ✏ pincel / lápiz
                "........###",
                ".......###.",
                "......#.#..",
                ".....###...",
                "....###....",
                "...###.....",
                "..###......",
                ".###.......",
                "###........",
                "##.........",
                "#.........."));
        put(m, 0x232B, art( // ⌫ goma
                "...........",
                "..#########",
                ".##.......#",
                "##..#...#.#",
                "#....#.#..#",
                "#.....#...#",
                "#....#.#..#",
                "##..#...#.#",
                ".##.......#",
                "..#########",
                "..........."));
        put(m, 0x1FAA3, art( // 🪣 cubo (más ancho arriba, con asa y gota)
                "....###....",
                "...#...#...",
                "..#.....#..",
                ".#########.",
                ".#.......#.",
                "..#.#.#.#..",
                "..#.....#..",
                "...#...#...",
                "...#...#.#.",
                "....###.###",
                "..........#"));
        put(m, 0x2234, art( // ∴ spray
                "...........",
                ".#....##...",
                "...#..##...",
                ".#..#####..",
                "....#...#..",
                "..#.#...#..",
                "....#...#..",
                "....#...#..",
                "....#...#..",
                "....#####..",
                "..........."));
        put(m, 0x1F4A7, art( // 💧 cuentagotas
                ".....#.....",
                ".....#.....",
                "....###....",
                "....###....",
                "...#####...",
                "..#######..",
                "..#######..",
                "..#######..",
                "..#######..",
                "...#####...",
                "....###...."));
        Cv line = new Cv();
        line.line(9, 1, 1, 9);
        line.line(10, 1, 2, 9);
        put(m, 0x2571, line); // ╱ línea
        Cv rect = new Cv();
        rect.rect(1, 2, 9, 7);
        put(m, 0x25AD, rect); // ▭ cuadrado (contorno)
        Cv solid = new Cv();
        solid.fill(1, 2, 9, 7);
        put(m, 0x25A0, solid); // ■ relleno
        Cv both = new Cv();
        both.rect(1, 2, 9, 7);
        both.fill(3, 4, 5, 3);
        put(m, 0x25A3, both); // ▣ contorno + relleno
        Cv circle = new Cv();
        circle.ring(5, 5, 4.6, 4.6, false);
        put(m, 0x25EF, circle); // ◯ óvalo
        Cv tri = new Cv();
        tri.line(5, 1, 1, 9);
        tri.line(5, 1, 9, 9);
        tri.line(1, 9, 9, 9);
        put(m, 0x25B3, tri); // △ triángulo
        Cv dotted = new Cv();
        for (int i = 1; i <= 9; i += 2) { dotted.set(i, 1); dotted.set(i, 9); dotted.set(1, i); dotted.set(9, i); }
        put(m, 0x2B1A, dotted); // ⬚ selección cuadrada
        put(m, 0x27B0, art( // ➰ selección libre (lazo)
                "...#####...",
                "..#.....#..",
                ".#.......#.",
                ".#.......#.",
                "..#.....#..",
                "...#...#...",
                ".....##....",
                "....#......",
                "...#.......",
                "..#........",
                ".#........."));
        put(m, 0x1FA84, art( // 🪄 varita mágica
                "...........",
                ".#......#..",
                "###....###.",
                ".#......##.",
                ".......##..",
                "......##...",
                ".....##....",
                "....##.....",
                "...##......",
                "..##.......",
                ".##........"));
        put(m, 0x2725, art( // ✥ mover
                ".....#.....",
                "....###....",
                "...#.#.#...",
                ".....#.....",
                ".#...#...#.",
                "###########",
                ".#...#...#.",
                ".....#.....",
                "...#.#.#...",
                "....###....",
                ".....#....."));
        put(m, 0x1F50D, art( // 🔍 lupa
                "..####.....",
                ".#....#....",
                "#......#...",
                "#......#...",
                "#......#...",
                ".#....#....",
                "..####.#...",
                "......###..",
                ".......###.",
                "........###",
                ".........##"));

        // ---------- acciones ----------
        put(m, 0x1F4C4, art( // 📄 nuevo
                ".######....",
                ".#....##...",
                ".#....#.#..",
                ".#....####.",
                ".#.......#.",
                ".#.......#.",
                ".#.......#.",
                ".#.......#.",
                ".#.......#.",
                ".#########.",
                "..........."));
        put(m, 0x1F4C1, art( // 📁 carpeta
                "...........",
                "...........",
                ".####......",
                ".#...######",
                ".#........#",
                ".#........#",
                ".#........#",
                ".#........#",
                ".#........#",
                ".##########",
                "..........."));
        put(m, 0x1F4C2, art( // 📂 abrir
                "...........",
                ".####......",
                ".#...######",
                ".#........#",
                ".#.########",
                ".#.#......#",
                ".##.......#",
                ".#.......#.",
                ".#......##.",
                ".#########.",
                "..........."));
        put(m, 0x1F4BE, art( // 💾 guardar
                "###########",
                "#.##...##.#",
                "#.##...##.#",
                "#.##...##.#",
                "#.........#",
                "#.........#",
                "#.#######.#",
                "#.#.....#.#",
                "#.#.....#.#",
                "#.#.....#.#",
                "###########"));
        put(m, 0x1F4E4, art( // 📤 exportar
                ".....#.....",
                "....###....",
                "...#.#.#...",
                ".....#.....",
                ".....#.....",
                "...........",
                "#.........#",
                "#.........#",
                "#.........#",
                "#.........#",
                "###########"));
        // flecha curva: arco a la derecha con la punta arriba a la izquierda
        Cv undo = new Cv();
        undo.ring(6, 6, 4.4, 4.4, false);
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < 4; x++) undo.clear(x, y);
        undo.set(1, 2);
        for (int y = 1; y <= 3; y++) undo.set(2, y);
        for (int y = 0; y <= 4; y++) undo.set(3, y);
        put(m, 0x21B6, undo); // ↶ deshacer
        put(m, 0x21B7, undo.mirrorX()); // ↷ rehacer
        Cv zin = new Cv();
        zin.ring(5, 5, 4.6, 4.6, false);
        zin.line(3, 5, 7, 5);
        Cv zout = new Cv();
        for (int y = 0; y < SIZE; y++) zout.p[y] = zin.p[y].clone();
        zin.line(5, 3, 5, 7);
        put(m, 0x2295, zin); // ⊕ acercar
        put(m, 0x2296, zout); // ⊖ alejar
        Cv fit = new Cv();
        for (int i = 0; i < 3; i++) {
            fit.set(1 + i, 1); fit.set(1, 1 + i);
            fit.set(9 - i, 1); fit.set(9, 1 + i);
            fit.set(1 + i, 9); fit.set(1, 9 - i);
            fit.set(9 - i, 9); fit.set(9, 9 - i);
        }
        put(m, 0x26F6, fit); // ⛶ ajustar
        Cv pix = new Cv();
        for (int k : new int[]{0, 3, 7, 10}) { pix.line(0, k, 10, k); pix.line(k, 0, k, 10); }
        put(m, 0x25A6, pix); // ▦ rejilla de píxeles
        Cv blk = new Cv();
        for (int k : new int[]{0, 5, 10}) { blk.line(0, k, 10, k); blk.line(k, 0, k, 10); }
        put(m, 0x229E, blk); // ⊞ rejilla de bloques
        Cv theme = new Cv();
        theme.ring(5, 5, 4.6, 4.6, false);
        for (int y = 0; y < SIZE; y++) for (int x = 6; x < SIZE; x++) if (Math.hypot(x - 5, y - 5) <= 4.6) theme.set(x, y);
        put(m, 0x25D0, theme); // ◐ tema

        // ---------- paleta ----------
        Cv shackleClosed = art(
                "...#####...",
                "..#.....#..",
                "..#.....#..",
                "...........",
                ".#########.",
                ".####.####.",
                ".####.####.",
                ".####.####.",
                ".#########.",
                ".#########.",
                "...........");
        put(m, 0x1F512, shackleClosed); // 🔒 paleta fijada
        put(m, 0x1F513, art( // 🔓 paleta libre
                "...#####...",
                "..#.....#..",
                "..#........",
                "..#........",
                ".#########.",
                ".####.####.",
                ".####.####.",
                ".####.####.",
                ".#########.",
                ".#########.",
                "..........."));
        Cv pal = new Cv();
        pal.ring(5, 5, 5, 4.4, false);
        pal.set(2, 4); pal.set(4, 2); pal.set(7, 3);   // manchas de pintura
        pal.fill(7, 6, 2, 2);                          // agujero del pulgar
        pal.clear(6, 9); pal.clear(7, 9);              // hueco en el borde
        put(m, 0x1F3A8, pal); // 🎨 editar color
        Cv swap = new Cv();
        swap.line(1, 3, 9, 3); swap.set(8, 2); swap.set(7, 1); swap.set(8, 4); swap.set(7, 5);
        swap.line(1, 8, 9, 8); swap.set(2, 7); swap.set(3, 6); swap.set(2, 9); swap.set(3, 10);
        put(m, 0x21C4, swap); // ⇄ intercambiar

        // ---------- capas y fotogramas ----------
        put(m, 0x1F5D1, art( // 🗑 borrar
                "....###....",
                "....#.#....",
                ".#########.",
                "..#.....#..",
                "..#.#.#.#..",
                "..#.#.#.#..",
                "..#.#.#.#..",
                "..#.#.#.#..",
                "..#.....#..",
                "..#######..",
                "..........."));
        put(m, 0x1F441, art( // 👁 capa visible
                "...........",
                "...........",
                "...#####...",
                ".##.....##.",
                "#...###...#",
                "#...###...#",
                "#...###...#",
                ".##.....##.",
                "...#####...",
                "...........",
                "..........."));
        Cv hidden = new Cv();
        hidden.ring(5, 5, 4.6, 4.6, false);
        hidden.line(2, 8, 8, 2);
        put(m, 0x2298, hidden); // ⊘ capa oculta
        Cv dup = new Cv();
        dup.rect(3, 1, 7, 7);
        for (int y = 3; y < 10; y++) for (int x = 1; x < 8; x++) dup.clear(x, y);
        dup.rect(1, 3, 7, 7);
        put(m, 0x29C9, dup); // ⧉ duplicar
        Cv up = new Cv();
        for (int r = 0; r < 5; r++) up.fill(5 - r, 3 + r, 2 * r + 1, 1);
        put(m, 0x25B2, up); // ▲ subir
        put(m, 0x25BC, up.mirrorY()); // ▼ bajar
        Cv left = new Cv();
        for (int k = 0; k < 6; k++) left.fill(2 + k, 5 - k, 1, 2 * k + 1);
        for (int y = 0; y < SIZE; y++) for (int x = 8; x < SIZE; x++) left.clear(x, y);
        put(m, 0x25C0, left); // ◀ mover izquierda
        put(m, 0x25B6, left.mirrorX()); // ▶ animar / mover derecha
        Cv stop = new Cv();
        stop.fill(2, 2, 7, 7);
        put(m, 0x23F9, stop); // ⏹ parar
        put(m, 0x21CA, art( // ⇊ unir abajo
                ".....#.....",
                ".....#.....",
                ".....#.....",
                ".....#.....",
                "..#..#..#..",
                "...#.#.#...",
                "....###....",
                ".....#.....",
                "...........",
                "###########",
                "###########"));
        put(m, 0x21E9, art( // ⇩ unir abajo solo en los fotogramas elegidos
                ".....#.....",
                ".....#.....",
                ".....#.....",
                ".....#.....",
                "..#..#..#..",
                "...#.#.#...",
                "....###....",
                ".....#.....",
                "...........",
                "..#######..",
                "..#######.."));
        Cv check = new Cv();
        check.line(1, 6, 4, 9); check.line(4, 9, 10, 2);
        check.line(1, 5, 4, 8); check.line(4, 8, 10, 1);
        put(m, 0x2713, check); // ✓ aceptar
        Cv cross = new Cv();
        cross.line(2, 2, 9, 9); cross.line(9, 2, 2, 9);
        put(m, 0x2717, cross); // ✗ cancelar
        put(m, 0x1F3E0, art( // 🏠 inicio
                ".....#.....",
                "....###....",
                "...#####...",
                "..#######..",
                ".#########.",
                "..#######..",
                "..#######..",
                "..###.###..",
                "..###.###..",
                "..###.###..",
                "..........."));
        put(m, 0x26D3, art( // ⛓ enlazar celdas
                "...........",
                "..####.....",
                ".#....#....",
                ".#..#######",
                ".#..#....##",
                "..###.....#",
                "....#.....#",
                "....##...##",
                ".....#####.",
                "...........",
                "..........."));
        put(m, 0x21E5, art( // ⇥ extender al siguiente
                "...........",
                "......#....",
                ".......#...",
                "#########.#",
                "#########..",
                "#########.#",
                ".......#...",
                "......#....",
                "...........",
                "...........",
                "..........."));
        put(m, 0x2702, art( // ✂ separar
                "..#.....#..",
                "..#.....#..",
                "...#...#...",
                "....#.#....",
                ".....#.....",
                "....#.#....",
                "..###.###..",
                ".#...#...#.",
                ".#...#...#.",
                "..###.###..",
                "..........."));
        put(m, 0x2933, art( // ⤳ interpolar movimiento: de un fotograma clave al otro
                "...........",
                "...........",
                "...........",
                "........#..",
                ".........#.",
                "##.##.###.#",
                ".........#.",
                "........#..",
                "#.........#",
                "#.........#",
                "..........."));
    }
}
