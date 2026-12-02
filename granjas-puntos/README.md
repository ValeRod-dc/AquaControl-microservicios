# Microservicio de Granjas y Puntos de Medición

API REST de AquaControl con Spring Boot 3.4, Java 21, Spring Security, JWT, JPA, MySQL/MariaDB, Flyway y Swagger. Es el servicio dueño del catálogo de granjas y puntos: expone operaciones CRUD completas y se registra en Eureka. Mediciones y Usuarios y Acceso consultan este servicio para validar los IDs y permisos; no dependen de IDs fijos.

## Requisitos y ejecución

- Java 21 y PowerShell.
- XAMPP con MySQL/MariaDB iniciado.
- La base `granjas_puntos_db` debe existir antes de arrancar. Flyway crea y actualiza sus tablas automáticamente al iniciar el servicio; si la base recién creada está vacía, la primera ejecución registra la versión 1 y aplica las migraciones. Opcionalmente puedes ejecutar `database/granjas-puntos.sql` para crear la base con el catálogo inicial.
- Ejecutar `.\run-local.ps1` desde esta carpeta. El servicio escucha en `http://localhost:9094`.

El script reutiliza la variable de usuario de Windows `JWT_SECRET` generada por el microservicio Usuarios y Acceso. Si aún no existe, genera una clave automáticamente y la guarda en el perfil de Windows. **Todos los microservicios deben usar el mismo JWT_SECRET** para validar los mismos tokens. No guardes esa clave en el repositorio.

Por defecto, MariaDB usa `localhost:3306`, usuario `root` y contraseña vacía, como XAMPP local. Si tu instalación es distinta, define `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` antes de ejecutar el script.

El servicio se registra en Eureka en `http://localhost:8761/eureka/` (variable `EUREKA_URL`). Inicia Eureka antes que `granjas-puntos`, Usuarios y Acceso, Mediciones y Gateway para que la resolución de servicios esté disponible al momento de registrar mediciones.

Para detener el servicio, usa `Ctrl+C` en la terminal.

## Pruebas

```powershell
.\mvnw.cmd test
```

Las pruebas usan H2 aislado: validan JWT firmado, autorización por rol, CRUD de granjas y puntos, validación de campos, conflictos de código duplicado y el catálogo inicial; no necesitan la base MySQL activa ni el servidor Eureka.

## Autenticación y permisos

Todas las rutas `/api/**` requieren un JWT vigente emitido por Usuarios y Acceso. En Swagger, pulsa **Authorize** y pega el `accessToken` sin escribir el prefijo `Bearer`; Swagger lo añade automáticamente. Para obtener un token, inicia sesión en `POST /api/v1/auth/login` del microservicio Usuarios y Acceso.

- **Operario:** solo consulta granjas y puntos.
- **Supervisor:** consulta y crea, actualiza o elimina granjas y puntos.
- **Jefatura:** consulta global y gestión completa del catálogo.
- El rol y el token se validan en el backend. No se aceptan solicitudes anónimas ni roles distintos.
- No se puede eliminar una granja que tenga puntos de medición asociados (409); elimina primero sus puntos.
- Los códigos de granja y de punto son únicos (409 si se repiten).
- El `tipo` de punto se guarda en mayúsculas (`BEBEDERO`, `ESTANQUE`, `DISTRIBUCION`).

## Endpoints

| Método | Ruta | Acceso | Función |
|---|---|---|---|
| GET | `/api/v1/granjas` | Todos los roles | Lista las granjas |
| GET | `/api/v1/granjas/{id}` | Todos los roles | Consulta una granja |
| GET | `/api/v1/granjas/{id}/puntos` | Todos los roles | Lista los puntos de una granja |
| POST | `/api/v1/granjas` | Supervisor, Jefatura | Crea una granja |
| PUT | `/api/v1/granjas/{id}` | Supervisor, Jefatura | Actualiza una granja |
| DELETE | `/api/v1/granjas/{id}` | Supervisor, Jefatura | Elimina una granja sin puntos |
| GET | `/api/v1/puntos` | Todos los roles | Lista puntos; acepta `granjaId` |
| GET | `/api/v1/puntos/{id}` | Todos los roles | Consulta un punto |
| POST | `/api/v1/puntos` | Supervisor, Jefatura | Crea un punto |
| PUT | `/api/v1/puntos/{id}` | Supervisor, Jefatura | Actualiza un punto |
| DELETE | `/api/v1/puntos/{id}` | Supervisor, Jefatura | Elimina un punto |

La granja acepta `codigo`, `nombre`, `ubicacion` y opcionalmente `latitud` y `longitud` (usadas por la app para mostrar el clima con la API externa). El punto acepta `granjaId`, `codigo`, `nombre`, `galpon` y `tipo`. Las respuestas de error usan `status`, `mensaje`, `campos` y `ruta`.

## Swagger

- Swagger UI: `http://localhost:9094/swagger-ui.html`
- OpenAPI JSON: `http://localhost:9094/v3/api-docs`

El Gateway está disponible en `http://localhost:8080`; la ruta pública conserva los prefijos `/api/v1/granjas/...` y `/api/v1/puntos/...`. Para Swagger usa el puerto directo del servicio (`9094`). En un emulador Android, usa `http://10.0.2.2:8080/` como URL base común. En un teléfono físico, usa la IP local del computador. Las solicitudes HTTP son solo para desarrollo local; publica el servicio con HTTPS.
