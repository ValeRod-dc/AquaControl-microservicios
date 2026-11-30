package cl.duoc.mediciones.dto;

import cl.duoc.mediciones.modelo.Granja;

public record GranjaResponse(Long id, String codigo, String nombre) {

    public static GranjaResponse desde(Granja granja) {
        return new GranjaResponse(granja.getId(), granja.getCodigo(), granja.getNombre());
    }
}
