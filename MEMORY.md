# MEMORY.md — Sistema de Bolsines

## Estado actual
- 2026-11-13: proyecto creado (documentación, harness y estructura Spring Boot + React/Vite/MUI).
- 2026-11-15: spec `001-seguimiento-bolsines` (CU 36) **aprobada**; plan y tareas aprobados (T1 a T11).
- **T1 hecha:** ADR-005 (Iterator) y ADR-006 (login mínimo) creados, ADR-004 reemplazado, `docs/architecture.md` sin Observer ni "decisiones abiertas", `specs/INDEX.md` con 001 en `aprobada`.
- **T2 hecha:** modelo de dominio (`modelo/`) con las 12 entidades del diagrama + D-12, máquinas de estados de Bolsín y Remito validadas en la entidad y 68 tests de dominio sin Spring (`mvn test` verde). Las transiciones reciben el `Estado` destino y el `LocalDateTime` del llamador; ninguna entidad lee el reloj.
- **T3 hecha:** 12 repositorios JPA con consultas derivadas en `repositorio/`, `ClockConfig` (único `Clock` en `America/Argentina/Buenos_Aires`) y `WebConfig` (CORS solo para `http://localhost:5173`). 80 tests verdes; los de repositorio y contexto usan H2 en memoria (perfil `test`), sin tocar `backend/data/`.
- **T4 hecha:** Iterator en `patrones/` (`IIterador`, `IAgregado`, `IteradorBolsines`, `IteradorCambiosEstado`), con el filtro por precinto normalizado y CM destino en `comprobarFiltro()` y 22 tests sin Spring. Las realizaciones `Bolsin ⇢ IAgregado` y `CambioEstadoBolsin ⇢ IIterador` se quitaron en T5 (D-14): el patrón queda desenganchado del modelo.
- **T5 hecha:** modelo de la v1: `Bolsin` y `Remito` resuelven el `Creado` de su ámbito con `EstadoRepository` (D-16), `Bolsin.esEnviado()` compone la cadena de cambios (D-17), `cambioEstado` es unidireccional con `@JoinColumn(name = "bolsin_id")`, los nombres de estado viven solo en `Estado` y `CambioEstadoBolsinRepository` usa JPQL sobre el agregado. 109 tests verdes.
- **T6 hecha:** `servicio/InterfazGPS` (+ `Ubicacion`/`SinUbicacion`/`Motivo`) con una sola implementación `GpsTrackerClient` que elige el modelo por número (P-1: 1001/1004/1005 XTR, 1002 NavTrack, 1003 GeoPulse; otro número → `MODELO_DESCONOCIDO`), normaliza los tres formatos, valida rangos y no propaga excepciones; simulador bajo `/simulador/gps` con los tres formatos, 401/404/500 e interruptor `NINGUNO`/`UN_BOLSIN`/`TODOS` en memoria, coordenadas deterministas (P-2) y `Clock`. 131 tests verdes.
- **T7 hecha (2026-11-16):** gestores, servicios de correo/mapa y hashing implementados; 181 tests verdes. Se corrigió el stubbing anidado de `catalogo` (bolsines construidos antes del `when`), el mensaje de éxito usa el código de la CM y el test de contraseña usa una clave que no colisiona con la CM.
- **T8 hecha (2026-11-16):** API REST con DTOs (`/sesiones`, `/seguimiento/*`), errores uniformes, semilla idempotente en `BootstrapData` y tests de aceptación y rendimiento; 211 tests verdes.
- **T9 hecha (2026-11-16):** cliente Axios con `X-Sesion-Id` solo en memoria, normalización de errores y aviso de sesión inválida; login responsive y cierre de sesión en `App`. Build y navegador verificados a 375 px sin errores de consola.
- **T10 hecha (2026-11-16):** pantalla completa con encabezado, filtros combinables, indicador, mapa Leaflet/OSM, listado y popup del marcador con resumen y botón de notificación (se eliminó `PanelBolsinSeleccionado`); filtros con `TODAS` y placeholder numérico. A1 a A5, A3 parcial/total con reintento, notificación y móvil verificados por CDP; consola sin errores.
- **T11 hecha (2026-11-16):** ADR-005 marcado como implementación diferida, ADR-003 y arquitectura alineados con la v1 sin patrones, D-16/D-17 documentadas e índice de ADR actualizado.
- Caso de uso asignado: CU 36 — Consultar seguimiento de bolsines (grupo impar).

