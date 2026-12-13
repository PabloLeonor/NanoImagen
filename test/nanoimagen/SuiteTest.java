package nanoimagen;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.GraphicsEnvironment;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Pruebas de Nano imagen para Maven (`mvn test`). Cada una se ejecuta en su propio proceso. */
class SuiteTest {

    /** Pruebas sin ventana: modelo, ficheros, idiomas, plugins... */
    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "Feat", "Feat2", "Feat3", "TriTest", "PluginTest", "IndexTest", "RotTest", "LauncherTest", "I18nTest" })
    void sinVentana(String prueba) throws Exception {
        comprobar(prueba);
    }

    /** Pruebas que abren la aplicación de verdad: necesitan pantalla (en Linux, `xvfb-run`). */
    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "Feat4", "FrameTest", "ResizeTest" })
    void conVentana(String prueba) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "sin pantalla: se salta " + prueba);
        comprobar(prueba);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "IoTest", "E2E" })
    void conCarpetaTemporal(String prueba) throws Exception {
        assumeFalse("E2E".equals(prueba) && GraphicsEnvironment.isHeadless(), "sin pantalla: se salta E2E");
        java.io.File dir = java.nio.file.Files.createTempDirectory("nano-test").toFile();
        SuiteRunner.Result r = SuiteRunner.run(prueba, dir.getAbsolutePath());
        assertTrue(r.ok(), prueba + " ha fallado (código " + r.exit + "):\n" + String.join("\n", r.failures) + "\n" + tail(r.output));
    }

    private static void comprobar(String prueba) throws Exception {
        SuiteRunner.Result r = SuiteRunner.run(prueba);
        assertTrue(r.ok(), prueba + " ha fallado (código " + r.exit + "):\n" + String.join("\n", r.failures) + "\n" + tail(r.output));
    }

    private static String tail(String s) {
        return s.length() <= 2000 ? s : "..." + s.substring(s.length() - 2000);
    }
}
