# ADR-007 — Patrón Adapter para el GPS Tracker contra la API de la cátedra

- **Estado:** Accepted
- **Fecha:** 2026-11-17
- **Decisores:** equipo de desarrollo (G13)
- **Reemplaza a:** ADR-005 en lo que respecta a patrones; ADR-003 en lo que respecta al simulador de GPS

## Contexto

La 2da entrega del PPAI exige implementar el patrón GoF acordado con el tutor y consumir la **API de GPS provista por la cátedra** (`LiberaeMentis/dsi-api-bolsines`). La v1 no usaba patrones (ADR-005): una sola clase, `GpsTrackerClient`, elegía el modelo de GPS por el número de bolsín y llamaba a un simulador REST propio (ADR-003). El grupo diseñó el CU 36 con **Adapter** para los tres modelos de GPS Tracker del ERS, y el código tenía que coincidir con esos diagramas.

La API de la cátedra expone tres operaciones con tres formatos distintos, una clave por modelo en el encabezado `X-API-Key`, y corre en el puerto 8080.

## Opciones consideradas

1. **Adapter con un adaptador por modelo (elegida).** `IAdaptadorGPS` (*Target*) con `obtenerDatosLocalizacion(nroBolsines)`, `solicitarDatosUbicacionBolsin(nroBolsines)` y `adaptarDatosUbicacion()`; desde D-32 recibe los números de bolsín (`int[]`) y no la entidad. `AdaptadorXTR4500L`, `AdaptadorNavTrackQX7A` y `AdaptadorGeoPulseMTR900` (*Adapter*) traducen cada formato a filas `[numero, latitud, longitud, fechaHora]`. El gestor es el *Client* y la API de la cátedra, el *Adaptee*. Coincide con el diseño del grupo.
2. **Mantener la frontera única de la v1.** Es más simple, pero no demuestra el patrón exigido.
3. **Iterator (diferido en ADR-005).** No forma parte del diseño del grupo. Mantener su código sin uso confundiría en la defensa.
4. **Conservar el simulador propio para forzar fallos.** Duplica una integración que la consigna reemplaza por la API de la cátedra.

## Decisión

- **Patrón:** Adapter, con los nombres, atributos y operaciones del diseño (spec 001, Anexos A.2 y A.5.1).
  - El gestor crea el adaptador con `new` en `crearAdaptadorGPS()` y le envía **toda la colección en una sola llamada**. Ese método es el único lugar del código que conoce los adaptadores concretos.
  - El recorrido por bolsín vive en el adaptador.
  - Un bolsín que falla (401, 404, tiempo agotado o datos inválidos) no genera fila. El gestor deduce los que quedaron sin ubicación comparando los números enviados con las filas devueltas.
- **Adaptadores de uso único:** se crea uno nuevo en cada consulta, incluido el reintento, para no compartir estado entre consultas.
- **Infraestructura HTTP:** ~~los adaptadores reciben `ClienteApiGps` como último parámetro del constructor~~. Reemplazado en la revisión 3 (ver abajo).
- **Modelo de GPS por configuración:** `app.gps.modelo` admite `XTR_4500L`, `NAVTRACK_QX_7A` o `GEOPULSE_MTR_900`, y hay una clave por modelo en `backend/.env`. Un modelo inválido o una clave faltante se informa como error de configuración, sin perder el listado.
- **API de la cátedra en lugar del simulador:** se eliminan el simulador propio, su interruptor de fallos, `InterfazGPS`, `GpsTrackerClient` y la regla que elegía el modelo por número de bolsín. El backend pasa al **puerto 8081**.
- **Iterator eliminado:** se borran `IIterador`, `IAgregado`, `IteradorBolsines`, `IteradorCambiosEstado` y sus tests. `patrones/` contiene solo el Adapter y su validador.
- **Semilla:** se alinea con la API: las 11 CM y los bolsines 101 a 110, más 111 y 112 (que la API no conoce) y 113 Cerrado.

## Consecuencias

- **Se gana:** el patrón se demuestra en ejecución contra el servicio real de la cátedra. Cada formato queda aislado en su adaptador y el gestor depende solo de la interfaz.
- **Se pierde:** ya no se puede forzar un fallo de un bolsín sin tocar datos. A3 parcial se demuestra con bolsines que la API no conoce (111 y 112) y A3 total deteniendo la API.
- **Se pierde:** la causa del fallo no llega al usuario, porque las filas no la traen. La API informa `SIN_RESPUESTA` y la causa queda en el registro de la aplicación, sin la clave.
- **Queda restringido:**
  - Los números de bolsín y los códigos de CM de la semilla deben coincidir con los de la API.
  - Pasar de la semilla anterior exige borrar `backend/data/` una vez.

## Validación / seguimiento

- `grep` de `IAdaptadorGPS` en `gestor` encuentra el uso, y `new Adaptador` aparece solo en `crearAdaptadorGPS()`.
- Tests sin Spring:
  - uno por adaptador: formato correcto, dato inválido, tiempo agotado, 404 y 401;
  - uno del gestor con un adaptador simulado: una sola llamada, reintento con un adaptador nuevo y error de configuración.
- Los tests de API y de rendimiento simulan solo `ClienteApiGps` (registrado con `ClienteApiGps.usar()`) y ejercitan los adaptadores y servicios reales.
- Con la API de la cátedra levantada, los tres valores de `app.gps.modelo` devuelven el bolsín 101 con la misma ubicación.
- Pendiente de confirmar con el tutor:
  - que Adapter sea el patrón acordado;
  - que `adaptarDatosUbicacion()` no reciba parámetros;
  - que el modelo se elija por configuración.

## Actualización — revisión 3 de la spec 001 (2026-11-18)

Para que el código coincida con los diagramas de la 2da entrega (D-23 a D-29):

- **Servicios por modelo:** `ServicioModeloXTR4500L.getBolsinLocation()`, `ServicioModeloNavTrackQX7A.retrieveTrackingData()` y `ServicioModeloGeoPulseMTR900.fetchCargoPositions()` en `servicio/`, con los nombres de los endpoints de la ERS y las firmas del diagrama. Cada adaptador crea y conserva el suyo (agregación) y los servicios obtienen el cliente HTTP con `ClienteApiGps.actual()`, que el bean registra al construirse.
- **Constructores del diagrama:** `AdaptadorXTR4500L(apiKey, codigoCMOrigen)`, `AdaptadorNavTrackQX7A(apiKey)` y `AdaptadorGeoPulseMTR900(apiKey)`. NavTrack pide el código de CM destino a cada bolsín durante el recorrido; los tres guardan `nroBolsines`.
- **Client:** `solicitarDatosLocalizacion(): void` anida `crearAdaptadorGPS(): void`, que guarda el adaptador en el atributo `adaptadorGPS`.
- **Boundary:** el controller es `InterfazConsultarSeguimientoBolsines` y conserva un gestor por sesión (convención de la cátedra).
- **Alternativas descartadas:** pasar el servicio por constructor (cambia la firma del diagrama) y servicios con operaciones estáticas (el diagrama dibuja el servicio como objeto).

