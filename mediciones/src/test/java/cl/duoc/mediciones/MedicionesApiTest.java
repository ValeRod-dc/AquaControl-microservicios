package cl.duoc.mediciones;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import cl.duoc.mediciones.modelo.EstadoMedicion;
import cl.duoc.mediciones.modelo.Medicion;
import cl.duoc.mediciones.repositorio.MedicionRepository;
import cl.duoc.mediciones.repositorio.AlertaRepository;
import cl.duoc.mediciones.servicio.SimuladorMediciones;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mock.web.MockMultipartFile;
import javax.crypto.SecretKey;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(MedicionesApiTest.JwtTestConfig.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:mediciones-tests;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "security.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE="
})
class MedicionesApiTest {

    @TestConfiguration
    static class JwtTestConfig {
        @Bean
        JwtEncoder testJwtEncoder(SecretKey secretKey) {
            return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MedicionRepository mediciones;

    @Autowired
    private AlertaRepository alertas;

    @Autowired
    private SimuladorMediciones simulador;

    private String tokenOperario;
    private String tokenSupervisor;
    private String tokenJefatura;

    @BeforeEach
    void crearTokens() {
        tokenOperario = token(12L, "ROLE_OPERARIO");
        tokenSupervisor = token(20L, "ROLE_SUPERVISOR");
        tokenJefatura = token(30L, "ROLE_JEFATURA");
    }

    @Test
    void endpointsExigenUnJwtValido() throws Exception {
        mockMvc.perform(get("/api/v1/mediciones"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Se requiere un token JWT válido"));

        mockMvc.perform(get("/api/v1/mediciones")
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void operarioCreaMedicionConIdentidadDelTokenYEstadoCalculadoPorElServidor() throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "puntoId": 2,
                                  "cloroLibre": 1.85,
                                  "ph": 6.80,
                                  "temperatura": 18.50,
                                  "turbidez": 2.300,
                                  "fechaHora": "2026-11-30T10:30:00",
                                  "observaciones": "Cloro bajo en el bebedero A-2",
                                  "evidenciaUri": "content://evidencia/agua-2.jpg",
                                  "clientRequestId": "d2719b4e-79f8-4a56-9b1d-7dc7bf62e123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.registradoPorUserId").value(12))
                .andExpect(jsonPath("$.estado").value("CRITICO"))
                .andExpect(jsonPath("$.puntoId").value(2))
                .andExpect(jsonPath("$.observaciones").value("Cloro bajo en el bebedero A-2"))
                .andReturn();

        JsonNode respuesta = objectMapper.readTree(resultado.getResponse().getContentAsString());
        assertEquals(12L, respuesta.path("registradoPorUserId").asLong());
        assertEquals("CRITICO", respuesta.path("estado").asText());
    }

    @Test
    void repetirUnaSolicitudConLaMismaClaveNoDuplicaLaMedicion() throws Exception {
        String solicitud = """
                {
                  "puntoId": 2,
                  "cloroLibre": 4.20,
                  "ph": 7.20,
                  "temperatura": 18.50,
                  "turbidez": 2.300,
                  "clientRequestId": "d2719b4e-79f8-4a56-9b1d-7dc7bf62e123"
                }
                """;

        mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud))
                .andExpect(status().isCreated());

        assertEquals(1, mediciones.count());
    }

    @Test
    void noPermiteReutilizarLaClaveDeOtroUsuario() throws Exception {
        String solicitud = """
                {
                  "puntoId": 2,
                  "cloroLibre": 4.20,
                  "ph": 7.20,
                  "temperatura": 18.50,
                  "turbidez": 2.300,
                  "clientRequestId": "d2719b4e-79f8-4a56-9b1d-7dc7bf62e123"
                }
                """;

        mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("otro usuario")));

