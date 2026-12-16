# Plan de implementación — `configurable-clock-demo`

Proyecto de ejemplo en **Java 25 + Spring Boot 4.2.0** para demostrar cómo simular la fecha y hora de la aplicación mediante `java.time.Clock` y validar de extremo a extremo el flujo temporal del Proyecto 1 (*Sistema electoral 2027*).

## 1. Estado actual (ya creado)

- Maven Wrapper (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`)
- `pom.xml` con `spring-boot-starter-webmvc`, `spring-boot-starter-validation`, `springdoc-openapi-starter-webmvc-scalar:3.2.1` y starters de prueba
- `.gitignore`
- `src/main/resources/application.yaml` (perfil por defecto `dev`, `forward-headers-strategy: framework`, Scalar en `/scalar` apuntando de forma relativa a `/v3/api-docs`)
- `gt.edu.cunoc.clockdemo.ConfigurableClockDemoApplication`
- `gt.edu.cunoc.clockdemo.config.OpenApiConfig` (servidor OpenAPI relativo `/` o `server.servlet.context-path` para funcionar igual en local o publicado)
- `gt.edu.cunoc.clockdemo.clock.ConfigurableClock` (extiende `java.time.Clock`, zona `America/Guatemala`, `AtomicReference` con `Clock.offset()`, soporte para fechas futuras y pasadas, `reset()` y `snapshot()`)
- `gt.edu.cunoc.clockdemo.clock.ClockConfiguration` (`@Profile({"dev", "test"})` expone `ConfigurableClock`; `@Profile("!dev & !test")` expone `Clock.system(America/Guatemala)`)
- `gt.edu.cunoc.clockdemo.clock.SetClockRequest` y `ClockStatusResponse`

## 2. Pendiente de implementar

### 2.1 Endpoint REST del reloj (`clock/`)

- **`ClockController`** (`@RestController`, `@RequestMapping("/api/clock")`, `@Profile({"dev", "test"})`)
  - `GET /api/clock` → devuelve `ClockStatusResponse` (`applicationTime`, `realTime`, `zone`, `offset`, `offsetSeconds`, `simulated`).
  - `PUT /api/clock` → recibe `SetClockRequest` validado (`dateTime` en hora de Guatemala) y retorna el nuevo estado.
  - `POST /api/clock/reset` → restablece el desfase a cero y retorna el estado actual.

### 2.2 Servicios simulados del Proyecto 1 (`electoral/`)

Servicios simples en memoria que **solo inyectan `java.time.Clock`** (nunca `ConfigurableClock`) y usan `LocalDateTime.now(clock)`:

- **Modelos simples**:
  - `ElectionStatus` (`CONFIGURACION`, `PROGRAMADA`, `ABIERTA`, `CERRADA`, `PUBLICADA`)
  - `ElectionCalendar` (5 hitos en `LocalDateTime`: límite de partidos, límite de candidaturas, límite de empadronamiento, inicio de jornada y cierre de jornada)
  - `Election`, `Party`, `Candidacy`, `VoterRegistration`, `Ballot`
  - `BusinessRuleException` + `GlobalExceptionHandler` (`ProblemDetail` con HTTP `400` / `409`)
- **`ElectionService`**
  - `createElection(code, name, calendar)`: inicia en `CONFIGURACION` validando el orden de fechas.
  - `schedule(code)` (`CONFIGURACION -> PROGRAMADA`): exige `now > candidacyRegistrationDeadline`.
  - `open(code)` (`PROGRAMADA -> ABIERTA`): exige `!now.isBefore(electionDayStart)`.
  - `close(code)` (`ABIERTA -> CERRADA`): exige `!now.isBefore(electionDayEnd)`.
  - `publish(code)` (`CERRADA -> PUBLICADA`): marca resultados como definitivos.
- **`RegistrationService`**
  - `registerParty(electionCode, name, acronym)`: exige estado `CONFIGURACION` y `!now.isAfter(partyRegistrationDeadline)`.
  - `registerCandidacy(electionCode, partyAcronym, candidateName, office)`: exige estado `CONFIGURACION` y `!now.isAfter(candidacyRegistrationDeadline)`.
- **`VoterRegistrationService`**
  - `enroll(electionCode, cui)`: exige estado `PROGRAMADA` y `!now.isAfter(voterRegistrationDeadline)`.
- **`VotingService`**
  - `castVote(electionCode, cui, selection)`: exige estado `ABIERTA`, ciudadano empadronado, no haber votado antes y `now.isBefore(electionDayEnd)`.
- **`ElectoralFlowController`** (`/api/elections/...`)
  - Endpoints simples para crear la elección, registrar partidos/candidaturas, avanzar fases, empadronar y emitir votos desde Scalar o un archivo `.http`.

### 2.3 Pruebas automatizadas (`src/test/java/...`)

1. **`ConfigurableClockTest`** (unitaria pura):
   - Tiempo real por defecto (`offset == ZERO`, `simulated == false`).
   - Simular fecha futura y fecha pasada.
   - Avance natural del tiempo (usando un `baseClock` controlable en prueba para evitar `Thread.sleep`).
   - Restablecimiento con `reset()`.
   - Zona horaria `America/Guatemala` y seguridad en accesos concurrentes.
2. **`ElectoralFlowUnitTest`** (unitaria del flujo completo sin Spring):
   - Recorre `CONFIGURACION -> PROGRAMADA -> ABIERTA -> CERRADA -> PUBLICADA` manipulando únicamente `ConfigurableClock`.
   - Verifica tanto operaciones exitosas dentro de plazo como rechazos fuera de plazo o transiciones prematuras.
   - Verifica el restablecimiento final al tiempo real.
3. **`ClockControllerTest`** (`@WebMvcTest` / `MockMvc`):
   - Prueba `GET /api/clock`, `PUT /api/clock` (válido e inválido) y `POST /api/clock/reset`.
4. **`ClockProfileTest`** (`@SpringBootTest` con perfil `prod`):
   - Confirma que en producción `Clock` es el reloj del sistema (`America/Guatemala`), y que ni `ConfigurableClock` ni `ClockController` están registrados en el contexto.

### 2.4 Documentación y ejemplos de consumo

- `README.md`: propósito, arquitectura mínima del reloj, arranque en perfil `dev` vs `prod`, acceso a Scalar (`/scalar`), ejemplos `curl` y guía rápida para integrar `ConfigurableClock` + `ClockConfiguration` en cualquier otro proyecto Spring Boot.
- `http/clock-and-electoral-flow.http`: secuencia completa lista para ejecutar paso a paso.

## 3. Verificación final

- Ejecutar `.\mvnw.cmd test` dentro de `projects/code/configurable-clock-demo` y confirmar que toda la suite pase.
- Verificar manualmente `/scalar` y `/v3/api-docs` comprobando que `servers[0].url` sea `/` (ruta relativa).
