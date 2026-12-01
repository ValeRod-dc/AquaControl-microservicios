package cl.duoc.granjaspuntos;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(GranjasPuntosApiTest.JwtTestConfig.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:granjas-puntos-tests;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "security.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
        "eureka.client.enabled=false"
})
class GranjasPuntosApiTest {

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
        mockMvc.perform(get("/api/v1/granjas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Se requiere un token JWT válido"));

        mockMvc.perform(get("/api/v1/granjas")
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void catalogoInicialTieneTresGranjasYDocePuntos() throws Exception {
        mockMvc.perform(get("/api/v1/granjas")
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Granja El Roble"))
                .andExpect(jsonPath("$[0].ubicacion").value("Melipilla"));

        mockMvc.perform(get("/api/v1/puntos")
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(12));

        mockMvc.perform(get("/api/v1/granjas/{id}/puntos", 1)
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].nombre").value("Bebedero Galpón A-1"))
                .andExpect(jsonPath("$[0].tipo").value("BEBEDERO"));
    }

    @Test
    void elOperarioPuedeConsultarPeroNoModificarElCatalogo() throws Exception {
        mockMvc.perform(post("/api/v1/granjas")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"G9","nombre":"Granja Nueva","ubicacion":"Peñaflor"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/puntos")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"granjaId":1,"codigo":"X-1","nombre":"Punto Nuevo","galpon":"Galpón A","tipo":"BEBEDERO"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/granjas/{id}", 3)
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isForbidden());
    }

    @Test
    void supervisorCreaActualizaYEliminaUnaGranja() throws Exception {
        MvcResult cuerpo = mockMvc.perform(post("/api/v1/granjas")
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"G9","nombre":"Granja Nueva","ubicacion":"Peñaflor","latitud":-33.600000,"longitud":-71.500000}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Granja Nueva"))
                .andReturn();
        long granjaId = objectMapper.readTree(cuerpo.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(put("/api/v1/granjas/{id}", granjaId)
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"G9","nombre":"Granja Nueva Renombrada","ubicacion":"Peñaflor"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Granja Nueva Renombrada"));

        mockMvc.perform(delete("/api/v1/granjas/{id}", granjaId)
                        .header("Authorization", "Bearer " + tokenJefatura))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/granjas/{id}", granjaId)
                        .header("Authorization", "Bearer " + tokenJefatura))
                .andExpect(status().isNotFound());
    }

    @Test
    void crearGranjaConCodigoDuplicadoDevuelveConflicto() throws Exception {
        mockMvc.perform(post("/api/v1/granjas")
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"G1","nombre":"Otra Granja","ubicacion":"Santiago"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe una granja con el código G1"));
    }

    @Test
    void crearGranjaConDatosInvalidosDevuelve400ConErroresDeCampo() throws Exception {
        mockMvc.perform(post("/api/v1/granjas")
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"","nombre":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.codigo").exists())
                .andExpect(jsonPath("$.campos.nombre").exists());
    }

    @Test
    void operacionSobreGranjaInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/v1/granjas/{id}", 999)
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe la granja con id 999"));

        mockMvc.perform(delete("/api/v1/granjas/{id}", 999)
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isNotFound());
    }

    @Test
    void eliminarGranjaConPuntosAsociadosDevuelveConflicto() throws Exception {
        mockMvc.perform(delete("/api/v1/granjas/{id}", 1)
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("No se puede eliminar la granja porque tiene puntos de medición asociados"));
    }

    @Test
    void supervisorGestionaPuntosDeMedicion() throws Exception {
        mockMvc.perform(post("/api/v1/puntos")
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"granjaId":2,"codigo":"B-9","nombre":"Bebedero Galpón B-9","galpon":"Galpón B","tipo":"bebedero"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.granjaId").value(2))
                .andExpect(jsonPath("$.tipo").value("BEBEDERO"));

        mockMvc.perform(get("/api/v1/puntos")
                        .param("granjaId", "2")
                        .header("Authorization", "Bearer " + tokenJefatura))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));

        mockMvc.perform(post("/api/v1/puntos")
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"granjaId":999,"codigo":"X-9","nombre":"Punto Huérfano","galpon":"Galpón X","tipo":"ESTANQUE"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe la granja con id 999"));

        mockMvc.perform(post("/api/v1/puntos")
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"granjaId":1,"codigo":"A-1","nombre":"Duplicado","galpon":"Galpón A","tipo":"BEBEDERO"}
                                """))
                .andExpect(status().isConflict());

        MvcResult puntoCreado = mockMvc.perform(post("/api/v1/puntos")
                        .header("Authorization", "Bearer " + tokenSupervisor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"granjaId":3,"codigo":"C-9","nombre":"Bebedero Galpón C-9","galpon":"Galpón C","tipo":"BEBEDERO"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long puntoId = objectMapper.readTree(puntoCreado.getResponse().getContentAsString()).path("id").asLong();

        mockMvc.perform(put("/api/v1/puntos/{id}", puntoId)
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"granjaId":3,"codigo":"C-9","nombre":"Bebedero Galpón C-9 Renombrado","galpon":"Galpón C","tipo":"ESTANQUE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Bebedero Galpón C-9 Renombrado"))
                .andExpect(jsonPath("$.tipo").value("ESTANQUE"));

        mockMvc.perform(delete("/api/v1/puntos/{id}", puntoId)
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/puntos/{id}", puntoId)
                        .header("Authorization", "Bearer " + tokenSupervisor))
                .andExpect(status().isNotFound());
    }

    @Test
    void losIdsDelCatalogoCoincidenConLaAppAndroid() throws Exception {
        mockMvc.perform(get("/api/v1/puntos/{id}", 12)
                        .header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.granjaId").value(3))
                .andExpect(jsonPath("$.codigo").value("G3-LIN"))
                .andExpect(jsonPath("$.nombre").value("Línea Distribución G3"));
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
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
