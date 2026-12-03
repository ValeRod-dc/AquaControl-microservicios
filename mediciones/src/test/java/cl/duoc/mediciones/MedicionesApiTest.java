package cl.duoc.mediciones;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import jakarta.validation.ValidatorFactory;
import cl.duoc.mediciones.dto.CrearMedicionRequest;
import cl.duoc.mediciones.dto.GranjaCatalogoResponse;
import cl.duoc.mediciones.dto.PuntoCatalogoResponse;
import cl.duoc.mediciones.dto.AlertaCatalogoResponse;
import cl.duoc.mediciones.dto.AccionCorrectivaCatalogoResponse;
import cl.duoc.mediciones.error.ServicioDependenciaException;
import cl.duoc.mediciones.servicio.AlertasClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import cl.duoc.mediciones.modelo.EstadoMedicion;
import cl.duoc.mediciones.modelo.Medicion;
import cl.duoc.mediciones.repositorio.MedicionRepository;
import cl.duoc.mediciones.servicio.SimuladorMediciones;
import cl.duoc.mediciones.servicio.CatalogoPuntosClient;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(MedicionesApiTest.JwtTestConfig.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:mediciones-tests;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "mediciones.simulador.enabled=true",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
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
    private ValidatorFactory validatorFactory;

    @Autowired
    private MedicionRepository mediciones;

    @Autowired
    private SimuladorMediciones simulador;

    @MockitoBean
    private CatalogoPuntosClient catalogo;

    @MockitoBean
    private AlertasClient alertasClient;

    private String tokenOperario;
    private String tokenSupervisor;
    private String tokenJefatura;

    @BeforeEach
    void crearTokens() {
        when(alertasClient.listar(any(), nullable(Long.class), nullable(Long.class),
                nullable(LocalDateTime.class), nullable(LocalDateTime.class)))
                .thenReturn(List.of());
        when(catalogo.listarGranjas(any())).thenReturn(List.of(
                new GranjaCatalogoResponse(1L, "G1", "Granja El Roble", "Melipilla", null, null),
                new GranjaCatalogoResponse(2L, "G2", "Granja Los Aromos", "San Antonio", null, null),
                new GranjaCatalogoResponse(3L, "G3", "Granja La Esperanza", "Talagante", null, null)));
        when(catalogo.listarPuntos(any())).thenReturn(List.of(
                new PuntoCatalogoResponse(1L, 1L, "Granja El Roble", "A-1", "Bebedero Galpón A-1",
                        "Galpón A", "BEBEDERO"),
                new PuntoCatalogoResponse(2L, 1L, "Granja El Roble", "A-2", "Bebedero Galpón A-2",
                        "Galpón A", "BEBEDERO"),
                new PuntoCatalogoResponse(3L, 1L, "Granja El Roble", "G1-EST", "Estanque Principal G1",
                        "Galpón A", "ESTANQUE"),
                new PuntoCatalogoResponse(4L, 1L, "Granja El Roble", "G1-LIN", "Línea Distribución G1",
                        "Galpón A", "DISTRIBUCION"),
                new PuntoCatalogoResponse(5L, 2L, "Granja Los Aromos", "B-1", "Bebedero Galpón B-1",
                        "Galpón B", "BEBEDERO"),
                new PuntoCatalogoResponse(6L, 2L, "Granja Los Aromos", "B-2", "Bebedero Galpón B-2",
                        "Galpón B", "BEBEDERO"),
                new PuntoCatalogoResponse(7L, 2L, "Granja Los Aromos", "G2-EST", "Estanque Principal G2",
                        "Galpón B", "ESTANQUE"),
                new PuntoCatalogoResponse(8L, 2L, "Granja Los Aromos", "G2-LIN", "Línea Distribución G2",
                        "Galpón B", "DISTRIBUCION"),
                new PuntoCatalogoResponse(9L, 3L, "Granja La Esperanza", "C-1", "Bebedero Galpón C-1",
                        "Galpón C", "BEBEDERO"),
                new PuntoCatalogoResponse(10L, 3L, "Granja La Esperanza", "C-2", "Bebedero Galpón C-2",
                        "Galpón C", "BEBEDERO"),
                new PuntoCatalogoResponse(11L, 3L, "Granja La Esperanza", "G3-EST", "Estanque Principal G3",
                        "Galpón C", "ESTANQUE"),
                new PuntoCatalogoResponse(12L, 3L, "Granja La Esperanza", "G3-LIN", "Línea Distribución G3",
                        "Galpón C", "DISTRIBUCION")));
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
    void validatorComparaFechasConLaHoraDeChile() {
        assertEquals(
                ZoneId.of("America/Santiago"),
                validatorFactory.getClockProvider().getClock().getZone());

        var solicitud = new CrearMedicionRequest(
                1L,
                new BigDecimal("4.00"),
                new BigDecimal("7.00"),
                new BigDecimal("18.00"),
                new BigDecimal("2.000"),
                LocalDateTime.now(ZoneId.of("America/Santiago")).plusMinutes(1),
                null,
                null,
                UUID.randomUUID().toString());

        assertTrue(validatorFactory.getValidator().validate(solicitud).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("fechaHora")));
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
    void permiteDejarTemperaturaYTurbidezVaciasEnUnaMedicion() throws Exception {
        mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "puntoId": 2,
                                  "cloroLibre": 4.20,
                                  "ph": 7.20,
                                  "temperatura": null,
                                  "turbidez": null
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.temperatura").value(nullValue()))
                .andExpect(jsonPath("$.turbidez").value(nullValue()));
    }

    @Test
    void soloSupervisorPuedeCorregirUnaMedicionYDejarCamposOpcionalesNulos() throws Exception {
        Medicion registrada = mediciones.save(medicion(12L, 1L, "2.500"));
        String solicitud = """
                {
                  "cloroLibre": 4.20,
                  "ph": 7.10,
                  "temperatura": null,
                  "turbidez": null,
                  "observaciones": "Corrección verificada"
                }
                """;

        mockMvc.perform(put("/api/v1/mediciones/{id}", registrada.getId())
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/mediciones/{id}", registrada.getId())
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cloroLibre").value(4.20))
                .andExpect(jsonPath("$.ph").value(7.10))
                .andExpect(jsonPath("$.temperatura").value(nullValue()))
                .andExpect(jsonPath("$.turbidez").value(nullValue()))
                .andExpect(jsonPath("$.estado").value("NORMAL"))
                .andExpect(jsonPath("$.observaciones").value("Corrección verificada"));
    }

    @Test
    void cadaCorreccionConservaValoresAnterioresNuevosResponsableYFecha() throws Exception {
        Medicion registrada = mediciones.save(medicion(12L, 1L, "2.500"));
        String primeraCorreccion = """
                {
                  "cloroLibre": 4.20,
                  "ph": 7.10,
                  "temperatura": null,
                  "turbidez": null,
                  "observaciones": "Primera corrección"
                }
                """;
        String segundaCorreccion = """
                {
                  "cloroLibre": 4.50,
                  "ph": 7.30,
                  "temperatura": 20.10,
                  "turbidez": 1.230,
                  "observaciones": "Segunda corrección"
                }
                """;

        mockMvc.perform(put("/api/v1/mediciones/{id}", registrada.getId())
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(primeraCorreccion))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/mediciones/{id}", registrada.getId())
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(segundaCorreccion))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/mediciones/{id}/historial-correcciones", registrada.getId())
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/mediciones/{id}/historial-correcciones", registrada.getId())
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].medicionId").value(registrada.getId()))
                .andExpect(jsonPath("$[0].corregidoPorUserId").value(20))
                .andExpect(jsonPath("$[0].corregidoEn").exists())
                .andExpect(jsonPath("$[0].cloroLibreAnterior").value(2.50))
                .andExpect(jsonPath("$[0].cloroLibreNuevo").value(4.20))
                .andExpect(jsonPath("$[0].estadoAnterior").value("ADVERTENCIA"))
                .andExpect(jsonPath("$[0].estadoNuevo").value("NORMAL"))
                .andExpect(jsonPath("$[0].observacionesNuevas").value("Primera corrección"))
                .andExpect(jsonPath("$[1].cloroLibreAnterior").value(4.20))
                .andExpect(jsonPath("$[1].cloroLibreNuevo").value(4.50))
                .andExpect(jsonPath("$[1].temperaturaNueva").value(20.10))
                .andExpect(jsonPath("$[1].observacionesAnteriores").value("Primera corrección"))
                .andExpect(jsonPath("$[1].observacionesNuevas").value("Segunda corrección"));
    }

    @Test
    void correccionSoloAceptaCloroDentroDelRangoNormalInclusive() throws Exception {
        Medicion registrada = mediciones.save(medicion(12L, 1L, "2.500"));
        for (String cloro : List.of("2.99", "5.01")) {
            String solicitud = """
                    {
                      "cloroLibre": %s,
                      "ph": 7.10,
                      "temperatura": null,
                      "turbidez": null,
                      "observaciones": "Corrección"
                    }
                    """.formatted(cloro);
            mockMvc.perform(put("/api/v1/mediciones/{id}", registrada.getId())
                            .header("Authorization", "Bearer " + tokenSupervisor)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(solicitud))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos.cloroLibre").exists());
        }

        for (String cloro : List.of("3.00", "5.00")) {
            String solicitud = """
                    {
                      "cloroLibre": %s,
                      "ph": 7.10,
                      "temperatura": null,
                      "turbidez": null,
                      "observaciones": "Corrección"
                    }
                    """.formatted(cloro);
            mockMvc.perform(put("/api/v1/mediciones/{id}", registrada.getId())
                            .header("Authorization", "Bearer " + tokenSupervisor)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(solicitud))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value("NORMAL"));
        }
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

        when(catalogo.listarPuntos(any())).thenThrow(new RuntimeException("Catalog unavailable"));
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
    void rechazaPuntosQueNoExistenEnElCatalogoDeGranjasPuntos() throws Exception {
        mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "puntoId": 99,
                                  "cloroLibre": 4.20,
                                  "ph": 7.20,
                                  "temperatura": 18.50,
                                  "turbidez": 2.300
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Punto de medición no encontrado"));
    }

    @Test
    void noRegistraMedicionesSiNoPuedeValidarElCatalogoReal() throws Exception {
        when(catalogo.listarPuntos(any())).thenThrow(
                new ServicioDependenciaException("Catálogo no disponible", null));

        mockMvc.perform(post("/api/v1/mediciones")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "puntoId": 1,
                                  "cloroLibre": 4.20,
                                  "ph": 7.20,
                                  "temperatura": 18.50,
                                  "turbidez": 2.300
                                }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensaje").value("Catálogo no disponible"));

        assertEquals(0, mediciones.count());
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
    void calculaPromediosSinContarCamposOpcionalesNulos() throws Exception {
        Medicion conDatos = medicion(12L, 1L, "4.200");
        Medicion sinOpcionales = medicion(12L, 1L, "4.500");
        sinOpcionales.corregir(
                sinOpcionales.getCloroLibre(),
                sinOpcionales.getPh(),
                null,
                null,
                "",
                sinOpcionales.getEstado());
        mediciones.saveAll(List.of(conDatos, sinOpcionales));

        mockMvc.perform(get("/api/v1/mediciones/reporte")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .param("puntoId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMediciones").value(2))
                .andExpect(jsonPath("$.promedioTemperatura").value(18.5))
                .andExpect(jsonPath("$.promedioTurbidez").value(2.3));
    }

    @Test
    void reporteLeeAlertasYAccionesDelMicroservicioPropietario() throws Exception {
        mediciones.save(medicion(12L, 1L, "4.200"));
        when(alertasClient.listar(any(), nullable(Long.class), nullable(Long.class),
                nullable(LocalDateTime.class), nullable(LocalDateTime.class)))
                .thenReturn(List.of(
                        new AlertaCatalogoResponse(101L, "EN_PROCESO",
                                LocalDateTime.of(2026, 11, 30, 10, 0),
                                List.of(new AccionCorrectivaCatalogoResponse(
                                        201L, 1L, 12L, "Se ajustó la dosificación",
                                        LocalDateTime.of(2026, 11, 30, 10, 30)))),
                        new AlertaCatalogoResponse(102L, "CERRADA",
                                LocalDateTime.of(2026, 11, 30, 9, 0), List.of())));

        mockMvc.perform(get("/api/v1/mediciones/reporte")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .param("granjaId", "1")
                        .param("fechaDesde", "2026-11-30T00:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alertasAbiertas").value(1))
                .andExpect(jsonPath("$.alertasCerradas").value(1))
                .andExpect(jsonPath("$.accionesCorrectivas").value(1));

        verify(alertasClient).listar(any(), org.mockito.ArgumentMatchers.eq(1L),
                nullable(Long.class), org.mockito.ArgumentMatchers.eq(LocalDateTime.of(2026, 11, 30, 0, 0)),
                nullable(LocalDateTime.class));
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
