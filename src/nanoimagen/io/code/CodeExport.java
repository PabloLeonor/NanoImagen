package nanoimagen.io.code;

import java.io.IOException;

import nanoimagen.model.Project;

/** Convierte el dibujo en código fuente: texto plano, struct de C, y objetos de C++, Python, Java, Kotlin y JavaScript. */
public final class CodeExport {
    private CodeExport() {}

    public static String generate(Project p, CodeLang lang, boolean indexed, String rawName) throws IOException {
        return generate(p, lang, indexed, rawName, 0);
    }

    /** @param colors 0 = tal cual; mayor que 0 = reducir a ese número de colores al indexar */
    public static String generate(Project p, CodeLang lang, boolean indexed, String rawName, int colors) throws IOException {
        return lang.emitter.emit(CodeData.of(p, indexed, rawName, colors));
    }

    /** Nombre de archivo sugerido (sin extensión): en Java la clase pública debe llamarse como el archivo. */
    public static String suggestedStem(CodeLang lang, String stem) {
        return lang == CodeLang.JAVA ? CodeText.pascal(stem) : stem;
    }
}
