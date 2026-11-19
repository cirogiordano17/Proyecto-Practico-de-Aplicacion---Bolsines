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
- **T18 a T23 hechas (2026-11-17/18):** `Bolsin` con precinto `Integer` y peso `float` (base recreada, RF-045c); `ServicioModelo*` con nombres de la ERS y `ClienteApiGps.actual()`; adaptadores con los constructores del diagrama; gestor con el orden de la dinámica y sesión por `SesionDelPedido`; boundary `InterfazConsultarSeguimientoBolsines` con un gestor por sesión (`POST /consulta`, `GET /bolsines`, `POST /ubicaciones/reintento`, `POST /notificaciones`); frontend adaptado y verificado por CDP. 247 tests verdes.
- **T24 hecha (2026-11-18): revisión 3 cerrada.** Documentación al día y re-auditoría en la sección 7 del Word: consistente en lo modelado, con 3 diferencias justificadas (R1 a R3). 246 tests verdes.
- **Validación de la spec 001 (2026-11-18):** 62 RF revisados con tests y Chrome. Confirmado por el grupo: Adapter, flujo con XTR-4500L, gestor vivo hasta `finCU()`. **T25 hecha:** A4 con "Cancelar consulta" → `DELETE /seguimiento/consulta` → `finCU()` (RF-040b, D-30); 250 tests verdes. Después (`d37dbf4`): la pantalla muestra la CM del usuario logueado.
- **Hallazgos cerrados (2026-11-18):** nota de RF-045c en el README, favicon SVG inline en `index.html` (sin 404) y criterio 10 reescrito con D-23. Edge/Firefox (NRF-004) descartado por decisión del usuario.
- **T26 hecha (2026-11-18, D-31):** los tramos de antes y después del Adapter siguen los mensajes del análisis (recorren empleados y bolsines con `esTuUsuario`, `obtenerNombreCM`, `obtenerBolsinXCMOrigen`/`esTuNombre`, `obtenerBolsinesEnviado`, `esTuCM`/`sosGCM`) en vez de consultas filtradas; `Bolsin.esEnviado()` eliminado. La selección del bolsín queda en la pantalla como diferencia justificada. 248 tests verdes. Commit `02ec07a`.
- **T27 hecha (2026-11-18, D-32):** diagramas "Copia de" de la 2da entrega: los adaptadores reciben `nroBolsines: int[]` (gestor `obtenerNroBolsin()`), NavTrack recibe los destinos por constructor. Versión `Bolsin[]` comentada y en `f927f57`. 250 tests verdes. El grupo ya corrigió el constructor del NavTrack en el diagrama. Próximo paso: PR contra `chore/harness-sdd`.
- **2026-11-19 (día de entrega):** verificación final ERS CU 36 ↔ diagramas 2da entrega ↔ código: consistente; 250 tests verdes y build OK. Nuevo `docs/flujo-cu36-paso-a-paso.md` (guion de defensa, links `ruta#Lnn` al código: si se mueve código, actualizarlos). **D-33:** sin `consultarGPS()` ni `bolsinesAConsultar`; `solicitarDatosLocalizacion()` siempre consulta `arrayBolsinesEnviados` (igual que la dinámica) y el reintento de A3 y la notificación la reutilizan (RF-039 enmendado: reconsulta todos e informa los indicados). 250 tests verdes; links de los docs remapeados. Además `habilitarPantalla()` en el boundary (self de la dinámica de la 1ra entrega, antes de crear el gestor); 251 tests. Ojo: la dinámica de la 1ra dice `opcionConsultarSeguimientoBolsines()` y la estática `opcionConsultarUbicacionBolsines()` (el código usa la de la estática). El PDF final de la entrega (`DocumentosBase/...Diseño (1).pdf`) ya tiene los diagramas.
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
- En la pantalla, no importar una función de la API con el mismo nombre que un manejador local (`reintentarUbicaciones`): el manejador la tapa y el pedido nunca sale.
- Cortar `mvn spring-boot:run` con TaskStop deja vivo el proceso Java: el puerto queda ocupado. Cerrar el proceso que escucha en el puerto (`Get-NetTCPConnection`).
