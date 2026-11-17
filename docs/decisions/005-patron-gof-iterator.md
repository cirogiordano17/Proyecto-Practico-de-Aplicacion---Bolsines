# ADR-005 — Patrón GoF: Iterator y Adapter diferidos a la fase 2

- **Estado:** Superseded — reemplazado por el ADR-007 (2026-11-17)
- **Fecha:** 2026-11-15
- **Actualizado:** 2026-11-16
- **Decisores:** equipo de desarrollo
- **Reemplaza a:** ADR-004

> **Reemplazado por el ADR-007.** La revisión 2 de la spec 001 implementa **Adapter** para el GPS contra la API de la cátedra y **elimina** el código de Iterator. Lo que sigue se conserva como registro de la decisión de la v1.

## Contexto

La entrega del PPAI exige al menos un patrón GoF acordado con el tutor. Los diagramas del RCU36 con patrones modelan Iterator para recorrer y filtrar bolsines y cambios de estado, y Adapter para los tres modelos de GPS Tracker. Esa es la referencia de la fase 2.

Al cerrar el alcance de la v1, la spec 001 decidió implementar la vista estática y dinámica esenciales sin patrones (D-14) y una única implementación de la frontera de GPS (D-15). El código de Iterator desarrollado en T4 se conserva en `patrones/`, pero queda desenganchado del modelo y sin uso. Este ADR registra la diferencia entre el diseño de referencia y lo efectivamente entregado.

## Opciones consideradas

1. **Iterator (elegida para la fase 2).** Los diagramas del RCU36 —vistas estática y dinámica con patrones— modelan `IIterador`, `IAgregado`, `IteradorBolsines` e `IteradorCambiosEstado`, con el filtro por precinto y CM destino dentro de `comprobarFiltro()`. Es la referencia para incorporar el patrón más adelante.
2. **Observer (descartada).** El CU 36 es una consulta de solo lectura y no existe un evento de cambio de estado que observar; el único efecto externo es el correo, que es una llamada directa del gestor.
3. **Strategy.** Serviría para elegir una implementación de GPS o un canal de notificación, pero no resuelve el recorrido ni el filtrado.
4. **State.** Modelaría las máquinas de estados de `Bolsin` y `Remito`, pero el CU 36 solo lee el estado actual y no invoca transiciones (D-11).
5. **Adapter por modelo de GPS (elegido para la fase 2).** Los tres formatos del ERS se normalizarían con un adaptador por modelo detrás de una interfaz común.
6. **Recorrido directo y una única implementación de GPS (elegido para la v1).** El gestor recorre las colecciones y filtra directamente; `GpsTrackerClient` implementa `InterfazGPS` y resuelve internamente los tres modelos. Evita indirecciones que la vista esencial no necesita.

## Decisión

**V1 vigente: no se usan patrones GoF.**

- `GestorConsultarSeguimientoBolsines` recorre directamente los bolsines y sus cambios de estado, y aplica el filtro por precinto normalizado y CM destino durante el recorrido.
- `InterfazGPS` tiene una sola implementación, `GpsTrackerClient`, que elige el endpoint del modelo según el número de bolsín, autentica con la clave de entorno y normaliza los tres formatos. No existen adaptadores por modelo ni selector de adaptadores.
- `modelo/Bolsin` y `modelo/CambioEstadoBolsin` no implementan `IAgregado` ni `IIterador`.
- `patrones/` conserva `IIterador`, `IAgregado`, `IteradorBolsines` e `IteradorCambiosEstado` como respaldo de la fase 2, sin uso desde `modelo`, `gestor`, `servicio` ni `api`.
- El estado del bolsín se resuelve por la cadena de cambios descrita en la spec y en `docs/architecture.md` (D-17), no por un iterador.
- **Observer** sigue fuera de alcance. El ADR-004 permanece reemplazado.

**Fase 2 diferida:** cuando se retome, Iterator se conectará al gestor y a las entidades con las realizaciones de los diagramas, y el Adapter se implementará con un adaptador por modelo de GPS detrás de la misma frontera. La lógica de `IteradorBolsines.comprobarFiltro()` y sus tests quedan como referencia de esa etapa.

## Consecuencias

- La v1 gana simplicidad: no hay estado de iteración ni indirecciones adicionales en el recorrido.
- La entrega actual no demuestra el patrón en ejecución; el código y sus tests se conservan para la fase 2.
- El filtro de la v1 vive en el gestor y mantiene la semántica del precinto normalizado con coincidencia exacta y la CM destino combinada con Y lógico.
- La frontera de GPS permite reemplazar el simulador sin que el gestor conozca los tres formatos, aun sin los adaptadores por modelo.
- El riesgo de iterar una colección JPA lazy fuera de la transacción no aplica a la v1 porque no hay iteradores en uso; deberá revisarse si se reincorpora Iterator en la fase 2.
- Cualquier documento que mencione Iterator o Adapter debe tratar ambos como fase 2, no como parte de la v1.

## Validación / seguimiento

- En la v1, `grep` de `patrones` en `modelo`, `gestor`, `servicio` y `api` no devuelve resultados.
- Los tests del gestor y la aceptación verifican el recorrido directo, el filtro combinado y el estado por cadena de cambios.
- Los tests de `patrones/` se conservan como respaldo de la fase 2; no se ejecutan desde la pantalla ni desde los gestores.
- Antes de retomar la fase 2, el tutor debe confirmar el alcance del patrón y su forma de evaluación.
