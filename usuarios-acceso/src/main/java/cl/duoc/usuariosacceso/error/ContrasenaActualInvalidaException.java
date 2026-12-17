package cl.duoc.usuariosacceso.error;

public class ContrasenaActualInvalidaException extends RuntimeException {

    public ContrasenaActualInvalidaException() {
        super("La contraseña actual es incorrecta");
    }
}
