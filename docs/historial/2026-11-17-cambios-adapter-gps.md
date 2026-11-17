# Cambios propuestos: patrón Adapter para el GPS Tracker (CU 36)

Contexto: el proyecto actual (`DSI-PPAI-Bolsines`) implementa el CU 36 en su v1 **sin patrones** (ADR-005, decisiones D-14 y D-15) y con un simulador de GPS propio. La 2da entrega del PPAI exige implementar el patrón de diseño acordado con el tutor y consumir la **API de GPS provista por la cátedra**. Nuestro grupo (G13, CU 36) usa **Adapter**. Este documento describe qué cambiar para que el código quede consistente con nuestros diagramas.

## 0. Cómo trabajar: el harness SDD del proyecto (leer primero)

Este proyecto se trabaja con un flujo "spec manda" (SDD). Claude Code no carga solo `AGENTS.md` ni los comandos de `.opencode/`, así que hay que leerlos a mano antes de hacer nada: `AGENTS.md`, `docs/constitution.md`, `MEMORY.md`, `manifest.md`, `docs/domain.md`, `specs/001-seguimiento-bolsines/{spec,plan,tasks}.md`, y los playbooks `.opencode/commands/sdd-change.md`, `sdd-plan.md`, `sdd-tasks.md`, `sdd-implement.md` y `sdd-validate.md` (son markdown comunes: se siguen como instrucciones).

La constitución dice que la spec manda y que, si una petición choca con ella, se para y se pregunta. Este cambio **choca** con D-14, D-15, ADR-005 y ADR-003 (v1 sin patrones, una sola implementación de GPS, simulador propio). Por eso el orden es obligatorio y no se escribe código hasta el paso C:

- **A. Spec.** Seguir `sdd-change` sobre `specs/001-seguimiento-bolsines/` usando las secciones 1 a 2 de este documento como el nuevo requisito: GPS contra la API de la cátedra (RF-014 a RF-017 y los de A3 que correspondan) y patrón Adapter. Mostrar las secciones modificadas de `spec.md`, indicar qué cambia en `plan.md` y `tasks.md`, y **esperar la aprobación del usuario**.
- **B. Plan y tareas.** Con la spec aprobada, actualizar `plan.md` y `tasks.md` (nuevas tareas a partir de la T12, tomando como base la sección 3). Mostrar un resumen y esperar la aprobación.
- **C. Implementación.** Una tarea por vez, en orden. Cada una cierra con `mvn -f backend/pom.xml test` en verde (y `npm --prefix frontend run build` si toca la interfaz), y actualiza `MEMORY.md` en 2-3 líneas.
- **D. Validación.** Revisar RF por RF con `sdd-validate`.

Además, en este cambio:
- Registrar las decisiones nuevas en un ADR (que reemplaza a ADR-005 en lo que respecta a patrones y a ADR-003 en lo que respecta al simulador) y sumarlo al índice `docs/decisions/README.md`. Dejar anotado en la spec las decisiones D-14 y D-15 como reemplazadas.
- Si el backend cambia de puerto, actualizar también `manifest.md`, `.env.example` y el proxy `/api` de `frontend/vite.config.js`.
- Se autoriza crear los archivos nuevos que hagan falta (`AGENTS.md` pide preguntar antes).
- Las secciones 1 a 5 son el requisito de entrada y una propuesta de tareas, no un permiso para saltearse la spec.

## 1. Hallazgos (qué no coincide hoy)

