# alertas-y-desviaciones

Microservicio Spring Boot encargado de alertas y desviaciones de AquaControl.

## Ejecutar

1. Crear la base: `database/alertas.sql`
2. Iniciar Eureka, `granjas-puntos` y `mediciones`.
3. Configurar las variables de entorno.
4. Ejecutar `.\run-local.ps1`.

## Variables

- `SERVER_PORT=8084`
- `DB_URL=jdbc:mariadb://localhost:3306/alertas_db`
- `DB_USERNAME=root`
- `DB_PASSWORD=...`
- `JWT_SECRET=<clave Base64 compartida por los microservicios>`
- `ALERTAS_API_KEY=<clave privada entre mediciones y alertas>`
- `EUREKA_URL=http://localhost:8761/eureka/`

`ALERTAS_API_KEY` debe tener el mismo valor en `mediciones` y en este servicio. Ambos scripts locales usan `alertas-interna-local` como valor de desarrollo si no se configura otra clave.

## Contratos

- `GET /api/v1/alertas`
- `POST /api/v1/alertas/{id}/acciones`
- `POST /api/v1/alertas/{id}/cerrar`
- Swagger: `http://localhost:8084/swagger-ui.html`
- API para la aplicación: pasa por el Gateway en `http://localhost:8080/api/v1/alertas`.

## Integración interna

`mediciones` debe llamar al siguiente endpoint al crear una medición con estado `ADVERTENCIA` o `CRITICO`:

`POST /api/internal/v1/alertas/desviaciones`

Header: `X-Internal-Api-Key: <ALERTAS_API_KEY>`

Body:

```json
{
  "medicionId": 42,
  "puntoId": 2,
  "registradaPorUserId": 12,
  "severidad": "CRITICO",
  "tipo": "CLORO_INSUFICIENTE",
  "fechaHora": "2026-12-01T10:30:00"
}
```

El registro en Eureka permite localizar `mediciones` y `granjas-puntos` por nombre de servicio. `mediciones` envía el evento automáticamente al registrar una medición fuera del rango normal.
