# Tareas 001 — Consultar seguimiento de bolsines (CU 36)

Spec: `specs/001-seguimiento-bolsines/spec.md` (aprobada, cambio de alcance aprobado) · Plan: `specs/001-seguimiento-bolsines/plan.md`
Estado: T1 a T11 implementadas; v1 cerrada (211 tests backend; build y flujos de UI verificados).
Revisión 2 (Adapter + API de la cátedra): T12 a T17 aprobadas y hechas.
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
- **Archivos:** `frontend/src/paginas/PantallaSeguimientoBolsines.jsx`, `componentes/EncabezadoCM.jsx`, `FiltrosBolsines.jsx`, `IndicadorFiltros.jsx`, `MapaBolsines.jsx`, `ListaBolsines.jsx`, `DialogoConfirmacionCorreo.jsx`, `AvisoEstado.jsx` (+ ajuste de `App.jsx`).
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

# Revisión 2 — Adapter del GPS Tracker y API de la cátedra (T12 a T17)

Spec: revisión 2 aprobada (D-18 a D-22) · Plan: `plan.md` §13. Mismo orden estricto: una tarea por sesión, ninguna se cierra con tests en rojo y cada una actualiza `MEMORY.md` en 2-3 líneas. Mientras no se cierre T16, el código viejo del GPS convive sin uso con el nuevo, para que `mvn test` siga en verde en cada paso.

## T12 — Puerto 8081 y configuración del GPS

- **Estado actual (2026-11-17):** hecha. `GpsProperties` con modelo tolerante a valores inválidos y una clave por modelo, backend en 8081, proxy y documentación; 218 tests verdes y `npm run build` sin errores. La API de la cátedra respondió los tres formatos, 401 con clave de otro modelo y 404 con bolsín inexistente o CM que no coincide. GeoPulse también envía la fecha sin segundos (CL-018 corregido).
- [x] **Objetivo:** liberar el puerto 8080 para la API de la cátedra y dejar la configuración de los tres modelos.
- **Archivos (lógica):** `config/GpsProperties.java` (con el enum `ModeloGps`).
- **Archivos que no cuentan para el tope:** `resources/application.properties` (puerto `${PORT:8081}`, `app.gps.url-base`, `app.gps.modelo`, las tres claves sin valor por defecto; `app.gps.api-key` se conserva hasta T16), `.env.example`, `frontend/vite.config.js` (proxy a 8081), `manifest.md`, `README.md`, `backend/README.md` (cómo clonar y levantar `LiberaeMentis/dsi-api-bolsines`).
- **Tests:** `config/GpsPropertiesTest.java` (enlaza los valores; un modelo inválido falla de forma controlada).
- **Cubre:** RF-016b (configuración), NRF-006; D-19, D-22; CL-020.
- **Depende de:** T11
- **Hecho cuando:** el backend arranca en 8081 y el frontend llega a él por el proxy; con la API de la cátedra levantada en 8080, `curl` con la clave de cada modelo devuelve el bolsín 101 en los tres formatos; ninguna clave queda escrita en `application.properties` ni en el código.
- **Puerta de calidad:** `mvn test` + `npm run build` + `curl` manual a la API de la cátedra.

## T13 — Interfaz `IAdaptadorGPS`, los tres adaptadores y el cliente HTTP

