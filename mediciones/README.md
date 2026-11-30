# Microservicio de Mediciones

API REST de AquaControl con Spring Boot 3.4, Java 21, Spring Security, JWT, JPA, MariaDB y Swagger. El catálogo académico contiene 3 granjas y 12 puntos; sus IDs iniciales coinciden con la app Android.

## Requisitos y ejecución

- Java 21 y PowerShell.
- XAMPP con MySQL/MariaDB iniciado.
- La base `mediciones_db` debe existir antes de arrancar. Flyway crea y actualiza sus tablas automáticamente al iniciar el servicio.
- En una base existente sin historial Flyway, Flyway la registra como versión 1 y aplica V2/V3, preservando los registros existentes. Los cambios ya presentes en el esquema se detectan sin volver a agregarlos.
- Las migraciones están en `src/main/resources/db/migration`. No ejecutes esos SQL manualmente ni borres `flyway_schema_history`: Flyway registra las versiones y no las repite.
- Ejecutar `.\run-local.ps1` desde esta carpeta. El servicio escucha en `http://localhost:8083`.

El script reutiliza la variable de usuario de Windows `JWT_SECRET` generada por el microservicio Usuarios y Acceso. Si aún no existe, genera una clave automáticamente y la guarda en el perfil de Windows. **Ambos microservicios deben usar el mismo JWT_SECRET** para validar los mismos tokens. No guardes esa clave en el repositorio.

Por defecto, MariaDB usa `localhost:3306`, usuario `root` y contraseña vacía, como XAMPP local. Si tu instalación es distinta, define `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` antes de ejecutar el script.

El simulador genera una medición ficticia para cada uno de los 12 puntos cada cinco minutos (incluido un retardo inicial de cinco minutos). Para desactivarlo en una ejecución local, define `MEDICIONES_SIMULADOR_ENABLED=false`.

Para detener el servicio, usa `Ctrl+C` en la terminal.

## Pruebas

```powershell
.\mvnw.cmd test
```

Las pruebas usan H2 aislado: validan JWT firmado, autorización por rol, privacidad de registros del operario, creación, filtros, valores permitidos y OpenAPI; no necesitan la base MySQL activa.

## Autenticación y permisos

Todas las rutas `/api/**` requieren un JWT vigente emitido por Usuarios y Acceso. En Swagger, pulsa **Authorize** y pega el `accessToken` sin escribir el prefijo `Bearer`; Swagger lo añade automáticamente. Para obtener un token, inicia sesión en `POST /api/v1/auth/login` del microservicio Usuarios y Acceso.

- **Operario:** puede consultar y registrar mediciones solo en los puntos de sus granjas asignadas.
- **Supervisor:** puede consultar y registrar/verificar mediciones solo en los puntos asignados; revisa alertas y registra acciones correctivas.
- **Jefatura:** tiene consulta global de mediciones y acceso exclusivo a reportes; no puede registrar ni cerrar alertas.
- Usuarios y Acceso incluye los IDs de granjas y puntos en el JWT. Al cambiar asignaciones, inicia sesión nuevamente para obtener el alcance actualizado.
- El rol y el token se validan en el backend. No se aceptan solicitudes anónimas ni roles distintos.
- Los clientes pueden enviar `clientRequestId` UUID para hacer reintentos idempotentes: repetir la misma clave del mismo usuario devuelve la medición ya creada, sin duplicarla.
- Una medición se conserva inmutable después de registrarse para mantener su trazabilidad. Correcciones se registran como otra medición.
- `estado` se calcula en el servidor a partir del cloro: `NORMAL` desde 3.00 hasta 5.00 ppm inclusive; `ADVERTENCIA` desde 2.00 (inclusive) hasta 3.00 (exclusive), o por encima de 5.00 hasta 6.00 (inclusive); `CRITICO` por debajo de 2.00 o por encima de 6.00.
- El cloro libre se valida y almacena con dos decimales. pH, temperatura y turbidez son campos adicionales.
- Cada medición en advertencia o crítica genera automáticamente una alerta (cloro insuficiente/excesivo).
- Operarios registran acciones correctivas. Un Supervisor puede cerrar una alerta solo después de una acción y de una medición posterior, del mismo punto, con estado `NORMAL`. El historial registra responsable, fechas y mediciones relacionadas.

