package cl.duoc.usuariosacceso;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import cl.duoc.usuariosacceso.dto.PuntoCatalogoResponse;
import cl.duoc.usuariosacceso.error.ServicioDependenciaException;
import cl.duoc.usuariosacceso.servicio.CatalogoPuntosClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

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
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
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

    @MockitoBean
    private CatalogoPuntosClient catalogo;

    private String tokenJefatura;
    private long idJefatura;

    @BeforeEach
    void iniciarSesionJefatura() throws Exception {
        when(catalogo.listar(any())).thenReturn(List.of(
                new PuntoCatalogoResponse(1L, 1L),
                new PuntoCatalogoResponse(2L, 1L),
                new PuntoCatalogoResponse(3L, 1L),
                new PuntoCatalogoResponse(4L, 1L),
                new PuntoCatalogoResponse(5L, 2L),
                new PuntoCatalogoResponse(6L, 2L),
                new PuntoCatalogoResponse(7L, 2L),
                new PuntoCatalogoResponse(8L, 2L),
                new PuntoCatalogoResponse(9L, 3L),
                new PuntoCatalogoResponse(10L, 3L),
                new PuntoCatalogoResponse(11L, 3L),
                new PuntoCatalogoResponse(12L, 3L)));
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
                                  "granjaIds":[2,3]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correo").value("operario@aquacontrol.test"))
                .andExpect(jsonPath("$.rol").value("OPERARIO"))
                .andExpect(jsonPath("$.granjaIds.length()").value(2))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rechazaAsignacionesQueNoExistenEnElCatalogoReal() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Operario de prueba",
                                  "correo":"operario-invalido@aquacontrol.test",
                                  "contrasena":"Operario123!",
                                  "rol":"OPERARIO",
                                  "granjaIds":[99]
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(containsString("granjas-puntos")));
    }

    @Test
    void noGuardaAsignacionesSiElCatalogoNoEstaDisponible() throws Exception {
        when(catalogo.listar(any())).thenThrow(
                new ServicioDependenciaException("Catálogo no disponible", null));

        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Operario de prueba",
                                  "correo":"catalogo-no-disponible@aquacontrol.test",
                                  "contrasena":"Operario123!",
                                  "rol":"OPERARIO",
                                  "granjaIds":[1]
                                }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensaje").value("Catálogo no disponible"));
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
    void usuarioPuedeCambiarSuContrasenaSoloConLaActualCorrecta() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Operario",
                                  "correo":"cambio-clave@aquacontrol.test",
                                  "contrasena":"Operario123!",
                                  "rol":"OPERARIO",
                                  "granjaIds":[]
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"cambio-clave@aquacontrol.test","contrasena":"Operario123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String tokenOperario = objectMapper.readTree(login.getResponse().getContentAsString())
                .path("accessToken").asText();

        mockMvc.perform(put("/api/v1/usuarios/me/password")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contrasenaActual":"Operario123!","nuevaContrasena":"Operario123!"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La nueva contraseña debe ser diferente a la actual"));

        mockMvc.perform(put("/api/v1/usuarios/me/password")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contrasenaActual":"incorrecta","nuevaContrasena":"NuevaPass456!"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La contraseña actual es incorrecta"));

        mockMvc.perform(put("/api/v1/usuarios/me/password")
                        .header("Authorization", "Bearer " + tokenOperario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contrasenaActual":"Operario123!","nuevaContrasena":"NuevaPass456!"}
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"cambio-clave@aquacontrol.test","contrasena":"Operario123!"}
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"cambio-clave@aquacontrol.test","contrasena":"NuevaPass456!"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void jefaturaPuedeRestablecerLaContrasenaDeOtroUsuario() throws Exception {
        MvcResult creado = mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Operario",
                                  "correo":"restablecer-clave@aquacontrol.test",
                                  "contrasena":"Operario123!",
                                  "rol":"OPERARIO",
                                  "granjaIds":[]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long usuarioId = objectMapper.readTree(creado.getResponse().getContentAsString())
                .path("id").asLong();

        mockMvc.perform(put("/api/v1/usuarios/{id}", usuarioId)
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Operario",
                                  "correo":"restablecer-clave@aquacontrol.test",
                                  "contrasena":"",
                                  "rol":"OPERARIO",
                                  "activo":true,
                                  "granjaIds":[]
                                }
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"restablecer-clave@aquacontrol.test","contrasena":"Operario123!"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/usuarios/{id}", usuarioId)
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Operario",
                                  "correo":"restablecer-clave@aquacontrol.test",
                                  "contrasena":"Temporal456!",
                                  "rol":"OPERARIO",
                                  "activo":true,
                                  "granjaIds":[]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"restablecer-clave@aquacontrol.test","contrasena":"Operario123!"}
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"restablecer-clave@aquacontrol.test","contrasena":"Temporal456!"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void cambiarContrasenaValidaLaLongitudMinima() throws Exception {
        mockMvc.perform(put("/api/v1/usuarios/me/password")
                        .header("Authorization", "Bearer " + tokenJefatura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contrasenaActual":"AdminPass123!","nuevaContrasena":"corta"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nuevaContrasena").value(
                        containsString("size must be between 8 and 72")));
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
