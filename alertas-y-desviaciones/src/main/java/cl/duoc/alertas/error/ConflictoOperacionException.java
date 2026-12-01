package cl.duoc.alertas.error;

public class ConflictoOperacionException extends RuntimeException {
    public ConflictoOperacionException(String mensaje) {
        super(mensaje);
    }
}
