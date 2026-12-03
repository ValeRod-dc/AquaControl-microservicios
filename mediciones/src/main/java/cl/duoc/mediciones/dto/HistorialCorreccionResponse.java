package cl.duoc.mediciones.dto;

import java.math.BigDecimal;
import java.time.Instant;

import cl.duoc.mediciones.modelo.EstadoMedicion;
import cl.duoc.mediciones.modelo.MedicionCorreccion;

public record HistorialCorreccionResponse(
        Long id,
        Long medicionId,
        Long corregidoPorUserId,
        Instant corregidoEn,
        BigDecimal cloroLibreAnterior,
        BigDecimal cloroLibreNuevo,
        BigDecimal phAnterior,
        BigDecimal phNuevo,
        BigDecimal temperaturaAnterior,
        BigDecimal temperaturaNueva,
        BigDecimal turbidezAnterior,
        BigDecimal turbidezNueva,
        EstadoMedicion estadoAnterior,
        EstadoMedicion estadoNuevo,
        String observacionesAnteriores,
        String observacionesNuevas) {

    public static HistorialCorreccionResponse desde(MedicionCorreccion correccion) {
        return new HistorialCorreccionResponse(
                correccion.getId(),
                correccion.getMedicion().getId(),
                correccion.getCorregidoPorUserId(),
                correccion.getCorregidoEn(),
                correccion.getCloroLibreAnterior(),
                correccion.getCloroLibreNuevo(),
                correccion.getPhAnterior(),
                correccion.getPhNuevo(),
                correccion.getTemperaturaAnterior(),
                correccion.getTemperaturaNueva(),
                correccion.getTurbidezAnterior(),
                correccion.getTurbidezNueva(),
                correccion.getEstadoAnterior(),
                correccion.getEstadoNuevo(),
                correccion.getObservacionesAnteriores(),
                correccion.getObservacionesNuevas());
    }
}
