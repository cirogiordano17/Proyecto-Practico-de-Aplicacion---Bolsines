# Tareas 001 — Consultar seguimiento de bolsines (CU 36)

Spec: `specs/001-seguimiento-bolsines/spec.md` (aprobada, cambio de alcance aprobado) · Plan: `specs/001-seguimiento-bolsines/plan.md`
Estado: T1 a T11 implementadas; v1 cerrada (211 tests backend; build y flujos de UI verificados).
Orden: dependencia estricta, una tarea por sesión. No se cierra una tarea con tests en rojo.

**Alcance:** v1 sin patrones de diseño (D-14). Ninguna tarea de esta lista crea adaptadores por modelo de GPS ni hace que las entidades implementen `IIterador`/`IAgregado`.

**Composición:** 10 tareas de código (T1 a T10) + 1 tarea documental de cierre (T11). T4 pertenece a la fase 2 y no es una tarea de la v1: su código se conserva sin uso.

Nota sobre el tamaño: el tope es ~10 archivos **con lógica** por tarea. Las interfaces de repositorio (≈8 líneas), los DTOs (`record` de una línea) y los archivos de configuración se listan aparte y no cuentan para ese tope.

**Renumeración respecto de la versión con Iterator:**

| Antes | Ahora | Qué pasó |
| --- | --- | --- |
| — | **T5** | Nueva: rehacer el modelo según D-16 y D-17 |
| T5 | **T6** | GPS sin Adapter + simulador |
| T6 | **T7** | Servicios de correo y mapa, hashing y gestores |
| T7 + T8 | **T8** | API y DTOs + semilla, aceptación y rendimiento (se agrupan para no pasar de 10 tareas de código) |
| T9 | **T9** | Sin cambios de número (frontend: cliente y login) |
| T10 | **T10** | Sin cambios de número (frontend: pantalla completa) |
| — | **T11** | Nueva: documental de cierre (ADR-005 y `docs/architecture.md`) |

---

## T1 — Cerrar la documentación de arquitectura y los ADR

- [x] **Objetivo:** alinear la documentación con las decisiones de la spec antes de escribir código.
- **Archivos:**
  - `docs/decisions/005-patron-gof-iterator.md` (nuevo: Iterator adoptado, Adapter complementario, Observer fuera de alcance)
  - `docs/decisions/004-patron-gof-observer.md` (marcar como reemplazado por el 005)
  - `docs/decisions/006-inicio-sesion-minimo.md` (nuevo: login con `Sesion`, id en memoria, sin JWT)
  - `docs/architecture.md` (quitar Observer como patrón principal, agregar las entidades mínimas de documentación, cerrar las 4 decisiones abiertas)
  - `specs/INDEX.md` (estado `aprobada`), `MEMORY.md` (estado y próximos pasos)
- **Cubre:** D-1 (hoy reemplazada por D-14), D-7 y las consecuencias documentales 1 a 5 de la spec. Sin RF.
- **Depende de:** —
- **Hecho cuando:** `docs/architecture.md` no menciona Observer como patrón del proyecto ni conserva la sección "Decisiones abiertas"; los ADR 005 y 006 existen con su alternativa descartada; `specs/INDEX.md` muestra `001` como `aprobada`.
- **Puerta de calidad:** revisión cruzada contra `plan.md` §11 (no hay código: no aplica `mvn test`).

## T2 — Modelo de dominio y máquinas de estados

- [x] **Objetivo:** implementar las entidades con su lógica, los valores de estado y los tests de dominio sin Spring.
- **Archivos (lógica):**
  - `backend/src/main/java/com/utn/bolsines/modelo/`: `Usuario`, `Rol`, `ComisionMedica`, `Empleado`, `Sesion`, `Estado`, `TipoDocumento`, `Bolsin`, `Remito`, `CambioEstadoBolsin`, `Documentacion`, `DetalleRemito`
  - `backend/src/main/java/com/utn/bolsines/modelo/excepciones/ErroresDeNegocio.java`
  - `backend/src/test/java/com/utn/bolsines/modelo/`: `BolsinTest`, `RemitoTest`, `CambioEstadoBolsinTest`, `IdentidadTest`