- **Estado actual (2026-11-17):** hecha. `IAdaptadorGPS`, los tres adaptadores con los nombres y atributos del diseño, `ValidadorUbicacion`, `ClienteApiGps` (clave en `X-API-Key`, errores sin la clave) y los códigos de CM en `Bolsin`; 256 tests verdes. Desviación P-15 registrada en la convención de nombres de la spec. Todavía sin uso desde el gestor.
- [x] **Objetivo:** implementar el *Target* y los tres *Adapter* con los nombres exactos del diseño, todavía sin uso desde el gestor.
- **Archivos (lógica):** `patrones/IAdaptadorGPS.java`, `patrones/AdaptadorXTR4500L.java`, `patrones/AdaptadorNavTrackQX7A.java`, `patrones/AdaptadorGeoPulseMTR900.java`, `patrones/ValidadorUbicacion.java`, `servicio/ClienteApiGps.java`, `modelo/Bolsin.java` (agrega `obtenerCodigoCMOrigen()` y `obtenerCodigoCMDestino()`).
- **Tests:** `patrones/AdaptadorXTR4500LTest`, `AdaptadorNavTrackQX7ATest`, `AdaptadorGeoPulseMTR900Test`, `ValidadorUbicacionTest`, `servicio/ClienteApiGpsTest`, y casos nuevos en `modelo/BolsinTest`.
- **Cubre:** RF-014b, RF-014c, RF-015, RF-016, RF-017; NRF-006; CL-007, CL-008, CL-016 a CL-019, CL-021; D-18.
- **Depende de:** T12
- **Hecho cuando:** cada adaptador, con un `ClienteApiGps` simulado, devuelve filas `[numero, latitud, longitud, fechaHora]` con la misma forma; omite el bolsín con latitud 200, dato faltante, número distinto, tiempo agotado, 404 o 401 y sigue con el siguiente; NavTrack acepta la fecha sin segundos; `ClienteApiGps` envía `X-API-Key` y no registra la clave; los atributos y operaciones coinciden con el Anexo A.5.1 de la spec, y la desviación del constructor (P-15) queda anotada en la convención de nombres de la spec.
- **Puerta de calidad:** `mvn test`.

## T14 — Gestor como *Client* del Adapter

- **Estado actual (2026-11-17):** hecha. El gestor crea el adaptador en `crearAdaptadorGPS()` (único `new` de adaptadores), hace una sola llamada con todos los bolsines y deduce los "sin ubicación" por diferencia; reintento y notificación con adaptador nuevo; error de configuración (RF-016b). 262 tests verdes. Los tests de gestor usan un adaptador simulado; los de Spring simulan `ClienteApiGps` y corren los adaptadores reales (variante de P-16). Verificado contra la API de la cátedra: el XTR-4500L recibe 404 para 1001 y 1002 (semilla vieja) y el log no muestra la clave.
- [x] **Objetivo:** que el gestor cree el adaptador del modelo configurado y obtenga las ubicaciones con una sola llamada.
- **Archivos (lógica):** `gestor/GestorConsultarSeguimientoBolsines.java` (`crearAdaptadorGPS()`, `solicitarDatosLocalizacion(bolsines)`, armado desde las filas, reintento y notificación con adaptador nuevo, error de configuración).
- **Tests (ajuste a adaptador simulado):** `gestor/GestorConsultarSeguimientoBolsinesTest.java`, `api/SeguimientoControllerTest.java`, `aceptacion/RendimientoConsultaTest.java`.
- **Cubre:** RF-014, RF-014c, RF-016b, RF-017, RF-037, RF-038, RF-039; NRF-001, NRF-002; CL-020; criterio 13; D-18, D-22.
- **Depende de:** T13
- **Hecho cuando:** el test de gestor verifica una sola llamada a `obtenerDatosLocalizacion` con todos los bolsines, que los "sin ubicación" salen de la diferencia de números, A3 parcial y total, el reintento con un adaptador nuevo, que cada valor de `ModeloGps` crea su adaptador y que un modelo o una clave faltante da el mensaje de configuración sin perder el listado; `grep` de `IAdaptadorGPS` en `gestor` encuentra el uso y los adaptadores concretos solo aparecen en `crearAdaptadorGPS()`; el gestor ya no usa `InterfazGPS`; la API REST conserva rutas y DTOs (P-19).
- **Puerta de calidad:** `mvn test`.

## T15 — Semilla alineada con la API de la cátedra