1. **El patrón está diferido.** El ADR-005 deja Adapter e Iterator para una "fase 2" y pide que `patrones/` no se use desde `modelo`, `gestor`, `servicio` ni `api`. Hay que revertir eso para Adapter. Iterator no forma parte de nuestro diseño: no conectarlo, y decidir con el equipo si se elimina `patrones/` para no confundir en la defensa.
2. **El GPS no es el de la cátedra.** Hoy `GpsTrackerClient` llama a un simulador propio (`SimuladorGpsController`, ruta `/api/simulador/gps/...`, `apiKey` por query param, una sola clave `GPS_API_KEY`). La consigna pide usar el repo de la cátedra, `LiberaeMentis/dsi-api-bolsines`:
   - `GET /api/xtr-4500l/getBolsinLocation?numeroBolsin={int}&codigoComisionMedicaOrigen={String}` con header `X-API-Key: sk_xtr_9F3a7C21bE6d4A10f2c8e5b7d913`. Responde `{"items":[{"numeroBolsin":101,"latitud":-31.4201,"longitud":-64.1888,"fechaHoraUltimaActualizacion":"2026-03-07T12:30:00"}]}`.
   - `GET /api/navtrack-qx-7a/retrieveTrackingData?numeroBolsin={int}&codigoComisionMedicaDestino={String}` con `X-API-Key: sk_nav_7b61d9e4c3a2485fae10c77d5b2f`. Responde `text/plain`: `101,-31.4201,-64.1888,2026-03-07T12:30` (sin segundos).
   - `GET /api/geopulse-mtr-900/fetchCargoPositions?numeroBolsin={int}` con `X-API-Key: sk_geo_f2d84a1c9e7345b8a6d1c3f0972e`. Responde `[[101,-31.4201,-64.1888,"2026-03-07T12:30:00"]]`.
   - Clave incorrecta (o de otro modelo): 401. Parámetros faltantes o inválidos: 400. Bolsín inexistente: 404. Código de CM que no coincide con el bolsín (origen en XTR, destino en NavTrack): 404. El cuerpo de error es `{"error":"...","mensaje":"...","status":404,"timestamp":"..."}`. Las claves van por configuración, una por modelo.
   - Las fechas llegan como `LocalDateTime` de Java: pueden venir con o sin segundos (`2026-03-07T12:30` o `2026-03-07T12:32:15`), y `LocalDateTime.parse` resuelve ambos formatos.
   - Los datos del mock se pueden cambiar en local (`InMemoryBolsinRepository.init()`), pero conviene no depender de eso: la defensa se hace con la versión de la cátedra.
3. **Puerto en conflicto.** El backend usa `server.port=8080` y el mock de la cátedra también corre en 8080. Mover nuestro backend a otro puerto (ej. 8081) y actualizar CORS, el proxy/URL base del frontend y la documentación.
4. **Datos semilla desalineados.** `BootstrapData` carga bolsines 1001 a 1005 y `GpsTrackerClient` deriva el modelo del número (regla P-1). El mock conoce los bolsines 101 a 110 con códigos de CM `CM-CBA-01`, `CM-ROS-02`, `CM-MDZ-03`, `CM-BA-01`, `CM-TUC-01`, `CM-SLA-01`, `CM-JUJ-01`, `CM-NQN-01`, `CM-MDQ-01`, `CM-LPL-01`, `CM-CBA-02`. Si los números o códigos no coinciden, el mock responde 404.
5. **El gestor itera y consulta bolsín por bolsín.** En `GestorConsultarSeguimientoBolsines` (alrededor de las líneas 355-367 y 562-570) cada bolsín se consulta con `interfazGPS.obtenerDatosLocalizacion(numero, origen, destino)`. Nuestro diseño hace una sola llamada con la colección.

## 2. Diseño objetivo (tiene que coincidir con los diagramas)

Roles: Gestor = Client, `IAdaptadorGPS` = Target, tres adaptadores = Adapter, los servicios REST del mock = Adaptee.

```
«interface» IAdaptadorGPS
  + obtenerDatosLocalizacion(bolsines: Bolsin[]): String[][]
  + solicitarDatosUbicacionBolsin(bolsines: Bolsin[]): void
  + adaptarDatosUbicacion(): void

AdaptadorXTR4500L
  - apiKey: String
  - codigoCM: String            (CM origen del usuario logueado, una sola vez)
  - respuestaServicio: String
  - datosAdaptados: String[][]
  + new(apiKey: String, codigoCM: String)

AdaptadorNavTrackQX7A
  - apiKey: String
  - respuestaServicio: String
  - datosAdaptados: String[][]
  + new(apiKey: String)         (el CM destino se lo pide a cada Bolsin: cambia por bolsín)

AdaptadorGeoPulseMTR900
  - apiKey: String
  - respuestaServicio: String[][]
  - datosAdaptados: String[][]
  + new(apiKey: String)
```

Comportamiento:
- El gestor, en `solicitarDatosLocalizacion()`, crea el adaptador concreto con `new` y le manda `obtenerDatosLocalizacion(bolsines)`. Sale el loop del gestor.
- `obtenerDatosLocalizacion` llama a `solicitarDatosUbicacionBolsin(bolsines)`. Ahí está el loop: por cada bolsín obtiene el número con `bolsin.getNumeroBolsin()`, llama al endpoint de su modelo (guarda la respuesta cruda en `respuestaServicio`) y llama a `adaptarDatosUbicacion()`, que agrega una fila `[numero, latitud, longitud, fechaHora]` a `datosAdaptados`. Al final devuelve `datosAdaptados`.
- El adaptador es de uso único por consulta (se crea con `new` cada vez). No debe ser un bean singleton con estado compartido.
- Si un bolsín falla (404, timeout, datos inválidos, fuera de rango), se omite su fila y se sigue con el siguiente. El gestor detecta los bolsines sin ubicación comparando los números enviados con los de las filas devueltas y mantiene el comportamiento actual de A3 (resultado parcial, sin romper el mapa).
- Conservar la validación defensiva que ya existe en `GpsTrackerClient` (latitud y longitud en rango, datos incompletos, timeout configurable) dentro de cada adaptador, y mapear cada formato a las 4 columnas. Cuidado con los formatos de fecha: NavTrack no trae segundos.
- El tipo `InterfazGPS.ResultadoLocalizacion` (`Ubicacion` / `SinUbicacion`) deja de ser el contrato. El gestor consume filas `String[][]`; si necesita el record `Ubicacion` para el mapa o para `ultimasUbicaciones`, que lo arme él a partir de las filas.

