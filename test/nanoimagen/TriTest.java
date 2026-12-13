package nanoimagen;

import nanoimagen.editor.Raster;

public class TriTest {
    static void show(int x0,int y0,int x1,int y1,int mode,int size){
        int w = 20, h = 14;
        int[] px = new int[w * h];
        Raster r = new Raster().bind(px, w, h, null);
        r.size = size;
        r.triangle(x0, y0, x1, y1, mode, 1, 2);
        System.out.println("bbox " + x0+","+y0+"-"+x1+","+y1+" modo " + mode + " grosor " + size);
        for (int y = 0; y < h; y++) {
            StringBuilder sb = new StringBuilder();
            for (int x = 0; x < w; x++) sb.append(px[y * w + x] == 0 ? '.' : px[y * w + x] == 1 ? '#' : 'o');
            System.out.println(sb);
        }
    }
    public static void main(String[] a) {
        show(1,1,10,6,0,1);
        show(1,1,10,12,2,1);
        show(2,1,12,12,2,2);   // ancho impar
        show(3,1,5,3,1,1);     // minúsculo
    }
}