- **Cubre:** RF-001, RF-007, RF-008, RF-010, RF-030, NRF-005, NRF-006; D-9, D-11, D-12, D-13. Máquinas de estados de Bolsín y Remito **sin RF** (D-11).
- **Depende de:** T1
- **Hecho cuando:** `mvn test` pasa con tests que verifican las transiciones válidas e inválidas de Bolsín y Remito, `sosActual()`/`sosEnviado()` con y sin `fechaHoraFin`, `esEnviado()`, `esTuCM()`, `sosGCM()`, `esTuUsuario()`, y que ninguna entidad expone la contraseña.
- **Puerta de calidad:** `mvn test` en `backend/` (sin levantar Spring en los tests de dominio).

## T3 — Repositorios, reloj y excepciones de infraestructura

- [x] **Objetivo:** exponer el acceso a datos que el CU necesita y el `Clock` con zona.
- **Archivos (lógica):** `config/ClockConfig.java`.
- **Archivos (interfaces, no cuentan para el tope):** `repositorio/BolsinRepository`, `CambioEstadoBolsinRepository`, `RemitoRepository`, `EstadoRepository`, `ComisionMedicaRepository`, `EmpleadoRepository`, `RolRepository`, `UsuarioRepository`, `SesionRepository`, `DocumentacionRepository`, `DetalleRemitoRepository`, `TipoDocumentoRepository`; `config/WebConfig.java`.
- **Cubre:** RF-011, RF-023, RF-031b (consultas derivadas), RF-048 y NRF-005 (`Clock` con `America/Argentina/Buenos_Aires`), NRF-006 (CORS restringido), NRF-008.
- **Depende de:** T2
- **Hecho cuando:** el contexto de Spring arranca con los 12 repositorios y un único bean `Clock` con la zona configurada; no hay consultas JPQL escritas a mano que puedan evitarse con consultas derivadas.
- **Puerta de calidad:** `mvn test` en `backend/`.

## T4 — Patrón Iterator con el filtro en `comprobarFiltro()` — fase 2, código conservado sin uso

- [x] **(fase 2 — código conservado sin uso)**
- **Objetivo:** recorrer bolsines y cambios de estado con `IIterador`/`IAgregado` y resolver los filtros en el iterador. **No es una tarea de la v1:** por D-14 el código queda en `patrones/` sin uso y se retoma en la fase 2.
- **Archivos:**
  - `patrones/IIterador.java`, `patrones/IAgregado.java`, `patrones/IteradorBolsines.java`, `patrones/IteradorCambiosEstado.java`
  - `src/test/.../patrones/IteradorBolsinesTest.java`, `IteradorCambiosEstadoTest.java`
  - Ajuste mínimo en `modelo/Bolsin.java` y `modelo/CambioEstadoBolsin.java` para declarar `IAgregado`/`IIterador` — **revertido en T5**.
- **Cubre (fase 2):** RF-022 (diferido), RF-023 a RF-027 como semántica de referencia; CL-003, CL-006, CL-009; D-10.
- **Depende de:** T2, T3
- **Hecho cuando:** la v1 no dependa de estas clases (se verifica en T5); mientras tanto, los tests recorren colecciones vacía, de uno y de varios elementos y el filtro mantiene la semántica de D-10.
- **Puerta de calidad:** `mvn test` en `backend/`.

## T5 — Modelo según D-16 y D-17: estado por repositorio y por cadena de cambios

