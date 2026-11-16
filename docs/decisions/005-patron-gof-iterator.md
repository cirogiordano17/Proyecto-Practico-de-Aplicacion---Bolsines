# ADR-005 — Patrón GoF: Iterator como patrón de referencia y Adapter como complemento

- **Estado:** Accepted
- **Fecha:** 2026-11-15
- **Decisores:** equipo de desarrollo
- **Reemplaza a:** ADR-004

## Contexto

La entrega del PPAI exige al menos un patrón GoF acordado con el tutor. El CU 36 (Consultar seguimiento de bolsines) recorre dos colecciones con un filtro asociado: los bolsines en tránsito de la CM del usuario logueado, que se filtran por número de precinto y por CM destino (RF-022 a RF-027), y los cambios de estado de un bolsín, de los que se deriva el estado actual (RF-010, NRF-005). Además, depende de tres modelos de GPS Tracker con tres formatos de respuesta distintos (RF-014 a RF-016).

El ADR-004 proponía **Observer** para notificar los cambios de estado, con Adapter como complemento. Esa propuesta se escribió antes de revisar los diagramas del RCU36 y el alcance real del caso de uso.

## Opciones consideradas

1. **Iterator (elegida).** Los diagramas del RCU36 —vistas estática y dinámica con patrones (páginas 5 y 6)— modelan explícitamente `IIterador`, `IAgregado`, `IteradorBolsines` e `IteradorCambiosEstado`, con el filtro por precinto y CM destino dentro de `comprobarFiltro()`. Resuelve el recorrido y el filtrado del CU con las clases que el TP corrige. Desventajas: una indirección más frente a un `for` explícito y la necesidad de cuidar el estado de la iteración.
2. **Observer (descartada).** La propuesta del ADR-004 no se sostiene por tres motivos concretos: (a) los diagramas del RCU36 muestran Iterator y no tienen clases de observador, evento, registro ni suscripción; (b) el CU 36 es una consulta de solo lectura —no cambia el estado de bolsines, remitos ni documentación (RF-042)—, de modo que **no existe ningún evento de cambio de estado que observar**; (c) el único efecto externo del CU es el correo, y en los diagramas es una llamada directa del gestor a `InterfazCUNotificarUbicacionBolsin.enviarCorreo()`, no una notificación a observadores. Implementarlo obligaría a inventar mecánica fuera del caso de uso y a sostener dos patrones sobre el mismo flujo.
3. **Strategy.** Serviría para elegir el adaptador de GPS o el canal de notificación, pero no resuelve el recorrido ni el filtrado, que es lo que el CU necesita.
4. **State.** Modelaría las máquinas de estados de `Bolsin` y `Remito`, pero el CU 36 solo lee el estado actual y no invoca ninguna transición (D-11).
5. **Adapter (complementario, no excluyente).** Es obligatorio por los tres modelos de GPS del ERS (`XTR-4500L`, `NavTrack QX-7A`, `GeoPulse MTR-900`): sin una interfaz común y tres adaptadores, el gestor tendría que conocer los tres formatos.

## Decisión

Se adopta **Iterator** como patrón GoF de referencia del proyecto y **Adapter** como patrón complementario obligatorio. **Observer queda fuera de esta entrega** y el ADR-004 pasa a reemplazado.

- **Iterator** en el paquete `patrones`:
  - `IIterador` con `posicion`, `primero()`, `siguiente()`, `haFinalizado()`, `comprobarFiltro()` y `elementoActual()`.
  - `IAgregado` con `crearIterador(elementos)` y dependencia `IAgregado ⤳ IIterador`.
  - `IteradorBolsines`: recorrido de los bolsines en tránsito, con el filtro por precinto y CM destino.
  - `IteradorCambiosEstado`: recorrido de los cambios de estado de un bolsín para obtener el vigente.
  - Realizaciones declaradas tal como figuran en el diagrama: `GestorConsultarSeguimientoBolsines ⇢ IAgregado`, `Bolsin ⇢ IAgregado`, `Bolsin ⇢ IIterador`, `CambioEstadoBolsin ⇢ IIterador`.
- **Adapter** en el paquete `servicio`: `InterfazGPS.obtenerDatosLocalizacion()` como frontera, con `Xtr4500LAdapter`, `NavTrackQx7AAdapter` y `GeoPulseMtr900Adapter`, y `SelectorAdaptadorGps` para elegir el modelo de cada bolsín (D-4, P-1 del plan).
- **Observer** no se implementa en esta entrega, ni como patrón principal ni como parte del flujo del CU 36.

## Consecuencias

- **Dónde vive:** el Iterator en `patrones`, con las realizaciones declaradas en `modelo/Bolsin` y `modelo/CambioEstadoBolsin` y en `gestor/GestorConsultarSeguimientoBolsines`; el Adapter en `servicio`, junto a la frontera `InterfazGPS`.
- **El filtro vive en un solo lugar:** `IteradorBolsines.comprobarFiltro()` evalúa el precinto normalizado con coincidencia exacta (D-10) y la CM destino, combinados con Y lógico; sin filtros devuelve verdadero, de modo que limpiar los filtros devuelve todos los bolsines. El controller no filtra y el gestor no reescribe la condición.
- **El estado actual no se recalcula en la interfaz:** `IteradorCambiosEstado` devuelve el cambio con `fechaHoraFin` nula y, si hubiera más de uno, el más reciente por `fechaHoraInicio`, dejando registro de la inconsistencia (CL-003).
- **Se pierde:** simplicidad de lectura frente a un `for` directo, y el recorrido queda repartido entre la interfaz, el agregado y el iterador concreto.
- **Riesgo asumido y mitigado: iterar colecciones JPA fuera de la sesión.** Si un iterador recibe una colección lazy ya desasociada de la transacción, el recorrido falla con `LazyInitializationException` o, peor, itera sobre un proxy vacío y devuelve un resultado incompleto. Mitigación: los iteradores se crean y se consumen **dentro del método `@Transactional` del gestor**, sobre colecciones ya cargadas por la consulta; con `spring.jpa.open-in-view=false` el fallo es inmediato y visible, no silencioso. No se guarda estado de iteración entre peticiones ni en la base: `posicion` vive en el iterador concreto (D-P2).
- **Observer queda como trabajo futuro:** si más adelante se implementan el CU 19 o el CU 28, que sí cambian estados y podrían disparar avisos, la decisión se retoma en un ADR nuevo; no se reutiliza el ADR-004.

## Validación / seguimiento

- `IteradorBolsinesTest`: colección vacía, con un elemento y con varios; corte por `haFinalizado()`; recorrido completo con `posicion`; filtro por precinto exacto —el precinto `500101` con espacios o ceros a la izquierda coincide con `500101`—, por CM destino, ambos combinados con Y lógico y limpiar filtros devuelve todos; un precinto no numérico y un bolsín sin precinto no producen excepción (CL-006, CL-009).
- `IteradorCambiosEstadoTest`: cambio vigente único, varios cambios sin fecha de fin (se toma el más reciente) y bolsín sin cambios.
- El recorrido y el filtrado se verifican además en los tests del gestor y en la aceptación del CU (RF-022 a RF-027; criterio de finalización 10).
- El tutor confirma Iterator como patrón de la entrega antes de la defensa.
