package cl.duoc.usuariosacceso.error;

public class ServicioDependenciaException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ServicioDependenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