- [x] **Objetivo:** dejar el modelo de la v1: estado inicial resuelto por `EstadoRepository`, estado del bolsín resuelto por la cadena de cambios, historial unidireccional y sin dependencias del patrón Iterator.
- **Archivos (lógica):**
  - `modelo/Bolsin.java` — constructor con `EstadoRepository` que resuelve `Creado` del ámbito `BOLSON` y crea el primer `CambioEstadoBolsin` (RF-010b); `esEnviado()` con la cadena `buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()` (RF-010d); `obtenerBolsinesEnviado()` filtra con `esEnviado()`; `cambioEstado` unidireccional con `@JoinColumn(name = "bolsin_id")`; se quitan las constantes `ESTADO_*` y `implements IAgregado`/`crearIterador()`.
  - `modelo/Remito.java` — constructor con `EstadoRepository` que resuelve `Creado` del ámbito `REMITO` (RF-010c); se quitan las constantes `ESTADO_*`.
  - `modelo/CambioEstadoBolsin.java` — `sosEnviado()` exige que el cambio sea actual y que su `Estado` sea `Enviado` (D-17); se quita `implements IIterador` y sus cinco operaciones de fachada.
  - `modelo/Estado.java` — recibe las constantes de nombre de ambos ámbitos (`CREADO`, `CERRADO`, `ENVIADO`, `RECIBIDO_EN_CM_DESTINO`, `DE_BAJA`, `EN_BOLSON_SALIENTE`, `EN_BOLSON_ENVIADO`, `RECIBIDO_ACEPTADO`, `RECIBIDO_ACEPTADO_PARCIAL`, `RECIBIDO_RECHAZADO`, `CANCELADO`).
  - `repositorio/CambioEstadoBolsinRepository.java` — consultas JPQL sobre `Bolsin.cambioEstado` (las derivadas `findByBolsinId...` ya no compilan sin el campo `bolsin`).
  - Tests (con lógica): `modelo/DominioFixtures.java` (doble `estadoRepository()`), `modelo/BolsinTest.java`, `modelo/RemitoTest.java`, `modelo/CambioEstadoBolsinTest.java`.
  - Ajustes puntuales (no cuentan para el tope): `test/patrones/IteradorCambiosEstadoTest.java` (quitar las aserciones `instanceof IAgregado`/`IIterador` sobre las entidades) y `test/repositorio/RepositoriosTest.java` (mapeo del historial).
- **Cubre:** RF-010b, RF-010c, RF-010d, RF-010, RF-022b, NRF-005, CL-003; D-14, D-16, D-17. Reemplaza el ajuste de realizaciones de T4 (D-P2 sin efecto).
- **Depende de:** T2, T3, T4
- **Hecho cuando:**
  - crear un `Bolsin` persiste un `CambioEstadoBolsin` con el `Creado` que devuelve el repositorio y falla con error de negocio si el estado no existe; ídem `Remito` con `REMITO`;
  - `esEnviado()` devuelve verdadero solo con el cambio vigente en `Enviado` (y falso con `Creado`, `RecibidoEnCMDestino`, sin cambios y con dos vigentes, CL-003);
  - el historial se guarda y se relee con `@JoinColumn(name = "bolsin_id")` y las consultas del repositorio de cambios funcionan sobre el agregado;
  - `grep` de `patrones` en `modelo`, `gestor`, `servicio` y `api` no devuelve resultados, y los tests de `patrones/` siguen verdes sin aserciones sobre las entidades;
  - `mvn test` pasa con los tests de dominio sin Spring.
- **Puerta de calidad:** `mvn test` en `backend/`.

## T6 — GPS sin Adapter: una sola frontera, los tres formatos y el simulador REST

- [x] **Objetivo:** aislar el GPS detrás de `InterfazGPS` con **una sola** implementación que resuelve el modelo del bolsín internamente (D-15), y exponer el simulador del ERS con su interruptor de fallos.
- **Archivos (lógica):**
  - `servicio/InterfazGPS.java`, `servicio/GpsTrackerClient.java` — único implementador: elige el modelo con la regla P-1, invoca `getBolsinLocation()` / `retrieveTrackingData()` / `fetchCargoPositions()` según corresponda, autentica con la clave y normaliza los tres formatos.
  - `api/SimuladorGpsController.java`.
- **Archivos que no cuentan para el tope:** `api/dto/FalloGpsRequest.java`.
- **Tests:** `src/test/.../servicio/GpsTrackerClientTest.java`, `src/test/.../api/SimuladorGpsControllerTest.java`.
- **Cubre:** RF-014, RF-015, RF-016, RF-017, RF-018 (estados de espera), RF-037, RF-038, RF-039, RF-046, NRF-002; CL-007, CL-008; D-4, D-15, P-1, P-2.
- **Depende de:** T3, T5
- **Hecho cuando:** los tres endpoints del simulador devuelven JSON, texto con comas y matriz respectivamente; una clave inválida da 401; el interruptor `UN_BOLSIN` deja sin respuesta solo a ese bolsín y `TODOS` a todos; `GpsTrackerClient` descarta latitud 200 y datos incompletos, corta por tiempo de espera y **no existe ninguna clase por modelo ni selector de adaptadores**; el reintento pide solo los números indicados.
- **Puerta de calidad:** `mvn test` en `backend/`.

