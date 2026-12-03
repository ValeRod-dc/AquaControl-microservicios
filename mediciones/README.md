# Microservicio de Mediciones

API REST de AquaControl con Spring Boot 3.4, Java 21, Spring Security, JWT, JPA, MariaDB y Swagger. El catálogo oficial es propiedad de `granjas-puntos`; Mediciones lo consulta en vivo mediante Eureka para mostrar granjas/puntos, validar altas y aplicar las asignaciones del JWT.

## Requisitos y ejecución

- Java 21 y PowerShell.
- XAMPP con MySQL/MariaDB iniciado.
- Eureka, `granjas-puntos` y `alertas-y-desviaciones` deben estar registrados antes de iniciar el servicio. Mediciones se comunica directamente con ellos mediante Eureka.
- La base `mediciones_db` debe existir antes de arrancar. Flyway crea y actualiza sus tablas automáticamente al iniciar el servicio.
- En una base existente sin historial Flyway, Flyway la registra como versión 1 y aplica las migraciones posteriores. V4 elimina las tablas legacy de alertas y acciones correctivas, ahora propiedad del servicio `alertas-y-desviaciones`.
- Las migraciones están en `src/main/resources/db/migration`. No ejecutes esos SQL manualmente ni borres `flyway_schema_history`: Flyway registra las versiones y no las repite.
- Ejecutar `.\run-local.ps1` desde esta carpeta. El servicio escucha en `http://localhost:8083`.

El script reutiliza la variable de usuario de Windows `JWT_SECRET` generada por el microservicio Usuarios y Acceso. Si aún no existe, genera una clave automáticamente y la guarda en el perfil de Windows. **Ambos microservicios deben usar el mismo JWT_SECRET** para validar los mismos tokens. No guardes esa clave en el repositorio.

Por defecto, MariaDB usa `localhost:3306`, usuario `root` y contraseña vacía, como XAMPP local. Si tu instalación es distinta, define `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` antes de ejecutar el script.

El simulador de datos ficticios está desactivado por defecto para no mezclar datos de demostración con mediciones reales. Solo se activa explícitamente con `MEDICIONES_SIMULADOR_ENABLED=true`; no lo actives en un entorno con datos reales.

Para detener el servicio, usa `Ctrl+C` en la terminal.

## Pruebas

```powershell
.\mvnw.cmd test
```

Las pruebas usan H2 aislado: validan JWT firmado, autorización por rol, privacidad de registros del operario, creación, filtros, valores permitidos y OpenAPI; no necesitan la base MySQL activa.

## Autenticación y permisos

Todas las rutas `/api/**` requieren un JWT vigente emitido por Usuarios y Acceso. En Swagger, pulsa **Authorize** y pega el `accessToken` sin escribir el prefijo `Bearer`; Swagger lo añade automáticamente. Para obtener un token, inicia sesión en `POST /api/v1/auth/login` del microservicio Usuarios y Acceso.

- **Operario:** puede consultar y registrar mediciones solo en puntos reales del catálogo que pertenezcan a sus granjas asignadas.
- **Supervisor:** puede consultar y registrar/verificar mediciones solo en los puntos asignados; revisa alertas y registra acciones correctivas.
- **Jefatura:** tiene consulta global de mediciones y acceso exclusivo a reportes; no puede registrar ni cerrar alertas.
- Usuarios y Acceso incluye los IDs de granjas y puntos en el JWT. Al cambiar asignaciones, inicia sesión nuevamente para obtener el alcance actualizado.
- El rol y el token se validan en el backend. No se aceptan solicitudes anónimas ni roles distintos.
- Los clientes pueden enviar `clientRequestId` UUID para hacer reintentos idempotentes: repetir la misma clave del mismo usuario devuelve la medición ya creada, sin duplicarla.
- Solo un Supervisor puede corregir una medición existente; se conservan su punto, fecha/hora y usuario de registro.
- Cada corrección guarda una copia inmutable de los valores anteriores y nuevos, junto al ID del Supervisor obtenido del JWT y la fecha UTC. El historial es consultable por Supervisores y Jefatura con el mismo alcance de puntos que aplica a la medición.
- `estado` se calcula en el servidor a partir del cloro: `NORMAL` desde 3.00 hasta 5.00 ppm inclusive; `ADVERTENCIA` desde 2.00 (inclusive) hasta 3.00 (exclusive), o por encima de 5.00 hasta 6.00 (inclusive); `CRITICO` por debajo de 2.00 o por encima de 6.00.
- Al corregir una medición, el cloro debe quedar en el rango NORMAL inclusivo de 3.00–5.00 ppm; el servidor rechaza valores fuera de ese rango.
- El cloro libre se valida y almacena con dos decimales. pH, temperatura y turbidez son campos adicionales.
- Cada medición en advertencia o crítica genera automáticamente una alerta en `alertas-y-desviaciones`, mediante su endpoint interno protegido por `ALERTAS_API_KEY`.
- Operarios registran acciones correctivas en `alertas-y-desviaciones`. Un Supervisor puede cerrar una alerta solo después de una acción y de una medición posterior, del mismo punto, con estado `NORMAL`. El historial registra responsable, fechas y mediciones relacionadas.
- Las alertas y acciones correctivas solo se guardan en la base propiedad de `alertas-y-desviaciones`; Mediciones las consulta y registra mediante su API.

