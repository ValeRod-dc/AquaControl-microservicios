# Eureka Server

Servidor de descubrimiento de servicios de AquaControl (Spring Cloud Netflix Eureka, Spring Boot 3.4 y Java 21). Centraliza el registro de los microservicios del proyecto: los servicios se anuncian aquí y entre ellos se localizan por nombre.

## Ejecución

```powershell
.\run-local.ps1
```

El servidor escucha en `http://localhost:8761` y su panel de administración queda en `http://localhost:8761/`. No requiere base de datos ni JWT.

## Registro de microservicios

Cada microservicio se registra apuntando a este servidor (variable `EUREKA_URL`, por defecto `http://localhost:8761/eureka/`):

| Microservicio | Puerto | Estado |
|---|---|---|
| granjas-puntos | 9094 | Cliente Eureka configurado |
| usuarios-acceso | 8082 | Pendiente de configuración |
| mediciones | 8083 | Pendiente de configuración |
| alertas-desviaciones | pendiente | Pendiente de configuración |

Para verificar el registro: inicia el Eureka Server, luego `.\run-local.ps1` de `granjas-puntos` y abre el panel; el servicio aparece en **Instances currently registered** con estado `UP`. Si el servidor no está disponible, los servicios arrancan igualmente e reintenta el registro en segundo plano.

## Pruebas

```powershell
.\mvnw.cmd test
```