## 3. Tareas (en este orden)

1. **Mock de la cátedra y puerto.** Clonar y levantar `dsi-api-bolsines` (puerto 8080), mover nuestro backend a 8081 y ajustar CORS y el frontend. Probar el mock con `curl` (los ejemplos están en su README).
2. **Datos semilla.** En `BootstrapData`, cargar bolsines 101 a 110 con sus CM origen y destino del mock, y los estados necesarios. Sembrar un Encargado de Bolsines por cada CM origen del mock para poder demostrar varios casos. Sembrar además un bolsín en estado Enviado, desde la CM de un usuario, con un número que el mock no conoce (ej. 111): sirve para el alternativo A3. Debe haber también un usuario sin bolsines enviados para A1.
3. **Interfaz y adaptadores.** Crear `IAdaptadorGPS` y los tres adaptadores (en `servicio` o un paquete nuevo, a definir), con los nombres exactos de arriba. Leer cada API key de propiedades (`app.gps.xtr.api-key`, `app.gps.navtrack.api-key`, `app.gps.geopulse.api-key`) y la URL base de `app.gps.url-base`. Enviar la clave en el header `X-API-Key`. Agregar `Bolsin.obtenerCodigoCMOrigen()` y `Bolsin.obtenerCodigoCMDestino()` si no existen (delegan en `ComisionMedica.getCodigo()`).
4. **Gestor.** Refactorizar `GestorConsultarSeguimientoBolsines` para que cree el adaptador, haga una sola llamada con los bolsines enviados de la CM del usuario y arme el resultado a partir de las filas. La selección del modelo (qué adaptador instanciar) es una propiedad de configuración (`app.gps.modelo`, valores `XTR_4500L`, `NAVTRACK_QX_7A`, `GEOPULSE_MTR_900`). Eliminar la regla P-1.
5. **Limpieza.** Quitar `GpsTrackerClient`, `InterfazGPS`, `SimuladorGpsController` y sus tests (el simulador propio ya no se usa; el mock de la cátedra lo reemplaza). Decidir con el equipo qué hacer con `patrones/` (Iterator).
6. **Tests.** Un test por adaptador con un `RestTemplate` simulado (formato correcto, dato inválido, timeout, 404), un test del gestor con un adaptador simulado, y la aceptación del flujo principal más A1 y A3 contra el mock real si es viable. Todo en `mvn test`.
7. **Documentación.** ADR nuevo que reemplaza la decisión de ADR-005 sobre patrones y la de ADR-003 sobre el simulador (marcar ambos como reemplazados), actualizar `docs/architecture.md`, `manifest.md` y `MEMORY.md`.

## 4. Verificación

- `mvn test` en verde y `npm run build`.
- Con el mock levantado, el flujo principal con un usuario de `CM-CBA-01` muestra el bolsín 101 en el mapa.
- A1: usuario sin bolsines enviados muestra el mensaje correspondiente.
- A3: el bolsín 111 (sin datos en el mock) no aparece en el mapa, el resto sí, y la pantalla informa que no se pudo ubicar.
- Cambiar `app.gps.modelo` a cada uno de los tres valores devuelve filas con el mismo formato.
- `grep` de `IAdaptadorGPS` en `gestor` encuentra el uso; el gestor no conoce ningún adaptador concreto salvo donde hace el `new`.

## 5. Pendiente de confirmar con el tutor (no bloquea el trabajo)

- Que Adapter sea el patrón acordado.
- Que `adaptarDatosUbicacion` y `solicitarDatosUbicacionBolsin` estén en la interfaz y `adaptar` sin parámetros (con el estado en atributos del adaptador).
- Cómo se elige el modelo de GPS (hoy: propiedad de configuración).
- Si el correo del CU 31 puede quedar simulado en log y si el mapa puede ser Leaflet en lugar de Google Maps.

## No tocar

Modelo de dominio y máquinas de estado, sesión e inicio de sesión mínimo, filtros por precinto y CM destino, mapa con Leaflet, notificación por correo y las demás pantallas.
