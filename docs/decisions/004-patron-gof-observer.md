# ADR-004 — Patrón GoF: Observer para notificaciones

- **Estado:** Reemplazado por ADR-005 (Superseded)
- **Fecha:** 2026-11-13
- **Reemplazado:** 2026-11-15 — los diagramas del RCU36 muestran Iterator y el CU 36 no tiene eventos de estado que observar; el patrón adoptado es Iterator con Adapter como complemento (ver `005-patron-gof-iterator.md`).
- **Decisores:** equipo de desarrollo

> Documento histórico. Se conserva el contenido original de la propuesta; su reemplazo y los motivos están en el ADR-005.

## Contexto

La entrega exige un patrón GoF acordado con el tutor. El CU 36 incluye una notificación por correo al GCM destino y el sistema registra cambios de estado de remitos y bolsines que pueden disparar avisos. El backend se inspira en RedSismica, donde ya se implementó Observer para el cierre de órdenes de inspección.

## Opciones consideradas

1. **Observer (elegida).** El gestor notifica un evento de cambio de estado y los observadores reaccionan (enviar correo, registrar auditoría). Ventajas: desacopla la regla de negocio del envío de correo, permite agregar observadores sin tocar el gestor y ya está probado en RedSismica. Desventajas: el flujo se sigue en varios archivos.
2. **Strategy.** Útil para elegir el modelo de GPS o el canal de notificación, pero no cubre la notificación por sí solo.
3. **State.** Modelaría las máquinas de estados, pero el ERS ya define los estados y la entrega pide un patrón distinto de la lógica básica.
4. **Adapter.** Necesario para los tres formatos de GPS, pero se considera complementario.

## Decisión

Se propone **Observer** como patrón principal:

- Interfaz `IObservadorBolsin` con `actualizar(EventoBolsin)`.
- `Bolsin` (o el gestor) mantiene la lista de observadores y notifica los cambios relevantes.
- `ObservadorNotificacionGcm` envía el correo al GCM destino.
- `ObservadorAuditoria` registra el cambio de estado.

Se suma **Adapter** para los tres modelos de GPS Tracker (`XTR-4500L`, `NavTrack QX-7A`, `GeoPulse MTR-900`), porque el ERS exige tres formatos distintos y una interfaz común.

## Consecuencias

- Se gana: extensibilidad, bajo acoplamiento y reutilización de un patrón ya conocido por el equipo.
- Se pierde: simplicidad de una llamada directa al servicio de correo.
- Queda restringido: los observadores no pueden lanzar excepciones que reviertan la transacción de negocio; los errores de correo se registran y se informan sin perder el cambio de estado.
- El patrón debe aprobarse antes de implementar; si el tutor prefiere otro, se actualiza este ADR.

## Validación / seguimiento

- Un test verifica que al cambiar el estado se notifica a los observadores registrados.
- Un test verifica que un fallo del correo no revierte el cambio de estado.
- El tutor confirma el patrón antes de la entrega.
