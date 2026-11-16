# Requisitos

Resumen navegable del ERS 1.2 y de la Descripción del Caso 1.1. La fuente original está en `DocumentosBase/` y prevalece ante cualquier diferencia.

| Documento | Contenido |
| --- | --- |
| `casos-de-uso.md` | CU 36 (asignado) y los CU de contexto (19 Generar bolsín, 28 Registrar recepción). |
| `reglas-de-negocio.md` | Reglas de negocio del ERS, ordenadas por tema. |
| `requerimientos-no-funcionales.md` | NRF del ERS y cómo se cumplen en esta entrega. |

## Alcance de la entrega

- CU asignado: **36 — Consultar seguimiento de bolsines** (grupo impar).
- Máquinas de estados: **Remito** y **Bolsín** (ver `docs/domain.md`).
- Al menos **2 flujos alternativos** del CU implementados.
- **Persistencia real** con H2 y JPA.
- Un **patrón GoF** acordado con el tutor; en la v1 su implementación queda **diferida a la fase 2** (D-14/D-15: la entrega actual no usa patrones).

## Actores relevantes

| Actor | Tipo | Rol en el CU 36 |
| --- | --- | --- |
| Encargado de Bolsines (EB) | Persona | Consulta el mapa, filtra, selecciona un bolsín y confirma el envío del correo. |
| Gerente de Comisión Médica (GCM) | Persona | Destinatario del correo con la ubicación del bolsín. |
| GPS Tracker | Software | Provee latitud, longitud y última actualización. |
| Servidor Google Maps | Software | Provee la visualización del mapa (en el PPAI se reemplaza por Leaflet + OSM). |
| Servidor de correo | Software | Envía la notificación al GCM. |
