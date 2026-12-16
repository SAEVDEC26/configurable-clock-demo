# Simulación del tiempo en el sistema electoral

Este demo de Java 25 y Spring Boot 4.2.0 permite recorrer las fases de una elección ficticia de 2027 sin cambiar la hora del equipo. Los datos viven en memoria y se pierden al reiniciar la aplicación.

## Inicio rápido

1. Desde esta carpeta, con Java 25, ejecuta `.\mvnw.cmd spring-boot:run` en PowerShell.
2. Abre [Scalar](http://localhost:8080/scalar) o ejecuta, en orden, [las solicitudes HTTP de la demostración](http/clock-and-electoral-flow.http). La especificación OpenAPI 3.2 vive en [docs/api/openapi.yaml](docs/api/openapi.yaml) y se sirve en `/docs/api/openapi.yaml`.
3. Para repetir el flujo, reinicia la aplicación o cambia el código de elección en el archivo `.http`. Restablecer el reloj **no** borra los datos ni retrocede las fases.

```bash
curl -fsS http://localhost:8080/api/clock
curl -fsS -X PUT http://localhost:8080/api/clock \
  -H 'Content-Type: application/json' \
  -d '{"dateTime":"2027-06-27T07:00:00"}'
curl -fsS -X POST http://localhost:8080/api/clock/reset
```

Los ejemplos de `curl` usan sintaxis de Bash; en Windows también se puede usar el archivo `.http`. `dateTime` es una fecha y hora local ISO-8601 en `America/Guatemala`, sin sufijo `Z` ni desfase.

## Reglas de la demostración

| Operación | Condición temporal |
| --- | --- |
| Registrar partido, candidatura o empadronar | Se admite el instante exacto del límite correspondiente, si la fase lo permite. |
| Programar | Solo después del límite de candidaturas. |
| Abrir y cerrar | Desde el inicio o el fin de la jornada, respectivamente. |
| Votar | Solo en `ABIERTA` y antes del instante exacto de cierre. |
| Publicar | Solo en `CERRADA`. `PUBLICADA` representa el estado definitivo; el demo no implementa un escrutinio. |

Las fechas del calendario deben ser estrictamente crecientes. Las reglas de negocio devuelven `400` para datos o referencias inválidas y `409` para conflictos de fase, plazos o duplicados. El demo no autentica usuarios ni garantiza el secreto del voto; usa únicamente datos ficticios y no lo expongas como un sistema electoral real.

## Arquitectura y organización de paquetes

- `clock/`: `ConfigurableClock` extiende `java.time.Clock` usando `Clock.offset(...)` en `America/Guatemala`, `clock/config/` registra el bean, `clock/controller/` expone `/api/clock` y `clock/dto/` agrupa las solicitudes y respuestas del reloj.
- `electoral/`: separado por responsabilidad técnica en `controller/`, `dto/` (únicamente `CreateElectionRequest` con las fechas), `service/` (`ElectionService`) y `exception/`. Los demás endpoints del flujo no requieren cuerpo; solo validan la fase y el plazo temporal con el reloj inyectado.
- Los servicios electorales reciben `java.time.Clock` por constructor y consultan `LocalDateTime.now(clock)`. No dependen de la clase que modifica el tiempo.

### Cómo reutilizar el reloj

1. Copia el paquete `clock/` (al menos `ConfigurableClock` y `clock/config/ClockConfiguration`) en tu aplicación y adapta la zona horaria al dominio.
2. Inyecta `Clock` en los servicios y reemplaza las llamadas directas a `LocalDateTime.now()` por `LocalDateTime.now(clock)`.
3. En pruebas, pasa un `Clock.fixed(...)` a `ConfigurableClock` para controlar el tiempo sin esperas. Si llevas el controlador HTTP a un proyecto real, restringe su exposición únicamente a ambientes no productivos.

Ejecuta `.\mvnw.cmd test` para verificar el reloj y el flujo electoral.

## Referencias

- Oficial: [API `java.time.Clock` de Java 25](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/Clock.html).
- Propuesta didáctica: [plan de la demostración](PLAN.md).
