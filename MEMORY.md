# MEMORY.md — Sistema de Bolsines

## Estado actual
- 2026-11-13: proyecto creado (documentación, harness y estructura Spring Boot + React/Vite/MUI).
- 2026-11-15: spec `001-seguimiento-bolsines` (CU 36) **aprobada**; plan y tareas aprobados (T1 a T11).
- **v1 cerrada (2026-11-16):** T1 a T11 hechas, 211 tests verdes. Detalle por tarea en `docs/historial/2026-11-17-v1-tareas.md`.
- **2026-11-17: revisión 2 de la spec 001 aprobada** (Adapter del GPS contra la API de la cátedra, D-18 a D-22); plan §13 y tareas T12 a T17 aprobados. Iterator se elimina (D-20) y la semilla pasa a los bolsines 101 a 113 de la API (D-21).
- **T12 hecha (2026-11-17):** backend en 8081 (`PORT`), proxy de Vite a 8081, `config/GpsProperties` (modelo tolerante a valores inválidos, una clave por modelo sin valor por defecto) y `backend/.env.example` con las claves públicas de la cátedra; 218 tests verdes. La API de la cátedra está clonada en `C:\dev\dsi-api-bolsines` y responde los tres formatos.
- **T13 hecha (2026-11-17):** Adapter en `patrones/` (`IAdaptadorGPS` + XTR, NavTrack y GeoPulse), `ValidadorUbicacion`, `servicio/ClienteApiGps` y `Bolsin.obtenerCodigoCMOrigen()/obtenerCodigoCMDestino()`; 256 tests verdes. Aún sin uso desde el gestor.
- **T14 hecha (2026-11-17):** el gestor es el *Client*: `crearAdaptadorGPS()` según `app.gps.modelo`, una sola llamada, sin ubicación por diferencia y error de configuración (RF-016b); 262 tests verdes. Tests de Spring simulan `ClienteApiGps`, no el gestor.
- **T15 hecha (2026-11-17):** semilla de la API de la cátedra (11 CM, bolsines 101 a 113, usuarios `rol.cm-xxx-nn` / código de CM); `backend/data/` recreada una vez (RF-045b); 265 tests verdes y flujo verificado contra la API real.
- **T16 hecha (2026-11-17):** sin `InterfazGPS`, `GpsTrackerClient`, simulador ni Iterator; `Ubicacion` vive en `InterfazGoogleMaps`; `patrones/` solo tiene el Adapter; 222 tests verdes.
- **T17 hecha (2026-11-17):** ADR-007 (Adapter + API de la cátedra; reemplaza ADR-005 y la parte GPS de ADR-003), arquitectura e INDEX actualizados; verificados los tres modelos, A1, A3 parcial/total con reintento y la notificación. Además: rutas inexistentes dan 404 y métodos no admitidos 405.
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
- **2026-11-17: revisión 3 de la spec 001 aprobada** (D-23 a D-29): la 2da entrega (`DocumentosBase/Diagramas/2da entrega/`) es lo que debe ser consistente; la 1ra es base. Boundary = controller con retorno de datos, gestor por sesión, flujo único, `ServicioModelo*` con nombres de la ERS, precinto entero. Plan §14 y tareas T18 a T24 aprobados.
- **T18 hecha (2026-11-17):** `Bolsin` con precinto `Integer` y peso `float`, sin `obtenerCodigoCMOrigen()`/`esTuCMOrigen()`; base recreada una vez (RF-045c); 224 tests verdes. Siguiente: T19 (servicios `ServicioModelo*`).
- **T19 hecha (2026-11-17):** los tres `ServicioModelo*` con los nombres de la ERS en `servicio/`, con `ClienteApiGps.actual()` (P-22); 232 tests verdes. Siguiente: T20 (adaptadores con los constructores del diagrama).
- **T20 hecha (2026-11-17):** adaptadores con los constructores y atributos de la 2da entrega, cada uno con su `ServicioModelo*`; el gestor sin `ClienteApiGps`; 235 tests verdes y los tres modelos verificados contra la API. Siguiente: T21 (gestor con el orden de la dinámica).
- **T21 hecha (2026-11-17):** gestor con el orden de la dinámica (`tomarOpcion…()` → análisis → `solicitarDatosLocalizacion()` ⊃ `crearAdaptadorGPS()` → una `obtenerDatosLocalizacion()`), sesión por `SesionDelPedido`; 239 tests verdes. Siguiente: T22 (boundary y ejecución por sesión).
- **T22 hecha (2026-11-18):** boundary `InterfazConsultarSeguimientoBolsines` (`POST /consulta`, `GET /bolsines`, `POST /ubicaciones/reintento`, `POST /notificaciones`) y `EjecucionesConsultarSeguimiento` (un gestor por sesión, 409 sin ejecución); 247 tests verdes. **El frontend usa todavía los endpoints viejos:** siguiente T23.
- Siguiente: validación RF por RF de la revisión 2 (`sdd-validate`) y revisión a 375 px con DevTools; luego pasar 001 a `implementada`. Confirmar con el tutor las dudas abiertas de la spec (Adapter, firma de `adaptarDatosUbicacion()`, modelo por configuración).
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
- Levantar la API de la cátedra en 8080 con el backend viejo corriendo: el puerto queda ocupado. El backend ahora usa 8081.
- La API de la cátedra devuelve fechas sin segundos también en GeoPulse: parsear con `LocalDateTime.parse`, que acepta ambos formatos.
- Abrir Vite por `127.0.0.1:5173`: el backend solo permite CORS desde `http://localhost:5173` y el login recibe 403; usar `localhost`.
- En verificaciones CDP, comparar textos de MUI sin distinguir mayúsculas: los botones se renderizan en versalitas.
- Cortar `mvn spring-boot:run` con TaskStop deja vivo el proceso Java: el puerto queda ocupado. Cerrar el proceso que escucha en el puerto (`Get-NetTCPConnection`).