- **Estado actual (2026-11-17):** hecha. Semilla con las 11 CM de la API, 19 usuarios (EB por CM origen, GCM por CM destino, `eb.cm-juj-01` y `ed.cm-cba-01`) y bolsines 101 a 113; tests de semilla, aceptación y rendimiento ajustados; 265 tests verdes. Tras borrar `backend/data/`, contra la API de la cátedra: 101 en el mapa, 111 y 112 sin ubicación, A1 con `eb.cm-juj-01`, 102 ubicado para `eb.cm-ros-02` y correo de 101 al GCM de `CM-ROS-02`.
- [x] **Objetivo:** reemplazar la semilla de la revisión 1 por la de la spec (D-21).
- **Archivos (lógica):** `config/BootstrapData.java`.
- **Tests (ajuste a la semilla nueva):** `config/BootstrapDataTest.java`, `api/SeguimientoControllerTest.java` (aceptación con 101, 111, 112 y 113), `api/SesionControllerTest.java`, `gestor/GestorSesionTest.java` si usa credenciales de semilla.
- **Archivos que no cuentan para el tope:** `README.md` (migración de RF-045b: borrar `backend/data/` una vez).
- **Cubre:** RF-044, RF-045, RF-045b, RF-046; NRF-008; criterios 1, 2, 5 y 8; D-21.
- **Depende de:** T14
- **Hecho cuando:** existen las 11 CM con los códigos de la API, los EB, GCM, ED y el EB de A1 de la tabla, los bolsines 101 a 110 `Enviado` con el mismo origen y destino que la API, 111 y 112 `Enviado` y 113 `Cerrado`; dos ejecuciones no duplican nada; con `eb.cm-cba-01` la consulta devuelve 101, 111 y 112, y con `eb.cm-juj-01` da A1; tras borrar `backend/data/` y arrancar con la API de la cátedra, el 101 aparece en el mapa y 111 y 112 quedan sin ubicación.
- **Puerta de calidad:** `mvn test` + verificación manual con la API de la cátedra.

## T16 — Limpieza: simulador, frontera única e Iterator

- **Estado actual (2026-11-17):** hecha. `Ubicacion` pasó a `InterfazGoogleMaps.Ubicacion` y el enum `Motivo` se eliminó (`SinUbicacionResumen` solo lleva el número; la API informa `SIN_RESPUESTA`, P-19). Se borraron `InterfazGPS`, `GpsTrackerClient`, el simulador, `FalloGpsRequest`, el Iterator, sus tests y `app.gps.api-key`. `grep` sin resultados, 222 tests verdes y `npm run build` sin errores. Observación resuelta a pedido del usuario (NRF-009): una ruta inexistente respondía 500 (`ERROR_INTERNO`); ahora da 404 `RECURSO_NO_ENCONTRADO` y un método no soportado 405 `METODO_NO_PERMITIDO`, con tests (224 verdes).
- [x] **Objetivo:** eliminar el código que la revisión 2 deja sin efecto.
- **Archivos (mover antes de eliminar):** los tipos `InterfazGPS.Ubicacion` e `InterfazGPS.Motivo`, que siguen usando el gestor, `InterfazGoogleMaps`, `OpenStreetMapService`, `SeguimientoController` y sus tests (detectado en T14).
- **Archivos (eliminar):** `servicio/InterfazGPS.java`, `servicio/GpsTrackerClient.java`, `api/SimuladorGpsController.java`, `api/dto/FalloGpsRequest.java`, `patrones/IIterador.java`, `patrones/IAgregado.java`, `patrones/IteradorBolsines.java`, `patrones/IteradorCambiosEstado.java` y sus tests (`GpsTrackerClientTest`, `SimuladorGpsControllerTest`, `IteradorBolsinesTest`, `IteradorCambiosEstadoTest`).
- **Archivos que no cuentan para el tope:** `resources/application.properties` (quitar `app.gps.api-key`), `.env.example` (quitar `GPS_API_KEY`).
- **Cubre:** criterios 10 y 14; D-19, D-20, D-22.
- **Depende de:** T15
- **Hecho cuando:** `grep` de `InterfazGPS`, `GpsTrackerClient`, `simulador`, `IIterador`, `IAgregado` e `Iterador` en `backend/src` no devuelve resultados; `patrones/` contiene solo el Adapter y su validador; `mvn test` sigue en verde.
- **Puerta de calidad:** `mvn test` + `npm run build`.

## T17 — Documentación y verificación de punta a punta

