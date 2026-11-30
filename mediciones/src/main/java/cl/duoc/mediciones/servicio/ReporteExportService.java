package cl.duoc.mediciones.servicio;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import cl.duoc.mediciones.dto.ReporteMedicionesResponse;
import cl.duoc.mediciones.dto.ReportePuntoResponse;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class ReporteExportService {

    public byte[] generarPdf(ReporteMedicionesResponse reporte) throws IOException {
        List<String> lineas = lineasReporte(reporte);
        try (PDDocument documento = new PDDocument();
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font negrita = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDPageContentStream contenido = null;
            float y = 0;
            try {
                for (int indice = 0; indice < lineas.size(); indice++) {
                    if (contenido == null || y < 60) {
                        if (contenido != null) contenido.close();
                        PDPage pagina = new PDPage(PDRectangle.LETTER);
                        documento.addPage(pagina);
                        contenido = new PDPageContentStream(documento, pagina);
                        y = pagina.getMediaBox().getHeight() - 50;
                    }
                    contenido.beginText();
                    contenido.setFont(indice == 0 ? negrita : regular, indice == 0 ? 16 : 10);
                    contenido.newLineAtOffset(45, y);
                    contenido.showText(textoPdf(lineas.get(indice)));
                    contenido.endText();
                    y -= indice == 0 ? 28 : 17;
                }
            } finally {
                if (contenido != null) contenido.close();
            }
            documento.save(salida);
            return salida.toByteArray();
        }
    }

    public byte[] generarExcel(ReporteMedicionesResponse reporte) throws IOException {
        try (XSSFWorkbook libro = new XSSFWorkbook();
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            CellStyle encabezado = libro.createCellStyle();
            Font fuenteEncabezado = libro.createFont();
            fuenteEncabezado.setBold(true);
            encabezado.setFont(fuenteEncabezado);

            Sheet resumen = libro.createSheet("Resumen");
            agregarFila(resumen, 0, encabezado, "Indicador", "Valor");
            List<String[]> datos = List.of(
                    new String[] { "Fecha desde", valor(reporte.fechaDesde()) },
                    new String[] { "Fecha hasta", valor(reporte.fechaHasta()) },
                    new String[] { "Granja ID", valor(reporte.granjaId()) },
                    new String[] { "Punto ID", valor(reporte.puntoId()) },
                    new String[] { "Total mediciones", valor(reporte.totalMediciones()) },
                    new String[] { "Promedio cloro libre", valor(reporte.promedioCloroLibre()) },
                    new String[] { "Mínimo cloro libre", valor(reporte.minimoCloroLibre()) },
                    new String[] { "Máximo cloro libre", valor(reporte.maximoCloroLibre()) },
                    new String[] { "Promedio pH", valor(reporte.promedioPh()) },
                    new String[] { "Promedio temperatura", valor(reporte.promedioTemperatura()) },
                    new String[] { "Promedio turbidez", valor(reporte.promedioTurbidez()) },
                    new String[] { "Alertas abiertas", valor(reporte.alertasAbiertas()) },
                    new String[] { "Alertas cerradas", valor(reporte.alertasCerradas()) },
                    new String[] { "Acciones correctivas", valor(reporte.accionesCorrectivas()) });
            int fila = 1;
            for (String[] dato : datos) agregarFila(resumen, fila++, null, dato);
            for (Map.Entry<String, Long> estado : reporte.medicionesPorEstado().entrySet()) {
                agregarFila(resumen, fila++, null, "Mediciones " + estado.getKey(), valor(estado.getValue()));
            }
            ajustarColumnas(resumen, 2);

            Sheet comparacion = libro.createSheet("Por punto");
            agregarFila(comparacion, 0, encabezado, "Punto ID", "Código", "Granja ID", "Granja",
                    "Total mediciones", "Promedio cloro", "Mínimo cloro", "Máximo cloro");
            int indice = 1;
            for (ReportePuntoResponse punto : reporte.comparacionPorPunto()) {
                agregarFila(comparacion, indice++, null,
                        valor(punto.puntoId()), punto.codigoPunto(), valor(punto.granjaId()), punto.granja(),
                        valor(punto.totalMediciones()), valor(punto.promedioCloroLibre()),
                        valor(punto.minimoCloroLibre()), valor(punto.maximoCloroLibre()));
            }
            ajustarColumnas(comparacion, 8);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private List<String> lineasReporte(ReporteMedicionesResponse reporte) {
        List<String> lineas = new ArrayList<>();
        lineas.add("Reporte de mediciones");
        lineas.add("Periodo: " + valor(reporte.fechaDesde()) + " a " + valor(reporte.fechaHasta()));
        lineas.add("Granja ID: " + valor(reporte.granjaId()) + " | Punto ID: " + valor(reporte.puntoId()));
        lineas.add("Total mediciones: " + reporte.totalMediciones());
        lineas.add("Cloro libre promedio/minimo/maximo: " + valor(reporte.promedioCloroLibre()) + " / "
                + valor(reporte.minimoCloroLibre()) + " / " + valor(reporte.maximoCloroLibre()));
        lineas.add("Promedio pH: " + valor(reporte.promedioPh()));
        lineas.add("Promedio temperatura: " + valor(reporte.promedioTemperatura()));
        lineas.add("Promedio turbidez: " + valor(reporte.promedioTurbidez()));
        reporte.medicionesPorEstado().forEach((estado, cantidad) ->
                lineas.add("Mediciones " + estado + ": " + cantidad));
        lineas.add("Alertas abiertas/cerradas: " + reporte.alertasAbiertas() + " / "
                + reporte.alertasCerradas());
        lineas.add("Acciones correctivas: " + reporte.accionesCorrectivas());
        lineas.add("");
        lineas.add("Comparacion por punto");
        lineas.add("Punto | Granja | Total | Promedio cloro | Minimo | Maximo");
        for (ReportePuntoResponse punto : reporte.comparacionPorPunto()) {
            lineas.add(punto.codigoPunto() + " | " + punto.granja() + " | " + punto.totalMediciones()
                    + " | " + valor(punto.promedioCloroLibre()) + " | " + valor(punto.minimoCloroLibre())
                    + " | " + valor(punto.maximoCloroLibre()));
        }
        return lineas;
    }

    private void agregarFila(Sheet hoja, int indice, CellStyle estilo, String... valores) {
        Row fila = hoja.createRow(indice);
        for (int columna = 0; columna < valores.length; columna++) {
            var celda = fila.createCell(columna);
            celda.setCellValue(valores[columna] == null ? "" : valores[columna]);
            if (estilo != null) celda.setCellStyle(estilo);
        }
    }

    private void ajustarColumnas(Sheet hoja, int cantidad) {
        for (int columna = 0; columna < cantidad; columna++) hoja.autoSizeColumn(columna);
    }

    private String textoPdf(String texto) {
        String normalizado = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return normalizado.replaceAll("[^\\x20-\\x7E]", "?");
    }

    private String valor(Object valor) {
        return valor == null ? "Sin filtro" : valor.toString();
    }
}