## T7 — Servicios de correo y mapa, hashing y gestores

- **Estado actual (2026-11-16):** hecha. La suite completa tiene 181 tests verdes. Se corrigió el stubbing anidado de `catalogo` construyendo los bolsines antes del `when`, el mensaje de éxito ahora usa el código de la CM y el test de contraseña usa una clave que no colisiona con la CM.
- [x] **Objetivo:** implementar la delegación en el CU 31 con una única implementación, los parámetros del mapa, el hashing de contraseñas y los dos gestores con recorrido directo.
- **Archivos (lógica):**
  - `servicio/InterfazCUNotificarUbicacionBolsin.java`, `servicio/CorreoUbicacionBolsin.java`, `servicio/InterfazGoogleMaps.java`, `servicio/OpenStreetMapService.java`, `servicio/PasswordHasher.java`
  - `gestor/GestorSesion.java`, `gestor/GestorConsultarSeguimientoBolsines.java` (recorrido y filtro directos, RF-022b; verificación con `esEnviado()` antes de notificar)
- **Tests:** `src/test/.../gestor/GestorSesionTest.java`, `GestorConsultarSeguimientoBolsinesTest.java`, `src/test/.../servicio/CorreoUbicacionBolsinTest.java`.
- **Cubre:** RF-001 a RF-013, RF-019 a RF-036, RF-040, RF-041, RF-042, RF-043; CL-001, CL-002, CL-004, CL-005, CL-010, CL-014, CL-015; NRF-005, NRF-009, NRF-010; D-3, D-7, D-8, D-14, D-17.
- **Depende de:** T5, T6
- **Hecho cuando:** el test de gestor valida login válido e inválido, rol ED y EB sin CM, exclusión por CM, recorrido con y sin filtros (precinto normalizado, CM destino y Y lógico), A1, A2, A3 parcial y total, reintento, GCM sin correo, fallo de correo con reintento, bolsín que dejó de estar `Enviado` (CL-004) y que ningún estado de bolsín o remito cambia tras operar el CU; el mensaje de correo incluye número de bolsín, última actualización, coordenadas y la documentación por tipo y número; no hay separación servicio/notificador ni clases de `patrones` involucradas.
- **Puerta de calidad:** `mvn test` en `backend/`.

## T8 — API REST, DTOs, semilla idempotente, aceptación y rendimiento

- **Estado actual (2026-11-16):** hecha. 211 tests verdes. La API publica los DTOs del plan, la semilla es idempotente por clave natural y los tests de aceptación cubren A1 a A5, los criterios 1 a 8 y 10 y el rendimiento con 100 bolsines.
- [x] **Objetivo:** publicar los contratos del plan, cargar los datos de demostración por clave natural y demostrar el CU de punta a punta.
- **Archivos (lógica):** `api/SesionController.java`, `api/SeguimientoController.java`, `api/ManejadorErroresRest.java`, `config/BootstrapData.java`.
- **Archivos que no cuentan para el tope:** `api/dto/` con `LoginRequest`, `SesionResponse`, `ComisionMedicaDto`, `BolsinEnTransitoDto`, `BolsinesResponse`, `FiltrosDto`, `UbicacionesRequest`, `UbicacionDto`, `SinUbicacionDto`, `MapaDto`, `UbicacionesResponse`, `NotificacionRequest`, `NotificacionResponse`, `ErrorResponse` (más `FalloGpsRequest` de T6).
- **Tests:** `src/test/.../api/SesionControllerTest.java`, `SeguimientoControllerTest.java` (MockMvc, incluidos los métodos de aceptación A1 a A5 y criterios 1 a 8 y 10), `src/test/.../config/BootstrapDataTest.java`, `src/test/.../aceptacion/RendimientoConsultaTest.java`.
- **Cubre:** RF-001 a RF-046, NRF-001, NRF-006, NRF-008, NRF-009, NRF-010; CL-001, CL-002, CL-004, CL-006, CL-010, CL-012, CL-015; criterios 1 a 8, 10 y 12; D-16 (los constructores resuelven `Creado` en la semilla).
- **Depende de:** T7
- **Hecho cuando:** cada endpoint devuelve el código y el cuerpo definidos en `plan.md` §4; una sesión inválida da 401 con `SESION_INVALIDA`; el rol ED da 403 `SIN_PERMISO`; el precinto no numérico da 400 `PRECINTO_INVALIDO`; ningún DTO expone entidades ni contraseñas; dos ejecuciones del cargador no duplican ninguna entidad y existen las 4 CM, 3 roles, 5 usuarios, 6 bolsines, 6 remitos, 8 documentaciones y los cambios de estado; el test de aceptación obtiene 1001 a 1004 y excluye 1005 y 1006; el test de rendimiento pasa con 100 bolsines; el interruptor de fallos queda en `NINGUNO`.
- **Puerta de calidad:** `mvn test` en `backend/`.