Usuarios y Acceso valida las asignaciones contra `granjas-puntos`; Mediciones valida el punto solicitado contra el catálogo actual y el JWT. Si el catálogo no está disponible, responde `503` en vez de aceptar datos desactualizados. Los reportes consultan alertas y acciones al microservicio dueño.

## Endpoints

| Método | Ruta | Acceso | Función |
|---|---|---|---|
| POST | `/api/v1/mediciones` | Operario, Supervisor | Registra una medición; la identidad procede del JWT |
| GET | `/api/v1/mediciones` | Operario, Supervisor, Jefatura | Lista con filtros y paginación; el operario solo ve las propias |
| GET | `/api/v1/mediciones/{id}` | Operario, Supervisor, Jefatura | Consulta una medición; un operario no accede a registros ajenos |
| GET | `/api/v1/mediciones/{id}/historial-correcciones` | Supervisor, Jefatura | Consulta las correcciones anteriores y nuevas, su responsable y fecha |
| POST | `/api/v1/mediciones/{id}/evidencia` | Operario, Supervisor | Sube una fotografía JPG, PNG o WEBP (máximo 5 MB) |
| GET | `/api/v1/mediciones/{id}/evidencia` | Operario, Supervisor, Jefatura | Descarga la evidencia de una medición |
| GET | `/api/v1/catalogo/granjas` | Todos los roles | Lista las granjas visibles para el usuario |
| GET | `/api/v1/catalogo/puntos` | Todos los roles | Lista puntos visibles; acepta `granjaId` |
| GET | `/api/v1/mediciones/reporte` | Jefatura | Reporte de mediciones, alertas y acciones; filtros por granja, punto y período |
| GET | `/api/v1/mediciones/reporte/pdf` | Jefatura | Descarga el reporte filtrado como PDF |
| GET | `/api/v1/mediciones/reporte/excel` | Jefatura | Descarga el reporte filtrado como libro XLSX |

Filtros opcionales de listado: `granjaId`, `puntoId`, `estado`, `fechaDesde`, `fechaHasta`, `pagina` (base cero) y `tamano` (1 a 100). Fechas en formato ISO local, por ejemplo `2026-11-30T10:30:00`. La respuesta es paginada. La visibilidad se restringe a asignaciones: granjas para Operarios, puntos para Supervisores, y vista global para Jefatura.

El JSON de creación incluye `puntoId`, `cloroLibre` (máximo dos decimales), `ph`, `temperatura` y `turbidez`; `fechaHora`, `observaciones` y `clientRequestId` son opcionales. La hora se asigna al momento de recepción si se omite. La fotografía se sube separadamente con `multipart/form-data` al endpoint de evidencia. `estado` y el usuario que registra nunca se aceptan del cliente.

El reporte devuelve total, promedio, mínimo y máximo de cloro, promedios adicionales, conteos por estado, comparación de cloro por punto y conteos de alertas abiertas/cerradas y acciones correctivas. Las exportaciones PDF y Excel incluyen el mismo filtro de granja, punto y período; el Excel separa el resumen y la comparación por punto.

## Swagger

- Swagger UI: `http://localhost:8083/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8083/v3/api-docs`

El Gateway está disponible en `http://localhost:8080`; la ruta de Mediciones es la misma `/api/v1/mediciones/...`. Para Swagger usa el puerto directo del servicio (`8083`). En un emulador Android usa `http://10.0.2.2:8080/` como base común. En un teléfono físico, usa la IP local del computador. Las solicitudes HTTP son solo para desarrollo local; publica el servicio con HTTPS.
