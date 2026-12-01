# alertas-y-desviaciones

Microservicio Spring Boot encargado de alertas y desviaciones de AquaControl.

## Ejecutar

1. Crear la base: `database/alertas.sql`
2. Configurar las variables de entorno.
3. Ejecutar `.\run-local.ps1`.

## Variables

- `SERVER_PORT=8084`
- `DB_URL=jdbc:mariadb://localhost:3306/alertas_db`
- `DB_USERNAME=root`
- `DB_PASSWORD=...`
- `JWT_SECRET=<clave Base64 compartida por los microservicios>`
- `ALERTAS_API_KEY=<clave privada entre mediciones y alertas>`
- `MEDICIONES_BASE_URL=http://localhost:8083`

## Contratos

- `GET /api/v1/alertas`
- `POST /api/v1/alertas/{id}/acciones`
- `POST /api/v1/alertas/{id}/cerrar`
- Swagger: `http://localhost:8084/swagger-ui.html`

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

Eureka es opcional y se podrá agregar más adelante sin cambiar estos contratos.
