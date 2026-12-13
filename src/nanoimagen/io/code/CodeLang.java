package nanoimagen.io.code;

/** Lenguajes de salida del exportador de código. */
public enum CodeLang {
    STRING("Texto (string)", "txt", new StringEmitter()), C("C (struct)", "h", new CEmitter()),
    CPP("C++ (objeto)", "hpp", new CppEmitter()), PYTHON("Python (objeto)", "py", new PythonEmitter()),
    JAVA("Java (objeto)", "java", new JavaEmitter()), KOTLIN("Kotlin (objeto)", "kt", new KotlinEmitter()),
    JS("JavaScript (objeto)", "js", new JsEmitter());

    public final String label, ext;
    public final CodeEmitter emitter;

    CodeLang(String label, String ext, CodeEmitter emitter) {
        this.label = label;
        this.ext = ext;
        this.emitter = emitter;
    }
}