## Decisiones
- Backend Spring Boot 3 + JPA + H2 archivo (ADR-001, ADR-002); frontend React + Vite + MUI; mapas Leaflet + OpenStreetMap (ADR-003).
- **v1 sin patrones (D-14, D-15):** la referencia es la vista esencial; Iterator y Adapter quedan para la fase 2 (`patrones/` conservado sin uso, ADR-005 diferido) y GPS usa una única implementación `GpsTrackerClient`. **Estado (D-16, D-17):** los constructores resuelven `Creado` con `EstadoRepository` y `Bolsin` no guarda estado: lo resuelve por la cadena de cambios.
- **Login mínimo (ADR-006, D-7):** entidad `Sesion` persistida, identificador solo en memoria del navegador, sin JWT, sin SSO ni expiración automática; contraseñas con **PBKDF2WithHmacSHA256** del JDK y sal por usuario (D-P1, sin dependencias nuevas).
- **Documentación mínima (D-12):** `Documentacion`, `DetalleRemito` y `TipoDocumento` son entidades de modelo y semilla, sin CU ni pantalla; alimentan el detalle del correo (RF-031b).
- **Máquinas de estados de Bolsín y Remito sin RF** (D-11): se implementan y se prueban en el dominio; el CU solo lee el estado actual.
- Se quitó `grill-me` y la copia duplicada de `find-skills`; la API key de Context7 pasó a variable de entorno.

## Estructura
- `backend/src/main/java/com/utn/bolsines/`: `modelo`, `repositorio`, `gestor`, `api`, `patrones`, `servicio`, `config`.
- `frontend/src/`: `api`, `componentes`, `paginas`, `tema`.
- `docs/`: constitución, arquitectura, dominio, requisitos y ADRs.
- `docs/historial/2026-11-13-inicializacion.md`: qué se hizo y resolvió en el arranque del proyecto.

## Próximos pasos
- No hay tareas pendientes de la v1: T1 a T11 cerradas. La fase 2 (Iterator y Adapter) queda fuera de alcance.
- Una tarea por sesión; ninguna se cierra con tests en rojo.

## Errores a evitar
- Usar `new Date()`/`Instant.now()` sin `Clock` o fechas sin zona: desfase de horas o días.
- Serializar entidades JPA con relaciones lazy (JSON infinito o `LazyInitializationException`): usar DTOs.
- Hardcodear la API key del GPS o las credenciales SMTP: van por entorno.
- Guardar el identificador de sesión en `localStorage`, `sessionStorage` o cookies: debe vivir solo en memoria (RF-003, CL-013).
- Dejar que Spring ProblemDetails capture los errores de validación: el `@RestControllerAdvice` propio necesita `@Order(Ordered.HIGHEST_PRECEDENCE)` para conservar `{codigo,mensaje,detalles}`.
- Permitir transiciones de estado sin validar la máquina de estados.
- Combinar `AUTO_SERVER=TRUE` con `DB_CLOSE_ON_EXIT=FALSE` en la URL de H2: la base no abre y Spring no arranca.
- Crear un ADR sin sumarlo a `docs/decisions/README.md`: el índice queda desactualizado y se pierde la trazabilidad.
- Poner `cambioEstado` y `remitos` en el mismo `@EntityGraph`: `MultipleBagFetchException`. El historial va en el grafo del bolsín y los remitos se cargan con `RemitoRepository`.
- Construir objetos que invocan mocks dentro del argumento de un `thenReturn(...)`: Mockito lo detecta como stubbing anidado y falla; prepará esos objetos antes del `when`.
- En los mensajes de notificación, usar el código de la CM (`CMJ1`), no su nombre.
- Abrir Vite por `127.0.0.1:5173`: el backend solo permite CORS desde `http://localhost:5173` y el login recibe 403; usar `localhost`.
- En verificaciones CDP, comparar textos de MUI sin distinguir mayúsculas: los botones se renderizan en versalitas.