## T9 — Frontend: cliente API, sesión y pantalla de login

- **Estado actual (2026-11-16):** hecha. Cliente Axios con `X-Sesion-Id` solo en memoria, módulos de sesión y seguimiento, login responsive y cierre de sesión. `npm run build` y la verificación en navegador (375 px, sin errores de consola) pasan.
- [x] **Objetivo:** conectar el frontend con la API y resolver el acceso al CU.
- **Archivos:** `frontend/src/api/cliente.js`, `frontend/src/api/sesion.js`, `frontend/src/api/seguimiento.js`, `frontend/src/paginas/PantallaInicioSesion.jsx`, `frontend/src/App.jsx`.
- **Cubre:** RF-001 a RF-005, RF-047; CL-002, CL-012, CL-013; NRF-009.
- **Depende de:** T8
- **Hecho cuando:** con `eb`/`CMC` se entra a la pantalla de seguimiento y con credenciales inválidas se ve el mensaje genérico; recargar la página pierde la sesión y vuelve al login; cerrar sesión limpia el identificador; no hay datos de sesión en `localStorage`, `sessionStorage` ni cookies.
- **Puerta de calidad:** `npm run build` en `frontend/` + verificación manual en Chrome DevTools (consola sin errores).

## T10 — Frontend: mapa, filtros, selección, notificación y flujos alternativos

- **Estado actual (2026-11-16):** hecha. Pantalla completa con mapa Leaflet/OSM, filtros combinables, selección desde mapa y listado, confirmación y notificación, A1 a A5 y reintento de GPS. `npm run build`, 211 tests backend y verificación en navegador (escritorio y 375 px, consola sin errores) pasan.
- [x] **Objetivo:** completar la pantalla de seguimiento con todos los estados y demostrar A1 a A5.
- **Archivos:** `frontend/src/paginas/PantallaSeguimientoBolsines.jsx`, `componentes/EncabezadoCM.jsx`, `FiltrosBolsines.jsx`, `IndicadorFiltros.jsx`, `MapaBolsines.jsx`, `ListaBolsines.jsx`, `PanelBolsinSeleccionado.jsx`, `DialogoConfirmacionCorreo.jsx`, `AvisoEstado.jsx` (+ ajuste de `App.jsx`).
- **Cubre:** RF-006 a RF-043, RF-047 a RF-050; A1 a A5; CL-004 a CL-015; NRF-002, NRF-003, NRF-004; criterios 2 a 9.
- **Depende de:** T8, T9
- **Hecho cuando:** se ve la CM y un marcador por bolsín con ubicación; filtros y contador funcionan y se combinan; la selección habilita la confirmación solo con coordenadas; el diálogo produce el correo y el aviso de éxito; A1, A2, A3 (parcial y total con reintento) y A5 se demuestran sin perder datos; la pantalla es usable a 375 px y la consola no muestra errores.
- **Puerta de calidad:** `npm run build` en `frontend/` + `mvn test` en `backend/` + verificación manual con Chrome DevTools (escritorio y móvil).