- **Estado actual (2026-11-17):** hecha. ADR-007 creado y en el índice; ADR-003 (parte GPS) y ADR-005 marcados como reemplazados; arquitectura, INDEX, spec y plan actualizados. Contra la API de la cátedra: los tres valores de `app.gps.modelo` devuelven la misma fila del 101; A3 parcial (111 y 112); A3 total con la API detenida y reintento que recupera el 101; A1 con `eb.cm-juj-01`; correo de 101 al GCM de `CM-ROS-02`; ninguna clave en los logs. La vista en navegador (escritorio) la verificó el usuario; queda pendiente la revisión a 375 px con DevTools.
- [x] **Objetivo:** registrar las decisiones de la revisión 2 y demostrar el CU contra la API de la cátedra.
- **Archivos:** `docs/decisions/007-patron-adapter-gps-catedra.md` (nuevo), `docs/decisions/005-patron-gof-iterator.md` y `003-integraciones-externas.md` (marcar como reemplazados en lo que corresponde), `docs/decisions/README.md`, `docs/architecture.md`, `manifest.md`, `MEMORY.md`, `specs/INDEX.md`, estado de `spec.md` y `plan.md`.
- **Cubre:** consecuencias documentales de la revisión 2; criterios 2, 5, 9 y 13 (verificación manual).
- **Depende de:** T16
- **Hecho cuando:** el ADR-007 existe con su alternativa descartada y figura en el índice; ADR-003 y ADR-005 dicen qué parte reemplaza el 007; `docs/architecture.md` y `manifest.md` reflejan el Adapter, el puerto 8081 y la API de la cátedra; con la API levantada se verifican el flujo principal (101 en el mapa y correo), A1, A3 parcial con 111 y 112, A3 total con la API detenida y su reintento, y los tres valores de `app.gps.modelo`, en escritorio y a 375 px sin errores de consola.
- **Puerta de calidad:** `mvn test` + `npm run build` + verificación manual con Chrome DevTools.

## Trazabilidad de la revisión 2

| Requisito | Tarea(s) |
| --- | --- |
| RF-014, RF-014c | T13, T14 |
| RF-014b, RF-015, RF-016 | T13 |
| RF-016b | T12, T14 |
| RF-017 | T13, T14 |
| RF-022 (sin efecto, D-20) | T16 |
| RF-037, RF-038, RF-039 | T14, T17 |
| RF-044, RF-045, RF-045b, RF-046 | T15 |
| NRF-002 | T13, T14, T17 |
| NRF-006 | T12, T13 |
| CL-016 a CL-019, CL-021 | T13 |
| CL-020 | T12, T14 |
| Criterios 13 y 14 | T14, T16, T17 |

---

## Trazabilidad RF → tarea(s) (v1)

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

# Revisión 3 — Consistencia perfecta con la 2da entrega (T18 a T24)

Spec: revisión 3 aprobada (D-23 a D-29) · Plan: `plan.md` §14. Una tarea por sesión, ninguna se cierra con tests en rojo y cada una actualiza `MEMORY.md` en 2-3 líneas.

## T18 — `Bolsin` con los tipos del diagrama

- **Estado actual (2026-11-17):** hecha. `numeroPrecinto: Integer` (nulo hasta cerrar), `peso: float`, sin `obtenerCodigoCMOrigen()` ni `esTuCMOrigen()`; el gestor, el correo y la API siguen mostrando el precinto como texto. `backend/data/` recreada una vez (RF-045c); 224 tests verdes; con el backend real, `eb.cm-cba-01` ve 101, 111 y 112, el filtro `000600111` deja solo 111 y un precinto inexistente da A2.
- [x] **Objetivo:** precinto entero, peso `float` y limpieza de operaciones sin uso.
- **Archivos:** `modelo/Bolsin.java`, `repositorio/BolsinRepository.java`, `config/BootstrapData.java`, `servicio/InterfazCUNotificarUbicacionBolsin.java`, `servicio/CorreoUbicacionBolsin.java` y el gestor y los DTO solo donde dejen de compilar.
- **Tests:** `modelo/BolsinTest`, `config/BootstrapDataTest`.
- **Cubre:** RF-045c; D-28, D-29.
- **Depende de:** T17
- **Hecho cuando:** `Bolsin` tiene `numeroPrecinto: Integer` y `peso: float`, no tiene `obtenerCodigoCMOrigen()` ni `esTuCMOrigen()`; la semilla carga `600101` en adelante; borrando `backend/data/` una vez el backend arranca y la consulta y el filtro por precinto funcionan igual.
- **Puerta de calidad:** `mvn test` + arranque con la base recreada.

