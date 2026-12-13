package nanoimagen;

/** El lanzador del .jar decide bien si el Java es lo bastante nuevo. */
public class LauncherTest {
    static int fails = 0;
    static void check(boolean c, String m) { System.out.println((c ? "OK   " : "FAIL ") + m); if (!c) fails++; }

    public static void main(String[] a) {
        check(Launcher.major("1.8") == 8, "Java 8 se lee como 8 (y se rechaza: < 11)");
        check(Launcher.major("9") == 9, "Java 9");
        check(Launcher.major("11") == 11, "Java 11 (2018) se acepta");
        check(Launcher.major("13") == 13 && Launcher.major("17") == 17 && Launcher.major("21") == 21, "Java 13, 17 y 21 se aceptan");
        check(Launcher.major("11.0.2") == 11, "versión con puntos");
        check(Launcher.major("rara") >= 11, "una versión rara no bloquea el arranque");
        System.out.println(fails == 0 ? "TODO OK" : fails + " FALLOS");
        if (fails > 0) System.exit(1);
    }
}
