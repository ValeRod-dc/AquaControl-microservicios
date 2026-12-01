package cl.duoc.alertas.dto;

import java.time.LocalDateTime;

import cl.duoc.alertas.modelo.EstadoMedicion;

public record MedicionResumen(
        Long id,
        Long puntoId,
        EstadoMedicion estado,
        LocalDateTime fechaHora) {
}
