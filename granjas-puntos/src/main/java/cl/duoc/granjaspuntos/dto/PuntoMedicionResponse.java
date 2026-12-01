package cl.duoc.granjaspuntos.dto;

import cl.duoc.granjaspuntos.modelo.PuntoMedicion;

public record PuntoMedicionResponse(
        Long id,
        Long granjaId,
        String granja,
        String codigo,
        String nombre,
        String galpon,
        String tipo) {

    public static PuntoMedicionResponse desde(PuntoMedicion punto) {
        return new PuntoMedicionResponse(
                punto.getId(),
                punto.getGranja().getId(),
                punto.getGranja().getNombre(),
                punto.getCodigo(),
                punto.getNombre(),
                punto.getGalpon(),
                punto.getTipo());
    }
}
