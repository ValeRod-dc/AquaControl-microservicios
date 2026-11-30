package cl.duoc.mediciones.dto;

import cl.duoc.mediciones.modelo.PuntoMedicion;

public record PuntoMedicionResponse(
        Long id,
        Long granjaId,
        String granja,
        String codigo,
        String galpon,
        String ubicacion,
        String tipo) {

    public static PuntoMedicionResponse desde(PuntoMedicion punto) {
        return new PuntoMedicionResponse(
                punto.getId(),
                punto.getGranja().getId(),
                punto.getGranja().getNombre(),
                punto.getCodigo(),
                punto.getGalpon(),
                punto.getUbicacion(),
                punto.getTipo());
    }
}
