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
3. Iniciar `usuarios-acceso`, `granjas-puntos`, `mediciones` y `alertas-y-desviaciones`.
4. Ejecutar `.\run-local.ps1`.

El gateway escucha en `http://localhost:8080`; en el emulador Android se utiliza `http://10.0.2.2:8080/`.
La salud del gateway se consulta en `/actuator/health`.