## T19 — Servicios por modelo con los nombres de la ERS

- **Estado actual (2026-11-17):** hecha. `ServicioModeloXTR4500L.getBolsinLocation()`, `ServicioModeloNavTrackQX7A.retrieveTrackingData()` y `ServicioModeloGeoPulseMTR900.fetchCargoPositions(): String[][]` en `servicio/`, creados con `new` sin parámetros; usan `ClienteApiGps.actual()`, que el bean registra al construirse (P-22). 232 tests verdes. Todavía sin uso desde los adaptadores (T20).
- [x] **Objetivo:** `ServicioModeloXTR4500L`, `ServicioModeloNavTrackQX7A` y `ServicioModeloGeoPulseMTR900` con la firma del diagrama.
- **Archivos:** los tres servicios en `servicio/`, `servicio/ClienteApiGps.java` (`actual()` y `usar()`).
- **Tests:** `servicio/ServicioModeloXTR4500LTest`, `ServicioModeloNavTrackQX7ATest`, `ServicioModeloGeoPulseMTR900Test`.
- **Cubre:** RF-014b; D-27; P-22.
- **Depende de:** T18
- **Hecho cuando:** cada servicio, con un `ClienteApiGps` simulado, llama a la ruta de su modelo con los parámetros correctos y devuelve la respuesta en el tipo del diagrama (`String` o `String[][]`); un error de la API llega como excepción que el adaptador puede atrapar.
- **Puerta de calidad:** `mvn test`.

## T20 — Adaptadores idénticos al diagrama

- **Estado actual (2026-11-17):** hecha. Constructores `XTR(apiKey, codigoCMOrigen)`, `NavTrack(apiKey)` y `GeoPulse(apiKey)`; atributos `nroBolsines` (los tres), `codigoCMOrigen` (XTR) y `codigoCMDestino: String[]` (NavTrack), llenados en el recorrido; cada adaptador crea y conserva su `ServicioModelo*`. El gestor ya no recibe `ClienteApiGps`; los tests de Spring registran el doble con `ClienteApiGps.usar()`. 235 tests verdes y verificado contra la API de la cátedra con los tres modelos (101 con ubicación, 111 y 112 sin ubicación).
- [x] **Objetivo:** constructores, atributos y mensajes de la tabla A.5.2.
- **Archivos:** los tres adaptadores de `patrones/`.
- **Tests:** `patrones/AdaptadorXTR4500LTest`, `AdaptadorNavTrackQX7ATest`, `AdaptadorGeoPulseMTR900Test`.
- **Cubre:** RF-014b, RF-015, RF-016, RF-017; D-27.
- **Depende de:** T19
- **Hecho cuando:** XTR se crea con `(apiKey, codigoCMOrigen)` y NavTrack y GeoPulse con `(apiKey)`; ninguno recibe `ClienteApiGps`; cada uno usa su servicio; `nroBolsines` (y `codigoCMDestino` en NavTrack) se llenan en el recorrido; los casos de error de T13 siguen pasando.
- **Puerta de calidad:** `mvn test`.

## T21 — Gestor con el orden de mensajes de la dinámica

