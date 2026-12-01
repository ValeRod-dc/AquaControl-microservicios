package cl.duoc.granjaspuntos.error;

public class ConflictoOperacionException extends RuntimeException {

    public ConflictoOperacionException(String mensaje) {
        super(mensaje);
    }
}