El catálogo de granjas y puntos se conserva en esta base de datos de Mediciones. Usuarios y Acceso mantiene asignaciones por ID sin llaves foráneas entre bases de datos.

## Endpoints

| Método | Ruta | Acceso | Función |
|---|---|---|---|
| POST | `/api/v1/mediciones` | Operario, Supervisor | Registra una medición; la identidad procede del JWT |
| GET | `/api/v1/mediciones` | Operario, Supervisor, Jefatura | Lista con filtros y paginación; el operario solo ve las propias |
| GET | `/api/v1/mediciones/{id}` | Operario, Supervisor, Jefatura | Consulta una medición; un operario no accede a registros ajenos |
| POST | `/api/v1/mediciones/{id}/evidencia` | Operario, Supervisor | Sube una fotografía JPG, PNG o WEBP (máximo 5 MB) |
| GET | `/api/v1/mediciones/{id}/evidencia` | Operario, Supervisor, Jefatura | Descarga la evidencia de una medición |
| GET | `/api/v1/catalogo/granjas` | Todos los roles | Lista las granjas visibles para el usuario |
| GET | `/api/v1/catalogo/puntos` | Todos los roles | Lista puntos visibles; acepta `granjaId` |
| GET | `/api/v1/alertas` | Operario, Supervisor | Consulta alertas asignadas, filtrables por granja, punto, estado y período |
| POST | `/api/v1/alertas/{id}/acciones` | Operario, Supervisor | Registra una acción correctiva y su responsable |
| POST | `/api/v1/alertas/{id}/cerrar` | Supervisor | Cierra con ID de medición posterior normal del mismo punto |
| GET | `/api/v1/mediciones/reporte` | Jefatura | Reporte de mediciones, alertas y acciones; filtros por granja, punto y período |
| GET | `/api/v1/mediciones/reporte/pdf` | Jefatura | Descarga el reporte filtrado como PDF |
| GET | `/api/v1/mediciones/reporte/excel` | Jefatura | Descarga el reporte filtrado como libro XLSX |

Filtros opcionales de listado: `granjaId`, `puntoId`, `estado`, `fechaDesde`, `fechaHasta`, `pagina` (base cero) y `tamano` (1 a 100). Fechas en formato ISO local, por ejemplo `2026-11-30T10:30:00`. La respuesta es paginada. La visibilidad se restringe a asignaciones: granjas para Operarios, puntos para Supervisores, y vista global para Jefatura.

El JSON de creación incluye `puntoId`, `cloroLibre` (máximo dos decimales), `ph`, `temperatura` y `turbidez`; `fechaHora`, `observaciones` y `clientRequestId` son opcionales. La hora se asigna al momento de recepción si se omite. La fotografía se sube separadamente con `multipart/form-data` al endpoint de evidencia. `estado` y el usuario que registra nunca se aceptan del cliente.

El reporte devuelve total, promedio, mínimo y máximo de cloro, promedios adicionales, conteos por estado, comparación de cloro por punto y conteos de alertas abiertas/cerradas y acciones correctivas. Las exportaciones PDF y Excel incluyen el mismo filtro de granja, punto y período; el Excel separa el resumen y la comparación por punto.

## Swagger

- Swagger UI: `http://localhost:8083/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8083/v3/api-docs`

En un emulador Android, el host del computador es `http://10.0.2.2:8083/`. En un teléfono físico, usa la IP local del computador. Las solicitudes HTTP son solo para desarrollo local; publica el servicio con HTTPS.
