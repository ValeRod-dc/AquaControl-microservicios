package cl.duoc.mediciones.dto;

public record PuntoCatalogoResponse(
        Long id,
        Long granjaId,
        String granja,
        String codigo,
        String nombre,
        String galpon,
        String tipo) {
}