- **Estado actual (2026-11-17):** hecha. `tomarOpcionConsultarUbicacionBolsines()` y `comprobarEBLogueadoYBuscarSuCM()` sin parámetros (la sesión sale de `SesionDelPedido`); `solicitarDatosLocalizacion(): void` anida `crearAdaptadorGPS(): void`, que guarda el adaptador en `adaptadorGPS`, y luego hace una sola `obtenerDatosLocalizacion(arrayBolsinesEnviados)`; `mapaObject: Object`; `reintentarDatosLocalizacion(numeros)` solo con bolsines ya cargados. Eliminados `gpsConfigurado`, `consultarAdaptador` y `bolsinDeLaCM`. Los puntos de entrada del controller (`consultarBolsines`, `obtenerUbicaciones`, `notificar`, `obtenerComisionesDestino`) quedan sin `sesionId` y son transitorios hasta T22. 239 tests verdes (4 nuevos, uno verifica la traza de mensajes). Corregido además el precinto del test de rendimiento (`"9" + numero`).
- [x] **Objetivo:** `tomarOpcion…()` hace el flujo completo; `solicitarDatosLocalizacion(): void` anida `crearAdaptadorGPS(): void`.
- **Archivos:** `gestor/GestorConsultarSeguimientoBolsines.java`, `config/SesionDelPedido.java`, `config/WebConfig.java`.
- **Tests:** `gestor/GestorConsultarSeguimientoBolsinesTest` (adaptador simulado que registra el orden de las llamadas).
- **Cubre:** RF-014, RF-014d, RF-016b, RF-039; D-24, D-26; P-21.
- **Depende de:** T20
- **Hecho cuando:** el test verifica, en orden, comprobar → obtener bolsines → enviados → `solicitarDatosLocalizacion()` → `crearAdaptadorGPS()` (que guarda `adaptadorGPS`) → una sola `obtenerDatosLocalizacion(arrayBolsinesEnviados)`; `mapaObject` es `Object`; la configuración inválida, el reintento solo con faltantes y los filtros sin recargar pasan; ya no existen `gpsConfigurado`, `consultarAdaptador` ni `bolsinDeLaCM`.
- **Puerta de calidad:** `mvn test`.

## T22 — Boundary y ejecución por sesión

- **Estado actual (2026-11-18):** hecha. `api/InterfazConsultarSeguimientoBolsines` reemplaza a `SeguimientoController`: `POST /seguimiento/consulta` crea el gestor de la sesión y devuelve bolsines, ubicaciones y mapa en una sola respuesta; `GET /bolsines` filtra la colección cargada; `POST /ubicaciones/reintento` reintenta solo los indicados; `POST /notificaciones` confirma y termina la ejecución (si el correo falla, la ejecución sigue). `gestor/EjecucionesConsultarSeguimiento` guarda un gestor por sesión, lo reemplaza al volver a elegir la opción y lo descarta con la sesión cerrada; sin ejecución responde 409 `EJECUCION_NO_INICIADA`. `tomarSeleccionBolsinYFiltros()` devuelve datos, no entidades. Se eliminan `GET /comisiones-destino` y `POST /ubicaciones`. 247 tests verdes. El frontend queda sin actualizar hasta T23.
- [x] **Objetivo:** `InterfazConsultarSeguimientoBolsines` crea el gestor y lo conserva por sesión.
- **Archivos:** `api/InterfazConsultarSeguimientoBolsines.java` (reemplaza a `SeguimientoController`), `gestor/EjecucionesConsultarSeguimiento.java`, `api/dto/*`, `ErrorDeNegocioException`, `ManejadorErroresRest`.
- **Tests:** `gestor/EjecucionesConsultarSeguimientoTest`, `api/InterfazConsultarSeguimientoBolsinesTest`, `aceptacion/RendimientoConsultaTest`.
- **Cubre:** RF-006b, RF-014d; criterio 16; D-24, D-25; P-20, P-24.
- **Depende de:** T21
- **Hecho cuando:** `POST /consulta` devuelve bolsines, ubicaciones y mapa en una sola respuesta; filtrar, reintentar y notificar en pedidos separados no recargan los bolsines; sin ejecución se responde 409; con la sesión cerrada se responde sesión inválida; dos sesiones no se mezclan; tras notificar, la ejecución terminó.
- **Puerta de calidad:** `mvn test`.

## T23 — Frontend con la consulta única

