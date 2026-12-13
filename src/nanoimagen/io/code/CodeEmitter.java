package nanoimagen.io.code;

/** Convierte los datos del dibujo en código fuente de un lenguaje. */
public interface CodeEmitter {
    String emit(CodeData d);
}
