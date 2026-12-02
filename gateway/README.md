# API Gateway

Punto de entrada HTTP de AquaControl. Reenvía las rutas públicas a servicios registrados en Eureka y conserva el encabezado `Authorization` para que cada microservicio valide el JWT.

## Rutas

| Ruta | Servicio |
|---|---|
| `/api/v1/auth/**`, `/api/v1/usuarios/**` | `usuarios-acceso` |
| `/api/v1/mediciones/**`, `/api/v1/catalogo/**` | `mediciones` |
| `/api/v1/granjas/**`, `/api/v1/puntos/**` | `granjas-puntos` |
| `/api/v1/alertas/**` | `alertas-y-desviaciones` |

El endpoint interno `/api/internal/**` no tiene ruta pública en el gateway.

## Ejecución local

1. Iniciar MariaDB.
2. Iniciar `eureka-server` (puerto `8761`).
3. Iniciar `granjas-puntos` (9094).
4. Iniciar `usuarios-acceso` (8082), `alertas-y-desviaciones` (8084) y `mediciones` (8083).
5. Iniciar Gateway con `.\run-local.ps1`.

El gateway escucha en `http://localhost:8080`; en el emulador Android se utiliza `http://10.0.2.2:8080/` como URL base tanto para Usuarios y Acceso como para Mediciones. Gateway conserva `Authorization: Bearer ...` y cada microservicio valida el JWT recibido.
La salud del gateway se consulta en `/actuator/health`.

## Swagger / OpenAPI

La interfaz unificada está en `http://localhost:8080/swagger-ui.html`. Desde el selector se puede consultar la documentación de cada API detrás del Gateway:

- `/docs/usuarios-acceso/v3/api-docs`
- `/docs/mediciones/v3/api-docs`
- `/docs/granjas-puntos/v3/api-docs`
- `/docs/alertas-y-desviaciones/v3/api-docs`
