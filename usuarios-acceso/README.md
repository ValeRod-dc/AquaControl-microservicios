# Microservicio de Usuarios y Acceso

API REST de AquaControl con Spring Boot 3.4, Java 21, Spring Security, JWT, JPA, MySQL/MariaDB, Flyway y Swagger. El esquema versionado se encuentra en `src/main/resources/db/migration`.

## Requisitos

- Java 21.
- XAMPP con MySQL/MariaDB iniciado y las bases `usuarios_acceso_db` y `granjas_puntos_db` creadas.
- Eureka y `granjas-puntos` iniciados antes de administrar usuarios con asignaciones.
- Flyway ejecuta las migraciones versionadas al iniciar el servicio. En una base existente sin historial Flyway, la primera ejecución la registra como versión 1 y aplica las siguientes migraciones sin borrar las tablas ni los datos.
- PowerShell y el wrapper de Maven incluido.

Inicia XAMPP y ejecuta desde esta carpeta:

```powershell
.\run-local.ps1
```

La primera vez, el script genera `JWT_SECRET` automáticamente y lo guarda en las variables de entorno de usuario de Windows. También pide el correo y la contraseña de la primera cuenta JEFATURA si aún no están configurados. Copia estas credenciales de desarrollo cuando las solicite:

| Cuenta | Correo | Contraseña |
|---|---|---|
| Jefatura inicial | `jefatura@empresa.cl` | `12345678` |

Windows protege la contraseña con cifrado DPAPI en el perfil local del usuario. No se guardan secretos ni contraseñas en el repositorio. En ejecuciones siguientes, no vuelve a pedirlos y basta con el mismo comando.

El bootstrap crea la cuenta JEFATURA solo si la tabla `usuarios` está vacía. Usa estas mismas credenciales para iniciar sesión en Swagger y en la app Android. **Son credenciales públicas solo para desarrollo local; cámbialas antes de cualquier despliegue o uso real.** Si cambias de computador o usuario de Windows, vuelve a ejecutar el script para crear una nueva configuración local.

Configura `DB_USERNAME`, `DB_PASSWORD` y `DB_URL` como variables de entorno si tu instalación de MariaDB no usa los valores locales de XAMPP. La base de datos debe existir antes de arrancar; Flyway crea y actualiza las tablas dentro de ella. Hibernate valida el esquema después de ejecutar las migraciones. El servicio escucha directamente en `http://localhost:8082` y también se registra en Eureka.

Al crear o actualizar un usuario con `granjaIds` o `puntoIds`, Usuarios y Acceso valida esos IDs consultando el catálogo real de `granjas-puntos` por Eureka y reenvía el JWT de Jefatura. Si el catálogo no está disponible, responde `503` y no guarda la asignación.

Las migraciones están en `src/main/resources/db/migration`. No ejecutes sus SQL manualmente ni borres `flyway_schema_history`: Flyway registra cada versión aplicada y no la repite en los siguientes arranques. Para crear una base vacía, créala primero en MariaDB; Flyway ejecutará V1 y V2 al iniciar.

## Pruebas

```powershell
.\mvnw.cmd test
```

Las pruebas usan H2 aislado y no requieren una base MySQL activa.

## Endpoints principales

| Método | Ruta | Acceso | Función |
|---|---|---|---|
| POST | `/api/v1/auth/login` | Público | Autentica y entrega un JWT |
| GET | `/api/v1/auth/me` | Autenticado | Consulta al usuario del token |
| GET | `/api/v1/usuarios/me` | Autenticado | Consulta el perfil propio |
| PUT | `/api/v1/usuarios/me` | Autenticado | Actualiza nombre y correo propios |
| PUT | `/api/v1/usuarios/me/password` | Autenticado | Cambia la contraseña propia tras verificar la actual |
| GET | `/api/v1/usuarios` | Jefatura | Lista usuarios |
| GET | `/api/v1/usuarios/{id}` | Jefatura | Consulta un usuario |
| POST | `/api/v1/usuarios` | Jefatura | Crea usuario, rol y asignaciones de granjas/puntos |
| PUT | `/api/v1/usuarios/{id}` | Jefatura | Actualiza usuario y asignaciones; permite restablecer la contraseña |
| DELETE | `/api/v1/usuarios/{id}` | Jefatura | Desactiva al usuario y conserva su historial |

Roles válidos: `OPERARIO`, `SUPERVISOR` y `JEFATURA`. Las contraseñas se almacenan con BCrypt. No se permite desactivar la última cuenta de jefatura activa. Tras iniciar sesión, las solicitudes protegidas deben incluir `Authorization: Bearer <accessToken>`. El token dura 15 minutos por defecto; se puede cambiar con `JWT_ACCESS_TOKEN_TTL` (por ejemplo, `PT30M`).

Para cambiar su contraseña, el usuario autenticado envía `contrasenaActual` y `nuevaContrasena` a `PUT /api/v1/usuarios/me/password`. La nueva contraseña debe tener entre 8 y 72 caracteres y no puede ser igual a la actual. El endpoint no acepta un ID de usuario, por lo que solo modifica la cuenta asociada al JWT.

Jefatura puede restablecer la contraseña de una cuenta desde la administración de usuarios o mediante `PUT /api/v1/usuarios/{id}`, proporcionando `contrasena` en la solicitud. Si se omite o queda vacía, se conserva la clave vigente. La contraseña se almacena con BCrypt y nunca se devuelve en la respuesta; Jefatura debe comunicar la nueva credencial al usuario por un canal seguro.

En cada usuario administrado por Jefatura:

- `OPERARIO`: asigna `granjaIds` existentes; Mediciones permite consultar y registrar solo puntos reales pertenecientes a esas granjas.
- `SUPERVISOR`: asigna `puntoIds` existentes; Mediciones permite revisar alertas y registrar/verificar mediciones únicamente en esos puntos.
- `JEFATURA`: tiene vista global y consulta reportes; no necesita asignaciones.

El JWT incluye `userId`, rol, `granjaIds` y `puntoIds`. Al cambiar asignaciones, el usuario debe iniciar sesión nuevamente para recibir un token actualizado. Los IDs provienen del servicio `granjas-puntos`; no se deben asumir IDs fijos.

La respuesta de errores usa `status`, `mensaje`, `campos` y `ruta`. Correos se normalizan a minúsculas. La desactivación no invalida un JWT ya emitido, que seguirá vigente hasta su expiración; por defecto, como máximo 15 minutos.

## Swagger

- Swagger UI: `http://localhost:8082/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8082/v3/api-docs`

La entrada común para la app y clientes es el Gateway: `http://localhost:8080/`. Las rutas de Usuarios y Acceso conservan sus prefijos `/api/v1/...`.

En Swagger, usa **Authorize** y pega el JWT recibido desde el login para probar los endpoints protegidos.

## Integración Android con Retrofit

La app debe consumir la API HTTP; no debe conectarse directamente a MySQL. Para iniciar sesión, envía `POST /api/v1/auth/login` con:

```json
{
  "correo": "jefatura@empresa.cl",
  "contrasena": "12345678"
}
```

La respuesta contiene `accessToken`, `tokenType`, `expiresAt` y `usuario`. Conserva el token de forma segura en Android y envíalo en las solicitudes protegidas como `Authorization: Bearer <accessToken>`. Usa `http://10.0.2.2:8080/` como URL base desde el emulador Android; en un teléfono físico, usa la IP local del computador. No incluyas el secreto JWT ni credenciales de administración en la app.
