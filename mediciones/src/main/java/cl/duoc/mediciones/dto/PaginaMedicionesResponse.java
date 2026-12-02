package cl.duoc.mediciones.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

public record PaginaMedicionesResponse(
        @Schema(description = "Mediciones de la página solicitada")
        List<MedicionResponse> contenido,
        @Schema(description = "Número de página solicitado (base cero)", example = "0")
        int pagina,
        @Schema(description = "Cantidad máxima de resultados por página", example = "20")
        int tamano,
        @Schema(description = "Total de registros que coinciden con los filtros", example = "85")
        long totalElementos,
        @Schema(description = "Cantidad total de páginas", example = "5")
        int totalPaginas) {
}
