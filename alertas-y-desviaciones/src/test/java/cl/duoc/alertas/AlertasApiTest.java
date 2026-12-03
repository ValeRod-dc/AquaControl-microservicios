package cl.duoc.alertas;

import cl.duoc.alertas.dto.PuntoMedicionResumen;
import cl.duoc.alertas.dto.MedicionResumen;
import cl.duoc.alertas.modelo.EstadoMedicion;
import cl.duoc.alertas.repositorio.AlertaRepository;
import cl.duoc.alertas.servicio.CatalogoPuntosClient;
import cl.duoc.alertas.servicio.MedicionesClient;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AlertasApiTest.JwtTestConfig.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:alertas-tests;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false",
        "security.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE="
})
class AlertasApiTest {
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
    private AlertaRepository alertas;

    @MockitoBean
    private CatalogoPuntosClient catalogo;

    @MockitoBean
    private MedicionesClient mediciones;

    private String tokenOperario;
    private String tokenSupervisor;

    @BeforeEach
    void crearToken() {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .claim("userId", 12L)
                .claim("roles", List.of("ROLE_OPERARIO"))
                .claim("granjaIds", List.of(10L))
                .claim("puntoIds", List.of(1L, 2L))
                .build();
        tokenOperario = jwtEncoder.encode(JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        JwtClaimsSet claimsSupervisor = JwtClaimsSet.builder()
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .claim("userId", 15L)
                .claim("roles", List.of("ROLE_SUPERVISOR"))
                .claim("puntoIds", List.of(2L))
                .build();
        tokenSupervisor = jwtEncoder.encode(JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(), claimsSupervisor))
                .getTokenValue();
        when(catalogo.listar(any())).thenReturn(List.of(
                new PuntoMedicionResumen(2L, 10L),
                new PuntoMedicionResumen(3L, 20L)));
    }

    @Test
    void endpointsExigenJwt() throws Exception {
        mockMvc.perform(get("/api/v1/alertas")).andExpect(status().isUnauthorized());
    }

    @Test
    void creaAlertaPorCanalInterno() throws Exception {
        mockMvc.perform(post("/api/internal/v1/alertas/desviaciones")
                        .header("X-Internal-Api-Key", "alertas-interna-local")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "medicionId": 42,
                                  "puntoId": 2,
                                  "registradaPorUserId": 12,
                                  "severidad": "CRITICO",
                                  "tipo": "CLORO_INSUFICIENTE",
                                  "fechaHora": "2026-12-01T10:30:00"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.medicionId").value(42))
                .andExpect(jsonPath("$.estado").value("ABIERTA"));
    }

    @Test
    void repetirEventoDeLaMismaMedicionNoDuplicaLaAlerta() throws Exception {
        String solicitud = """
                {
                  "medicionId": 85,
                  "puntoId": 2,
                  "registradaPorUserId": 12,
                  "severidad": "CRITICO",
                  "tipo": "CLORO_INSUFICIENTE",
                  "fechaHora": "2026-12-01T10:30:00"
                }
                """;
        for (int intento = 0; intento < 2; intento++) {
            mockMvc.perform(post("/api/internal/v1/alertas/desviaciones")
                            .header("X-Internal-Api-Key", "alertas-interna-local")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(solicitud))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.medicionId").value(85));
        }
    }

    @Test
    void soloSupervisorPuedeIniciarRevisionYRegistrarAccionNoCambiaEstado() throws Exception {
        long medicionId = System.currentTimeMillis();
        String solicitud = """
                {
                  "medicionId": %d,
                  "puntoId": 2,
                  "registradaPorUserId": 12,
                  "severidad": "CRITICO",
                  "tipo": "CLORO_INSUFICIENTE",
                  "fechaHora": "2026-12-01T10:30:00"
                }
                """.formatted(medicionId);
        mockMvc.perform(post("/api/internal/v1/alertas/desviaciones")
                        .header("X-Internal-Api-Key", "alertas-interna-local")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ABIERTA"));

        Long alertaId = alertas.findByMedicionId(medicionId).orElseThrow().getId();
        mockMvc.perform(post("/api/v1/alertas/{id}/acciones", alertaId)
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"descripcion":"Se revisó el dosificador"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ABIERTA"));

        mockMvc.perform(post("/api/v1/alertas/{id}/iniciar-revision", alertaId)
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/alertas/{id}/iniciar-revision", alertaId)
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PROCESO"));
    }

    @Test
    void cerrarDesviacionUsaLaMedicionOriginalSiFueCorregidaANormal() throws Exception {
        long medicionId = System.currentTimeMillis();
        String solicitud = """
                {
                  "medicionId": %d,
                  "puntoId": 2,
                  "registradaPorUserId": 12,
                  "severidad": "ADVERTENCIA",
                  "tipo": "CLORO_INSUFICIENTE",
                  "fechaHora": "2026-12-01T10:30:00"
                }
                """.formatted(medicionId);
        mockMvc.perform(post("/api/internal/v1/alertas/desviaciones")
                        .header("X-Internal-Api-Key", "alertas-interna-local")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud))
                .andExpect(status().isCreated());

        Long alertaId = alertas.findByMedicionId(medicionId).orElseThrow().getId();
        mockMvc.perform(post("/api/v1/alertas/{id}/iniciar-revision", alertaId)
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isOk());

        when(mediciones.obtener(any(), any())).thenReturn(new MedicionResumen(
                medicionId,
                2L,
                EstadoMedicion.NORMAL,
                LocalDateTime.parse("2026-12-01T10:30:00")));

        mockMvc.perform(post("/api/v1/alertas/{id}/cerrar", alertaId)
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"medicionVerificacionId": %d}
                                """.formatted(medicionId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.medicionVerificacionId").value(medicionId));
    }

    @Test
    void rechazaClaveInternaIncorrecta() throws Exception {
        mockMvc.perform(post("/api/internal/v1/alertas/desviaciones")
                        .header("X-Internal-Api-Key", "incorrecta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "medicionId": 42,
                                  "puntoId": 2,
                                  "registradaPorUserId": 12,
                                  "severidad": "CRITICO",
                                  "tipo": "CLORO_INSUFICIENTE",
                                  "fechaHora": "2026-12-01T10:30:00"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void filtraAlertasPorGranjaAsignadaAlOperario() throws Exception {
        mockMvc.perform(post("/api/internal/v1/alertas/desviaciones")
                        .header("X-Internal-Api-Key", "alertas-interna-local")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "medicionId": 84,
                                  "puntoId": 2,
                                  "registradaPorUserId": 12,
                                  "severidad": "ADVERTENCIA",
                                  "tipo": "CLORO_INSUFICIENTE",
                                  "fechaHora": "2026-12-01T10:30:00"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/alertas")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .param("granjaId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].puntoId").value(2));

        mockMvc.perform(get("/api/v1/alertas")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .param("granjaId", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