- **Estado actual (2026-11-18):** hecha. `api/seguimiento.js` con `iniciarConsulta()`, `filtrarBolsines()`, `reintentarObtenerUbicaciones()` y `notificar()`; la pantalla carga bolsines, ubicaciones y mapa con un solo `POST /consulta`, filtra con `GET /bolsines` sin volver a consultar el GPS, reintenta solo los bolsines sin ubicación, y ante 409 `EJECUCION_NO_INICIADA` o después de notificar inicia una consulta nueva. `npm run build` sin errores. Verificado con Chrome por CDP contra la API de la cátedra: flujo principal (101 en el mapa, 111 y 112 en A3 parcial), filtro por precinto, A2, reintento `[111,112]`, notificación del 101 y nueva consulta, A3 total con la API detenida y reintento al levantarla, A1 con `eb.cm-juj-01`, vista a 375 px sin desborde y consola sin errores.
- [x] **Objetivo:** la pantalla usa los endpoints de §14.4.
- **Archivos:** `frontend/src/api/*`, `frontend/src/paginas/PantallaSeguimientoBolsines.jsx`.
- **Cubre:** RF-018, RF-019 a RF-041 (sin cambios de comportamiento visibles salvo la carga única); D-26.
- **Depende de:** T22
- **Hecho cuando:** con la API de la cátedra levantada se verifican el flujo principal, filtros, A1, A2, A3 parcial y total con reintento, A5 y la notificación (y la consulta siguiente) en escritorio y a 375 px sin errores de consola.
- **Puerta de calidad:** `npm run build` + Chrome DevTools.

## T24 — Documentación y nueva auditoría

- **Estado actual (2026-11-18):** hecha. Actualizados `docs/architecture.md`, ADR-007 (sección de la revisión 3), `docs/domain.md`, la spec (estado, convención de nombres, anexos A.2 y A.4) y `specs/INDEX.md`. Para que el bucle del adaptador tenga solo los mensajes de la dinámica, la validación de la fila pasó a `adaptarDatosUbicacion()` y se quitó `ValidadorUbicacion.descartarFilaAjena()`. Re-auditoría agregada como sección 7 de `docs/Auditoria-UML-CU36.docx`: consistencia en todo lo modelado, con 3 diferencias justificadas por la convención de la cátedra (R1 retorno de `tomarOpcion…`, R2 creación del servicio no dibujada, R3 dependencias del gestor). 246 tests verdes y los tres modelos verificados contra la API de la cátedra con `POST /consulta`.
- [x] **Objetivo:** documentación al día y auditoría sin diferencias en lo modelado.
- **Archivos:** `spec.md` (convención de nombres y anexos A.1, A.2 y A.4), `docs/architecture.md`, ADR-007, `docs/domain.md`, `specs/INDEX.md`, `MEMORY.md`, `docs/Auditoria-UML-CU36.docx`.
- **Cubre:** criterio 15; D-23.
- **Depende de:** T23
- **Hecho cuando:** la auditoría repetida contra la 2da entrega solo informa las correcciones de diagrama que queden pendientes del grupo; los tres modelos de GPS funcionan contra la API de la cátedra.
- **Puerta de calidad:** `mvn test` + `npm run build` + verificación manual.

## T25 — A4: cancelar la consulta

- **Estado actual (2026-11-18):** hecha. `DELETE /seguimiento/consulta` (`tomarCancelacion()` del boundary) le envía `finCU()` al gestor de la sesión y termina la ejecución con `EjecucionesConsultarSeguimiento.terminar()`; responde 204 también sin ejecución. La pantalla tiene "Cancelar consulta" junto a "Actualizar", muestra el aviso de cancelación y "Volver a consultar". 250 tests verdes, `npm run build` sin errores y verificado en Chrome (escritorio y 375 px, consola sin errores).
- [x] **Objetivo:** el EB puede cancelar la consulta; el gestor recibe `finCU()` y la ejecución termina.
- **Archivos:** `gestor/EjecucionesConsultarSeguimiento.java`, `api/InterfazConsultarSeguimientoBolsines.java`, `frontend/src/api/seguimiento.js`, `frontend/src/paginas/PantallaSeguimientoBolsines.jsx`.
- **Tests:** `api/InterfazConsultarSeguimientoBolsinesTest`, `gestor/EjecucionesConsultarSeguimientoTest`.
- **Cubre:** RF-040, RF-040b; criterio 6; D-30.
- **Depende de:** T24
- **Hecho cuando:** `DELETE /seguimiento/consulta` responde 204, no envía correo ni cambia estados y deja los pasos siguientes en 409; en la pantalla, "Cancelar consulta" muestra el aviso y "Volver a consultar" inicia una consulta nueva, en escritorio y a 375 px sin errores de consola.
- **Puerta de calidad:** `mvn test` + `npm run build` + Chrome.

