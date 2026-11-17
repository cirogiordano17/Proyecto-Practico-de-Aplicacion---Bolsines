# ADR-003 — Integraciones externas simuladas

- **Estado:** Proposed (pendiente de confirmación del tutor) — la parte de GPS fue reemplazada por el ADR-007 (2026-11-17)
- **Fecha:** 2026-11-13
- **Decisores:** equipo de desarrollo

> **GPS reemplazado por el ADR-007.** El simulador propio, `GpsTrackerClient` e `InterfazGPS` se eliminaron: el GPS se consume desde la API de la cátedra con el patrón Adapter. Las decisiones de mapas y correo de este ADR siguen vigentes.

## Contexto

El ERS exige cuatro integraciones: correo (Microsoft Graph), GPS Tracker, Google Maps y Power BI. Ninguna es viable de contratar para una entrega académica: requieren credenciales, cuentas corporativas o dispositivos físicos. El CU 36 depende de dos de ellas: el GPS y el mapa, y opcionalmente el correo.

## Opciones consideradas

### GPS Tracker

1. **Simulador REST propio (elegida).** Implementa los tres endpoints del ERS y devuelve datos coherentes con los bolsines sembrados.
2. **Servicio externo de geolocalización.** Requiere cuenta y no reproduce los formatos del ERS.
3. **Coordenadas fijas en la base.** No permite probar errores ni actualizaciones.

### Mapas

1. **Leaflet + OpenStreetMap (elegida).** Sin API key, funciona offline con tiles locales y cubre marcadores y popups.
2. **Google Maps.** Es lo que menciona el ERS, pero exige API key, tarjeta y cuotas.
3. **Mapa estático.** No permite seleccionar bolsines ni hacer zoom.

### Correo

1. **Spring Mail con SMTP configurable + adaptador de log (elegida).** En desarrollo el correo se escribe en el log; con credenciales reales se envía por SMTP.
2. **Microsoft Graph.** Es lo que menciona el ERS, pero requiere tenant y permisos de aplicación.
3. **Simulación en memoria.** No deja evidencia del envío.

### Power BI

Fuera de alcance: no hay requisito del CU 36 que lo use.

## Decisión

- **GPS:** simulador REST en el backend con los endpoints `getBolsinLocation`, `retrieveTrackingData` y `fetchCargoPositions`, protegido por una API key de entorno (`GPS_API_KEY`). La v1 usa una única implementación, `GpsTrackerClient`, detrás de `InterfazGPS`: elige el endpoint según el número de bolsín y normaliza los tres formatos. No hay un adaptador por modelo ni un selector de adaptadores (D-15); esa separación queda para la fase 2.
- **Mapas:** Leaflet + OpenStreetMap en el frontend; las coordenadas llegan desde la API.
- **Correo:** interfaz `ServicioNotificacion` con implementación SMTP y una implementación de desarrollo que registra el mensaje. El destinatario es el GCM de la CM destino.
- **Power BI:** se documenta como trabajo futuro.

## Consecuencias

- Se gana: el CU 36 se puede demostrar sin credenciales ni hardware, y los errores del GPS se simulan a voluntad.
- Se pierde: fidelidad con Google Maps y Microsoft Graph.
- Queda restringido: la URL base y la API key del GPS van por configuración; no se hardcodean.
- El simulador debe respetar los formatos del ERS para que el reemplazo por el servicio real sea un cambio de implementación detrás de `InterfazGPS`.

## Validación / seguimiento

- El simulador devuelve los tres formatos y `GpsTrackerClient` los normaliza al mismo modelo.
- Apagar el simulador o devolver un error produce el flujo alternativo A3 sin romper el mapa.
- El correo de desarrollo queda registrado con destinatario, número de bolsín y coordenadas.
- Confirmar con el tutor si se acepta Leaflet en lugar de Google Maps.
