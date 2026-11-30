package cl.duoc.usuariosacceso;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collection;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:usuariosacceso-tests;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.defer-datasource-initialization=true",
        "spring.sql.init.mode=always",
        "security.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
        "app.bootstrap-admin.email=admin@aquacontrol.test",
        "app.bootstrap-admin.password=AdminPass123!"
})
class UsuariosAccesoApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtDecoder jwtDecoder;

    private String tokenJefatura;
    private long idJefatura;

    @BeforeEach
    void iniciarSesionJefatura() throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"admin@aquacontrol.test","contrasena":"AdminPass123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode respuesta = objectMapper.readTree(resultado.getResponse().getContentAsString());
        tokenJefatura = respuesta.path("accessToken").asText();
        idJefatura = respuesta.path("usuario").path("id").asLong();
    }

    @Test
    void loginDevuelveJwtYNoExponeElHashDeLaContrasena() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + tokenJefatura))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("admin@aquacontrol.test"))
                .andExpect(jsonPath("$.rol").value("JEFATURA"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rutasPrivadasExigenAutenticacionYJefatura() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Se requiere autenticación"));

        mockMvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + tokenJefatura))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"admin@aquacontrol.test","contrasena":"incorrecta"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value(containsString("incorrectos")));
    }

    @Test
    void jefaturaPuedeCrearUnUsuarioConAsignacionesSinExponerCredenciales() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Operario de prueba",
                                  "correo":"operario@aquacontrol.test",
                                  "contrasena":"Operario123!",
                                  "rol":"OPERARIO",
                                  "granjaIds":[2,5]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correo").value("operario@aquacontrol.test"))
                .andExpect(jsonPath("$.rol").value("OPERARIO"))
                .andExpect(jsonPath("$.granjaIds.length()").value(2))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void tokenIncluyeLosPuntosAsignadosAlSupervisor() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Supervisora Norte",
                                  "correo":"supervisora@aquacontrol.test",
                                  "contrasena":"Supervisora123!",
                                  "rol":"SUPERVISOR",
                                  "granjaIds":[],
                                  "puntoIds":[2,5]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.puntoIds.length()").value(2));

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"supervisora@aquacontrol.test","contrasena":"Supervisora123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String accessToken = objectMapper.readTree(login.getResponse().getContentAsString())
                .path("accessToken").asText();
        Object claim = jwtDecoder.decode(accessToken).getClaims().get("puntoIds");
        Set<Long> puntos = ((Collection<?>) claim).stream()
                .map(Number.class::cast)
                .map(Number::longValue)
                .collect(java.util.stream.Collectors.toSet());
        org.junit.jupiter.api.Assertions.assertEquals(Set.of(2L, 5L), puntos);
    }

    @Test
    void noPermiteDesactivarLaUltimaJefaturaActiva() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/v1/usuarios/{id}", idJefatura)
                        .header("Authorization", "Bearer " + tokenJefatura))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("última cuenta de jefatura")));
    }

    @Test
    void operarioAutenticadoNoPuedeAdministrarUsuarios() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Operario",
                                  "correo":"operario@aquacontrol.test",
                                  "contrasena":"Operario123!",
                                  "rol":"OPERARIO",
                                  "granjaIds":[]
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult resultado = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"operario@aquacontrol.test","contrasena":"Operario123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String tokenOperario = objectMapper.readTree(resultado.getResponse().getContentAsString())
                .path("accessToken").asText();

        mockMvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + tokenOperario))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tienes permisos para realizar esta operación"));
    }

    @Test
    void elPerfilSigueDisponibleConElTokenDespuesDeCambiarElCorreo() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Operario",
                                  "correo":"perfil@aquacontrol.test",
                                  "contrasena":"Operario123!",
                                  "rol":"OPERARIO",
                                  "granjaIds":[]
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"perfil@aquacontrol.test","contrasena":"Operario123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String tokenPerfil = objectMapper.readTree(login.getResponse().getContentAsString())
                .path("accessToken").asText();

        mockMvc.perform(put("/api/v1/usuarios/me")
                        .header("Authorization", "Bearer " + tokenPerfil)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Operario actualizado","correo":"perfil-nuevo@aquacontrol.test"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("perfil-nuevo@aquacontrol.test"));

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + tokenPerfil))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("perfil-nuevo@aquacontrol.test"));
    }

    @Test
    void swaggerPublicaElContratoYElEsquemaBearer() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Usuarios y Acceso API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.schemas.LoginRequest.properties.correo.example")
                        .value("jefatura@empresa.cl"))
                .andExpect(jsonPath("$.components.schemas.LoginRequest.properties.contrasena.example")
                        .value("12345678"))
                .andExpect(jsonPath("$.components.schemas.UsuarioResponse.properties.nombre.example")
                        .value("Juan Pérez"))
                .andExpect(jsonPath("$.components.schemas.UsuarioResponse.properties.correo.example")
                        .value("juan.perez@empresa.cl"))
                .andExpect(jsonPath("$.components.schemas.UsuarioResponse.properties.rol.example")
                        .value("OPERARIO"))
                .andExpect(jsonPath("$.components.schemas.AuthResponse.properties.tokenType.example")
                        .value("Bearer"));
    }
}
