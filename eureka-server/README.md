# Eureka Server

Servidor de descubrimiento de servicios de AquaControl (Spring Cloud Netflix Eureka, Spring Boot 3.4 y Java 21). Centraliza el registro de los microservicios del proyecto: los servicios se anuncian aquí y entre ellos se localizan por nombre.

## Ejecución

```powershell
.\run-local.ps1
```

El servidor escucha en `http://localhost:8761` y su panel de administración queda en `http://localhost:8761/`. No requiere base de datos ni JWT.

Eureka es infraestructura de descubrimiento y no expone una API de negocio propia para documentar con Swagger; su panel de registro es la interfaz adecuada. La documentación OpenAPI de las APIs de negocio se consulta desde el Gateway en `http://localhost:8080/swagger-ui.html`.

## Registro de microservicios

Cada microservicio se registra apuntando a este servidor (variable `EUREKA_URL`, por defecto `http://localhost:8761/eureka/`):

| Microservicio | Puerto | Estado |
|---|---|---|
| granjas-puntos | 9094 | Cliente Eureka configurado |
| usuarios-acceso | 8082 | Cliente Eureka configurado; consulta `granjas-puntos` |
| mediciones | 8083 | Cliente Eureka configurado; consulta `granjas-puntos` y `alertas-y-desviaciones` |
| alertas-y-desviaciones | 8084 | Cliente Eureka configurado; consulta `mediciones` y `granjas-puntos` |
| gateway | 8080 | Cliente Eureka y balanceo por nombre de servicio |

Inicia Eureka antes que los demás servicios. En el panel deben aparecer `GRANJAS-PUNTOS`, `USUARIOS-ACCESO`, `MEDICIONES`, `ALERTAS-Y-DESVIACIONES` y `GATEWAY` con estado `UP`. Los servicios pueden arrancar sin Eureka, pero las llamadas entre servicios no podrán resolver sus dependencias hasta que exista registro.

## Pruebas

```powershell
.\mvnw.cmd test
```