## T26 — Tramos del análisis con los mensajes de la 1ra entrega

- **Estado actual (2026-11-18):** hecha. Usuario logueado, CM, bolsines de la CM origen, bolsines enviados y GCM destino recorren las entidades con los mensajes del análisis en lugar de consultas filtradas; `Bolsin.esEnviado()` pasa a `obtenerBolsinesEnviado()`. 248 tests verdes (incluye rendimiento).
- [x] **Objetivo:** cumplir la nota de la dinámica de la 2da entrega ("los métodos entre medio siguen igual que el análisis") sin tocar lo modelado en ella.
- **Archivos:** `gestor/GestorConsultarSeguimientoBolsines.java`, `gestor/GestorSesion.java`, `modelo/Bolsin.java`, `modelo/Empleado.java`, `repositorio/BolsinRepository.java`, `config/BootstrapData.java`.
- **Tests:** `gestor/GestorConsultarSeguimientoBolsinesTest`, `modelo/BolsinTest`, `modelo/IdentidadTest`, `config/BootstrapDataTest`, `repositorio/RepositoriosTest`.
- **Cubre:** RF-007, RF-008, RF-010, RF-011, RF-030; criterio 15; D-31.
- **Depende de:** T25
- **Hecho cuando:** el gestor no usa `findByUsuarioNombre`, `findByOrigenCodigo` ni `findFirstByAsignadoACodigoAndRolNombre`; `mvn test` en verde con el test de rendimiento.
- **Puerta de calidad:** `mvn test`.

## T27 — Adaptadores con `nroBolsines: Int[]`

- **Estado actual (2026-11-18):** hecha. `IAdaptadorGPS` y los tres adaptadores reciben `int[]`; el gestor arma los números con `obtenerNroBolsin()` después de `crearAdaptadorGPS()`; el NavTrack recibe los destinos por constructor. Versiones con `Bolsin[]` comentadas. 250 tests verdes y flujo XTR verificado contra la API de la cátedra.
- [x] **Objetivo:** que el adaptador no hable con entidades, como en los diagramas "Copia de" de la 2da entrega.
- **Archivos:** `patrones/IAdaptadorGPS.java`, `patrones/AdaptadorXTR4500L.java`, `patrones/AdaptadorNavTrackQX7A.java`, `patrones/AdaptadorGeoPulseMTR900.java`, `gestor/GestorConsultarSeguimientoBolsines.java`.
- **Tests:** los tres tests de adaptadores, `gestor/AdaptadorGpsSimulado`, `gestor/GestorConsultarSeguimientoBolsinesTest` (orden de la dinámica y NavTrack de punta a punta).
- **Cubre:** RF-014, RF-014b, RF-014d; criterio 15; D-32.
- **Depende de:** T26
- **Puerta de calidad:** `mvn test` + flujo real con la API de la cátedra.

## Trazabilidad de la revisión 3

| Requisito | Tarea(s) |
| --- | --- |
| RF-006b | T21, T22 |
| RF-014, RF-014d | T21, T22 |
| RF-014b | T19, T20 |
| RF-016b, RF-039 | T21 |
| RF-045c | T18 |
| Criterio 15 | T18 a T21, T24 |
| Criterio 16 | T22, T23 |
| RF-040b | T25 |
| D-31 (mensajes del análisis) | T26 |
| D-32 (adaptadores con `Int[]`) | T27 |
