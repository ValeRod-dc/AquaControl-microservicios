package cl.duoc.alertas.error;

public class ServicioDependenciaException extends RuntimeException {
    public ServicioDependenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