## T11 — Documental: patrones diferidos y dependencias nuevas

- **Estado actual (2026-11-16):** hecha. ADR-005 marcado como implementación diferida, ADR-003 con la implementación única de GPS, arquitectura con D-16/D-17 y patrones sin uso, e índice de ADR actualizado.
- [x] **Objetivo:** dejar registrado que los patrones quedan para la fase 2 y que el modelo depende del repositorio de estados.
- **Archivos:**
  - `docs/decisions/005-patron-gof-iterator.md` (pasar a "Accepted — implementación diferida a la fase 2")
  - `docs/decisions/003-integraciones-externas.md` (nota de que la v1 usa una única implementación de `InterfazGPS`, sin adaptador por modelo)
  - `docs/architecture.md` (dependencia `modelo` → `repositorio` por D-16 con su mitigación, resolución del estado por cadena por D-17 y `patrones/` sin uso en la v1)
  - `MEMORY.md` (estado de las tareas y decisiones D-14 a D-17)
- **Cubre:** D-14, D-15, D-16, D-17 y las consecuencias documentales 1, 2, 3 y 4 de la spec. Sin RF.
- **Depende de:** T5, T10
- **Hecho cuando:** el ADR-005 dice explícitamente que la implementación está diferida, `docs/architecture.md` registra la dependencia `modelo → repositorio` con la mitigación en tests y la cadena de estados, y no queda ningún documento que declare Iterator o Adapter como parte de la v1.
- **Puerta de calidad:** revisión cruzada contra la spec y `plan.md` §11 (no hay código: no aplica `mvn test`).

---

## Trazabilidad RF → tarea(s)

| RF | Tarea(s) |
| --- | --- |
| RF-001, RF-002, RF-003, RF-004, RF-005 | T2, T7, T8, T9 |
| RF-006, RF-007, RF-008, RF-009 | T2, T7, T8, T10 |
| RF-010, RF-011, RF-012, RF-013 | T2, T3, T5, T7, T8, T10 |
| RF-010b, RF-010c | T5, T8 |
| RF-010d | T5, T7, T8 |
| RF-014, RF-015, RF-016, RF-017, RF-018 | T6, T7, T8, T10 |
| RF-019, RF-020, RF-021 | T6, T7, T8, T10 |
| RF-022 (**diferido a fase 2 – D-14**) | T4 (código conservado) |
| RF-022b | T5, T7, T8, T10 |
| RF-023, RF-024, RF-025, RF-026, RF-027 | T3, T7, T8, T10 |
| RF-028, RF-029, RF-030 | T2, T7, T8, T10 |
| RF-031, RF-031b, RF-032 | T7, T8, T10 |
| RF-033, RF-034 | T7, T8, T10 |
| RF-035, RF-036 | T7, T8, T10 |
| RF-037, RF-038, RF-039 | T6, T7, T8, T10 |
| RF-040, RF-041 | T7, T8, T10 |
| RF-042, RF-043 | T5, T7, T8, T10 |
| RF-044, RF-045, RF-046 | T8 |
| RF-047, RF-048, RF-049, RF-050 | T2, T3, T9, T10 |

## Trazabilidad NRF y casos límite

| Requisito | Tarea(s) |
| --- | --- |
| NRF-001 | T8 (test de rendimiento con 100 bolsines) |
| NRF-002 | T6, T7, T10 |
| NRF-003, NRF-004 | T10 |
| NRF-005 | T2, T3, T5, T7 |
| NRF-006 | T2, T3, T7, T8, T9 |
| NRF-007 | Todas las tareas de código (`mvn test` / `npm run build`); T5 mantiene los tests de dominio sin Spring |
| NRF-008 | T3, T8 |
| NRF-009 | T2, T7, T8, T9 |
| NRF-010 | T7, T8 |
| CL-001, CL-002 | T2, T7, T8, T9 |
| CL-003 | T5, T7, T8 |
| CL-005, CL-006, CL-009 | T7, T8, T10 |
| CL-004, CL-007, CL-008, CL-010 | T6, T7, T8, T10 |
| CL-011, CL-013 | T9, T10 |
| CL-012, CL-014, CL-015 | T7, T8, T9, T10 |
