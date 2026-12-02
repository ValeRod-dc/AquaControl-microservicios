package cl.duoc.gateway;

import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.context.TestPropertySource;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
class GatewayRoutesTest {
    @Autowired
    private RouteLocator routeLocator;

    @Test
    void enrutaLasRutasPublicasAAlServicioCorrespondiente() {
        Map<String, Route> routes = routeLocator.getRoutes()
                .collect(Collectors.toMap(Route::getId, route -> route))
                .block();

        assertThat(routes).containsKeys(
                "docs-usuarios-acceso", "docs-mediciones", "docs-granjas-puntos",
                "docs-alertas-y-desviaciones",
                "usuarios-acceso", "mediciones", "granjas-puntos", "alertas-y-desviaciones");
        assertThat(routes.get("usuarios-acceso").getUri().toString()).isEqualTo("lb://usuarios-acceso");
        assertThat(routes.get("mediciones").getUri().toString()).isEqualTo("lb://mediciones");
        assertThat(routes.get("granjas-puntos").getUri().toString()).isEqualTo("lb://granjas-puntos");
        assertThat(routes.get("alertas-y-desviaciones").getUri().toString())
                .isEqualTo("lb://alertas-y-desviaciones");
        assertThat(routes.get("docs-usuarios-acceso").getUri().toString()).isEqualTo("lb://usuarios-acceso");
        assertThat(routes.get("docs-mediciones").getUri().toString()).isEqualTo("lb://mediciones");
        assertThat(routes.get("docs-granjas-puntos").getUri().toString()).isEqualTo("lb://granjas-puntos");
        assertThat(routes.get("docs-alertas-y-desviaciones").getUri().toString())
                .isEqualTo("lb://alertas-y-desviaciones");
        assertThat(Mono.from(routes.get("usuarios-acceso").getPredicate()
                .apply(exchange("/api/v1/auth/login"))).block()).isTrue();
        assertThat(Mono.from(routes.get("mediciones").getPredicate()
                .apply(exchange("/api/v1/catalogo/puntos"))).block()).isTrue();
        assertThat(Mono.from(routes.get("granjas-puntos").getPredicate()
                .apply(exchange("/api/v1/puntos"))).block()).isTrue();
        assertThat(Mono.from(routes.get("alertas-y-desviaciones").getPredicate()
                .apply(exchange("/api/v1/alertas/12/acciones"))).block()).isTrue();
        assertThat(Mono.from(routes.get("docs-usuarios-acceso").getPredicate()
                .apply(exchange("/docs/usuarios-acceso/v3/api-docs"))).block()).isTrue();
        assertThat(Mono.from(routes.get("docs-mediciones").getPredicate()
                .apply(exchange("/docs/mediciones/v3/api-docs"))).block()).isTrue();
        assertThat(Mono.from(routes.get("docs-granjas-puntos").getPredicate()
                .apply(exchange("/docs/granjas-puntos/v3/api-docs"))).block()).isTrue();
        assertThat(Mono.from(routes.get("docs-alertas-y-desviaciones").getPredicate()
                .apply(exchange("/docs/alertas-y-desviaciones/v3/api-docs"))).block()).isTrue();
        assertThat(routes.values())
                .noneMatch(route -> Boolean.TRUE.equals(Mono.from(route.getPredicate()
                        .apply(exchange("/api/internal/v1/alertas/desviaciones"))).block()));
    }

    private MockServerWebExchange exchange(String path) {
        return MockServerWebExchange.from(MockServerHttpRequest.get(path).build());
    }
}