        assertEquals(1, mediciones.count());
    }

    @Test
    void operarioSoloListaYConsultaSusPropiasMediciones() throws Exception {
        mediciones.saveAll(List.of(
                medicion(12L, 1L, "4.200"),
                medicion(20L, 5L, "2.500")));

        mockMvc.perform(get("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[0].registradoPorUserId").value(12));

        mockMvc.perform(get("/api/v1/mediciones/{id}", idDeOperario())
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isOk());
    }

    @Test
    void supervisorPuedeConsultarTodasYOperarioNoPuedeLeerRegistroAjeno() throws Exception {
        mediciones.saveAll(List.of(
                medicion(12L, 1L, "4.200"),
                medicion(20L, 5L, "2.500")));
        Long idAjeno = mediciones.findAll().stream()
                .filter(item -> item.getRegistradoPorUserId().equals(20L))
                .findFirst().orElseThrow().getId();

        mockMvc.perform(get("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(2));

        mockMvc.perform(get("/api/v1/mediciones/{id}", idAjeno)
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .param("estado", "ADVERTENCIA")
                        .param("pagina", "0")
                        .param("tamano", "10"))
                .andExpect(status().isOk());
    }

    @Test
    void validaLosRangosYRechazaFiltrosDePaginacionInvalidos() throws Exception {
        mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "puntoId": 1,
                                  "cloroLibre": 11.000,
                                  "ph": 7.00,
                                  "temperatura": 18.00,
                                  "turbidez": 1.000
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("inválidos")))
                .andExpect(jsonPath("$.campos.cloroLibre").exists());

        mockMvc.perform(get("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .param("tamano", "500"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void swaggerDescribeElBearerYLosEjemplosDeMedicion() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Mediciones API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.schemas.CrearMedicionRequest.properties.cloroLibre.example")
                        .value(4.20))
                .andExpect(jsonPath("$.components.schemas.MedicionResponse.properties.estado.example")
                        .value("NORMAL"));
    }

    @Test
    void rechazaEvidenciaConFormatoNoPermitido() throws Exception {
        Medicion registrada = mediciones.save(medicion(12L, 1L, "4.200"));
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "documento.txt", "text/plain", "contenido".getBytes());

        mockMvc.perform(multipart("/api/v1/mediciones/{id}/evidencia", registrada.getId())
                        .file(archivo)
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("Formato no permitido")));
    }

    @Test
    void generaReporteCompletoDeJefatura() throws Exception {
        mediciones.saveAll(List.of(
                medicion(12L, 1L, "4.200"),
                medicion(12L, 1L, "2.500"),
                medicion(20L, 5L, "1.500")));

        mockMvc.perform(get("/api/v1/mediciones/reporte")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .param("puntoId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMediciones").value(2))
                .andExpect(jsonPath("$.promedioCloroLibre").value(3.35))
                .andExpect(jsonPath("$.medicionesPorEstado.NORMAL").value(1))
                .andExpect(jsonPath("$.medicionesPorEstado.ADVERTENCIA").value(1));
    }

    @Test
    void exportaReporteFiltradoEnPdfYExcel() throws Exception {
        mediciones.saveAll(List.of(
                medicion(12L, 1L, "4.200"),
                medicion(12L, 1L, "2.500"),
                medicion(20L, 5L, "1.500")));

        byte[] pdf = mockMvc.perform(get("/api/v1/mediciones/reporte/pdf")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .param("puntoId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(new String(pdf, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF"));

        byte[] excel = mockMvc.perform(get("/api/v1/mediciones/reporte/excel")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .param("puntoId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")))
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(excel.length > 4);
        assertEquals('P', (char) excel[0]);
        assertEquals('K', (char) excel[1]);
        try (XSSFWorkbook libro = new XSSFWorkbook(new java.io.ByteArrayInputStream(excel))) {
            assertEquals("Resumen", libro.getSheetAt(0).getSheetName());
            assertEquals("Por punto", libro.getSheetAt(1).getSheetName());
            assertEquals("Total mediciones", libro.getSheetAt(0).getRow(5).getCell(0).getStringCellValue());
        }
    }

    @Test
    void soloJefaturaPuedeExportarReportes() throws Exception {
        mockMvc.perform(get("/api/v1/mediciones/reporte/pdf")
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/mediciones/reporte/excel")
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isForbidden());
    }

    @Test
    void catalogoRespetaElAlcanceDeGranjasDelOperario() throws Exception {
        mockMvc.perform(get("/api/v1/catalogo/granjas")
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Granja El Roble"));

        mockMvc.perform(get("/api/v1/catalogo/puntos")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .param("granjaId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void generaAlertaRegistraAccionYSoloSupervisorLaCierraConVerificacionNormal() throws Exception {
        MvcResult medicionFueraRango = mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "puntoId": 2,
                                  "cloroLibre": 2.50,
                                  "ph": 6.80,
                                  "temperatura": 18.50,
                                  "turbidez": 2.300,
                                  "fechaHora": "2026-11-30T10:00:00"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long medicionId = objectMapper.readTree(medicionFueraRango.getResponse().getContentAsString())
                .path("id").asLong();

        MvcResult alertaResult = mockMvc.perform(get("/api/v1/alertas")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .param("estado", "ABIERTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("CLORO_INSUFICIENTE"))
                .andExpect(jsonPath("$[0].severidad").value("ADVERTENCIA"))
                .andReturn();
        long alertaId = objectMapper.readTree(alertaResult.getResponse().getContentAsString())
                .get(0).path("id").asLong();
        assertEquals(1, alertas.count());

        mockMvc.perform(post("/api/v1/alertas/{id}/acciones", alertaId)
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"descripcion":"Se ajustó la dosificación y se limpió el dosificador"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PROCESO"))
                .andExpect(jsonPath("$.acciones[0].responsableUserId").value(12));

        MvcResult verificacion = mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "puntoId": 2,
                                  "cloroLibre": 4.00,
                                  "ph": 7.00,
                                  "temperatura": 18.00,
                                  "turbidez": 1.000,
                                  "fechaHora": "2026-11-30T11:00:00"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long verificacionId = objectMapper.readTree(verificacion.getResponse().getContentAsString())
                .path("id").asLong();

        mockMvc.perform(post("/api/v1/alertas/{id}/cerrar", alertaId)
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medicionVerificacionId\":" + verificacionId + "}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/alertas/{id}/cerrar", alertaId)
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"medicionVerificacionId\":" + verificacionId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.medicionId").value(medicionId))
                .andExpect(jsonPath("$.medicionVerificacionId").value(verificacionId));
    }

    @Test
    void jefaturaSoloConsultaYReportaYSupervisorRespetaPuntosAsignados() throws Exception {
        mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"puntoId":1,"cloroLibre":4.00,"ph":7.00,"temperatura":18.00,"turbidez":1.000}
                                """))
                .andExpect(status().isForbidden());

        Medicion ajenaAlSupervisor = mediciones.save(medicion(12L, 3L, "4.20"));
        mockMvc.perform(get("/api/v1/mediciones/{id}", ajenaAlSupervisor.getId())
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/mediciones/reporte")
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isForbidden());
    }

    @Test
    void simuladorGeneraUnaMedicionParaCadaUnoDeLosDocePuntos() {
        simulador.generarMediciones();

        assertEquals(12, mediciones.count());
        assertEquals(12, mediciones.findAll().stream()
                .filter(medicion -> medicion.getRegistradoPorUserId().equals(0L))
                .count());
    }

    private String token(long userId, String role) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("usuarios-acceso")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .subject("usuario-" + userId + "@empresa.cl")
                .claim("userId", userId)
                .claim("roles", List.of(role))
                .claim("granjaIds", role.equals("ROLE_OPERARIO") ? List.of(1L) : List.of())
                .claim("puntoIds", role.equals("ROLE_SUPERVISOR") ? List.of(1L, 2L, 5L) : List.of())
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private Medicion medicion(long userId, long pointId, String cloro) {
        BigDecimal valor = new BigDecimal(cloro);
        EstadoMedicion estado = valor.compareTo(new BigDecimal("2.00")) < 0
                || valor.compareTo(new BigDecimal("6.00")) > 0
                ? EstadoMedicion.CRITICO
                : valor.compareTo(new BigDecimal("3.00")) < 0
                        || valor.compareTo(new BigDecimal("5.00")) > 0
                        ? EstadoMedicion.ADVERTENCIA
                        : EstadoMedicion.NORMAL;
        return new Medicion(
                pointId,
                userId,
                valor,
                new BigDecimal("7.20"),
                new BigDecimal("18.50"),
                new BigDecimal("2.300"),
                LocalDateTime.of(2026, 11, 30, 10, 30),
                estado,
                "",
                null,
                null);
    }

    private Long idDeOperario() {
        return mediciones.findAll().stream()
                .filter(item -> item.getRegistradoPorUserId().equals(12L))
                .findFirst().orElseThrow().getId();
    }
}
