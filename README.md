# AquaControl — Microservicios

Backend de AquaControl dividido en seis proyectos Spring Boot. Eureka permite descubrir los servicios; el Gateway es la entrada HTTP para la aplicación y distribuye las rutas de negocio. Cada servicio es responsable de sus propios datos y valida las solicitudes protegidas con JWT.

## Servicios y puertos locales

| Servicio | Puerto | Responsabilidad |
|---|---:|---|
| `eureka-server` | 8761 | Registro y descubrimiento de servicios |
| `gateway` | 8080 | Entrada común; enruta peticiones a los microservicios |
| `usuarios-acceso` | 8082 | Inicio de sesión, usuarios, roles, asignaciones y emisión de JWT |
| `mediciones` | 8083 | Mediciones, evidencias y reportes |
| `alertas-y-desviaciones` | 8084 | Alertas y acciones correctivas |
| `granjas-puntos` | 9094 | Catálogo de granjas y puntos de medición |

## Requisitos

- Java 21 y PowerShell.
- MariaDB/MySQL local, por ejemplo el incluido con XAMPP.
- Ejecutar los servicios desde sus respectivas carpetas usando el `run-local.ps1` incluido.
- Los scripts están orientados al entorno local de desarrollo; revisa el README de cada servicio antes de cambiar credenciales o desplegar.

Antes del primer arranque, crea las bases de datos que usan los servicios:

```sql
CREATE DATABASE IF NOT EXISTS usuarios_acceso_db;
CREATE DATABASE IF NOT EXISTS granjas_puntos_db;
CREATE DATABASE IF NOT EXISTS mediciones_db;
CREATE DATABASE IF NOT EXISTS alertas_db;
```

Los servicios con Flyway crean y actualizan sus tablas al iniciar. `granjas-puntos` puede cargar datos iniciales mediante su script `database/granjas-puntos.sql`, según las instrucciones de su README. No ejecutes manualmente las migraciones ni borres las tablas de historial de Flyway.

## Arranque local

Abre una terminal PowerShell por servicio y ejecuta los comandos en este orden:

Ejecutar en terminal en caso de que `.\run-local.ps1` de error: Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
1. Inicia MariaDB/MySQL.
2. Desde `eureka-server`, ejecuta `.\run-local.ps1`.
3. Desde `granjas-puntos`, ejecuta `.\run-local.ps1`.
4. Desde `usuarios-acceso`, ejecuta `.\run-local.ps1`.
5. Desde `alertas-y-desviaciones`, ejecuta `.\run-local.ps1`.
6. Desde `mediciones`, ejecuta `.\run-local.ps1`.
7. Desde `gateway`, ejecuta `.\run-local.ps1`.

Espera a que cada servicio esté disponible antes de iniciar el siguiente. El panel de Eureka está en `http://localhost:8761/`; una vez registrados, deben aparecer `GRANJAS-PUNTOS`, `USUARIOS-ACCESO`, `ALERTAS-Y-DESVIACIONES`, `MEDICIONES` y `GATEWAY` como `UP`.

Los servicios que validan JWT deben compartir el mismo `JWT_SECRET`. Los scripts locales generan o reutilizan esa clave en las variables de entorno del usuario de Windows. La comunicación interna Mediciones → Alertas usa además `ALERTAS_API_KEY`, que debe coincidir entre ambos servicios. Las claves predeterminadas de desarrollo no deben utilizarse en producción.

Para detener cada servicio, usa `Ctrl+C` en su terminal.

## Rutas y comunicación

La aplicación móvil debe consumir el Gateway, no conectarse directamente a las bases de datos:

| Prefijo público | Servicio destino |
|---|---|
| `/api/v1/auth/**`, `/api/v1/usuarios/**` | `usuarios-acceso` |
| `/api/v1/mediciones/**`, `/api/v1/catalogo/**` | `mediciones` |
| `/api/v1/granjas/**`, `/api/v1/puntos/**` | `granjas-puntos` |
| `/api/v1/alertas/**` | `alertas-y-desviaciones` |

Base local del Gateway: `http://localhost:8080/`. En el emulador Android de Android Studio, usa `http://10.0.2.2:8080/`; en un teléfono físico conectado a la misma red, usa la IP local del computador. Las URLs HTTP son solo para desarrollo local; los despliegues deben usar HTTPS.

Los microservicios de negocio reciben el JWT como `Authorization: Bearer <accessToken>` y aplican sus propios controles de rol y asignación. El endpoint de integración `/api/internal/v1/alertas/desviaciones` está protegido por clave de servicio y no tiene una ruta pública en el Gateway.

El flujo de desviaciones es REST síncrono: Mediciones crea la alerta en `alertas-y-desviaciones` cuando registra una medición `ADVERTENCIA` o `CRITICO`. Los reportes de Mediciones consultan al servicio de Alertas para obtener el resumen de alertas y acciones. Alertas es el dueño de esos registros; no se usa un broker de eventos para este flujo.

## Swagger y OpenAPI

La interfaz unificada del Gateway está en `http://localhost:8080/swagger-ui.html`. Las especificaciones de cada API están disponibles detrás del Gateway:

- Usuarios y Acceso: `/docs/usuarios-acceso/v3/api-docs`
- Mediciones: `/docs/mediciones/v3/api-docs`
- Granjas y Puntos: `/docs/granjas-puntos/v3/api-docs`
- Alertas y Desviaciones: `/docs/alertas-y-desviaciones/v3/api-docs`

Eureka es infraestructura de descubrimiento y no expone una API de negocio Swagger.

## Pruebas

Cada carpeta es un proyecto Maven independiente. Ejecuta las pruebas desde cada carpeta:

```powershell
Set-Location .\eureka-server
.\mvnw.cmd test

Set-Location ..\gateway
.\mvnw.cmd test

Set-Location ..\usuarios-acceso
.\mvnw.cmd test

Set-Location ..\granjas-puntos
.\mvnw.cmd test

Set-Location ..\alertas-y-desviaciones
.\mvnw.cmd test

Set-Location ..\mediciones
.\mvnw.cmd test
```

Las pruebas unitarias/de integración de cada proyecto no sustituyen una validación end-to-end con MariaDB, Eureka y todos los servicios levantados. Revisa los README por servicio para ver los escenarios cubiertos, sus endpoints y sus requisitos específicos.

## Documentación por servicio

- [Eureka Server](./eureka-server/README.md)
- [Gateway](./gateway/README.md)
- [Usuarios y Acceso](./usuarios-acceso/README.md)
- [Granjas y Puntos](./granjas-puntos/README.md)
- [Mediciones](./mediciones/README.md)
- [Alertas y Desviaciones](./alertas-y-desviaciones/README.md)
