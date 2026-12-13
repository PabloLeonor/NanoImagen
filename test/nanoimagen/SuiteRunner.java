package nanoimagen;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Ejecuta una de las pruebas (clases con main) en su propio proceso Java y dice si ha ido bien.
 * Una prueba va bien si termina con código 0 y no imprime ninguna línea de fallo (FAIL, FALLA, FALLOS).
 */
public final class SuiteRunner {
    public static final class Result {
        public final int exit;
        public final String output;
        public final List<String> failures;
        Result(int exit, String output, List<String> failures) { this.exit = exit; this.output = output; this.failures = failures; }
        public boolean ok() { return exit == 0 && failures.isEmpty(); }
    }

    private SuiteRunner() { }

    public static Result run(String className, String... args) throws Exception {
        String cp = System.getProperty("nano.classes", System.getProperty("java.class.path"));
        List<String> cmd = new ArrayList<>();
        cmd.add(System.getProperty("java.home") + File.separator + "bin" + File.separator + "java");
        cmd.add("-Dfile.encoding=UTF-8");
        cmd.add("-cp");
        cmd.add(cp);
        cmd.add("nanoimagen." + className);
        for (String a : args) cmd.add(a);
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        StringBuilder out = new StringBuilder();
        List<String> failures = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                out.append(line).append('\n');
                String t = line.trim();
                if (t.startsWith("FAIL") || t.startsWith("FALLA") || t.matches("\\d+ FALLOS")) failures.add(line);
            }
        }
        return new Result(p.waitFor(), out.toString(), failures);
    }
}
