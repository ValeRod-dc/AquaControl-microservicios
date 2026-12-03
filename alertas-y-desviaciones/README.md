# Microservicio de Alertas y Desviaciones

Servicio Spring Boot 3.4 / Java 21 responsable de almacenar alertas y acciones correctivas. Mediciones es el origen de las mediciones y envía una solicitud REST a este servicio cuando registra una desviación; Alertas y Desviaciones es el dueño de los registros de alertas.

## Requisitos y ejecución local

- Java 21, PowerShell y Maven Wrapper incluido.
- MariaDB/MySQL iniciado. La base `alertas_db` debe existir antes de arrancar; puedes crearla ejecutando `database/alertas.sql`.
- Iniciar `eureka-server`, `granjas-puntos` y `mediciones` para probar el flujo integrado. El servicio se registra en Eureka y usa los otros servicios para validar información asociada a alertas y cierres.
- Desde esta carpeta, ejecutar:

```powershell
.\run-local.ps1
```

El servicio escucha en `http://localhost:8084`. Flyway crea y actualiza las tablas desde `src/main/resources/db/migration`; el archivo `database/alertas.sql` crea únicamente la base de datos. No ejecutes las migraciones manualmente ni borres `flyway_schema_history`.

El script local reutiliza `JWT_SECRET` del perfil de Windows o del proceso y lo genera si no existe. Todos los servicios que validan JWT deben usar el mismo secreto. Si se configura `ALERTAS_API_KEY`, debe tener el mismo valor en Mediciones y en este servicio. Para desarrollo local ambos scripts usan `alertas-interna-local` si no se define otra clave. No uses esos valores de desarrollo en un despliegue real.

Variables principales:

| Variable | Valor local predeterminado | Uso |
|---|---|---|
| `SERVER_PORT` | `8084` | Puerto HTTP |
| `DB_URL` | `jdbc:mariadb://localhost:3306/alertas_db` | URL de MariaDB |
| `DB_USERNAME` | `root` | Usuario de la base |
| `DB_PASSWORD` | Vacío | Contraseña de la base |
| `JWT_SECRET` | Compartido con los servicios | Validación de JWT |
| `ALERTAS_API_KEY` | `alertas-interna-local` | Autenticación de la integración desde Mediciones |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | Registro de servicios |

## Pruebas

```powershell
.\mvnw.cmd test
```

## API pública y permisos

Las rutas públicas requieren un JWT vigente emitido por Usuarios y Acceso. En Swagger, pulsa **Authorize** y pega el `accessToken`. Los permisos se aplican en el backend:

| Método | Ruta | Acceso | Función |
|---|---|---|---|
| `GET` | `/api/v1/alertas` | Operario, Supervisor, Jefatura | Consulta alertas; acepta filtros `granjaId`, `puntoId`, `estado`, `fechaDesde` y `fechaHasta` |
| `POST` | `/api/v1/alertas/{id}/acciones` | Operario, Supervisor | Registra una acción correctiva |
| `POST` | `/api/v1/alertas/{id}/iniciar-revision` | Supervisor | Traslada una alerta abierta a revisión |
| `POST` | `/api/v1/alertas/{id}/cerrar` | Supervisor | Solicita el cierre de una alerta |

Los estados visibles son **No corregido** (`ABIERTA`), **En revisión** (`EN_PROCESO`) y **Corregido** (`CERRADA`). Solo el Supervisor inicia la revisión y cierra la alerta. Si corrige la medición que originó la desviación y queda NORMAL, la app cierra la alerta automáticamente; en otro caso, el cierre requiere una acción correctiva y una medición posterior NORMAL del mismo punto. El backend valida el estado, el punto y la medición antes de cerrar.

La aplicación debe acceder mediante el Gateway: `http://localhost:8080/api/v1/alertas`. Para desarrollo directo, la documentación está disponible en:

- Swagger UI: `http://localhost:8084/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8084/v3/api-docs`

## Integración REST interna con Mediciones

La integración es una llamada HTTP REST síncrona, no un evento ni un mensaje publicado en un broker. Mediciones realiza esta solicitud al guardar una medición con estado `ADVERTENCIA` o `CRITICO`:

```http
POST /api/internal/v1/alertas/desviaciones
X-Internal-Api-Key: <ALERTAS_API_KEY>
Content-Type: application/json
```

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

La solicitud crea una alerta y responde `201 Created`. El endpoint pertenece a la API interna y no está publicado como ruta pública del Gateway. Protege la clave y no la incluyas en la aplicación móvil, documentación pública ni repositorio.
