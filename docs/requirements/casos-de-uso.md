# Casos de uso

## CU 36 — Consultar seguimiento de bolsines (asignado)

- **Nro. de orden:** 36
- **Prioridad:** Alta
- **Complejidad:** Mediano
- **Actor principal:** Encargado de Bolsines (EB)
- **Actores secundarios:** GPS Tracker, Servidor Google Maps
- **Tipo:** Concreto
- **Objetivo:** consultar en un mapa la ubicación de los bolsines que están en movimiento entre comisiones médicas.

### Flujo principal (GPS Tracker XTR-4500L)

1. El EB selecciona la opción para consultar la ubicación de uno o varios bolsines.
2. El sistema busca y muestra la CM del usuario logueado.
3. El sistema busca los bolsines en estado **Enviado** cuya CM origen es igual a la CM del usuario logueado.
4. El sistema solicita al GPS Tracker los datos de localización de esos bolsines.
5. El sistema recibe del GPS Tracker la ubicación de cada bolsín.
6. El sistema muestra sobre un mapa la posición de los bolsines y habilita:
   - seleccionar un bolsín desde el mapa;
   - filtrar por número de precinto;
   - filtrar por CM destino.
7. El EB selecciona un bolsín del mapa.
8. El sistema consulta si se desea enviar un correo electrónico al GCM destino para informar la ubicación.
9. El EB confirma el envío.
10. El sistema busca la dirección de correo del GCM destino.
11. El sistema informa número de bolsín, fecha y hora de la última actualización y coordenadas, delegando en el **CU 31 Notificar ubicación de bolsín**. Fin del caso de uso.

### Flujos alternativos

| Código | Situación | Comportamiento esperado |
| --- | --- | --- |
| A1 | No se encuentran bolsines en estado `Enviado`. | Informar que no hay bolsines en tránsito y no mostrar el mapa vacío como si hubiera datos. |
| A2 | No se encuentra un bolsín con el número de precinto ingresado. | Informar el filtro sin resultados y permitir limpiarlo. |
| A3 | El GPS Tracker no pudo informar la ubicación. | Informar el error, mantener el resto de los bolsines y permitir reintentar. |
| A4 | El EB cancela la ejecución. | No se envía correo ni se modifica ningún dato. |
| A5 | El EB no selecciona la opción de enviar correo. | Se cierra la consulta sin enviar notificación. |

Para la entrega se implementan al menos **A1, A2 y A3** (o A4/A5, a definir en la spec).

### Modelos de GPS Tracker

El ERS define tres modelos con endpoints y formatos distintos. Hay que procesar la información y obtener, para cada bolsín: número, latitud, longitud y fecha/hora de la última actualización.

| Modelo | Endpoint | Entrada | Salida |
| --- | --- | --- | --- |
| **XTR-4500L** | `getBolsinLocation()` | API Key, número de bolsín (entero), código de CM origen (String) | JSON en texto con número, latitud, longitud y última actualización. |
| **NavTrack QX-7A** | `retrieveTrackingData()` | API Key, número de bolsín (entero), código de CM destino (String) | String único con ítems separados por comas. |
| **GeoPulse MTR-900** | `fetchCargoPositions()` | API Key, número de bolsín (entero) | Matriz con número, latitud, longitud y última actualización. |

En el PPAI los tres endpoints se consumen desde la API de GPS provista por la cátedra (`LiberaeMentis/dsi-api-bolsines`), con un adaptador por modelo según el patrón Adapter (ver `docs/decisions/007-patron-adapter-gps-catedra.md`).

### Criterios de aceptación de alto nivel

- Solo se listan bolsines `Enviado` de la CM del usuario.
- El mapa muestra un marcador por bolsín con datos del GPS.
- Se puede filtrar por precinto y por CM destino, y seleccionar un bolsín.
- Se puede enviar el correo al GCM destino con número, coordenadas y última actualización.
- Los errores del GPS y los filtros sin resultados se informan sin romper la pantalla.

---

## CU 19 — Generar bolsín (contexto)

Permite dar de alta un bolsín asociando remitos de una CM destino.

1. El EB selecciona registrar un bolsín.
2. El sistema muestra la CM del usuario y las CM destino.
3. El EB elige la CM destino.
4. El sistema muestra los remitos en estado `Creado` de esa CM (debe haber al menos uno).
5. El EB selecciona los remitos e ingresa el peso en gramos.
6. El sistema muestra el resumen y pide confirmación.
7. Al confirmar, genera un número secuencial único, registra el bolsín en estado `Creado` con el empleado responsable y actualiza los remitos y la documentación a `En bolsín saliente`.

**Alternativos:** no hay remitos `Creado`; el EB no confirma; el EB cancela.

## CU 28 — Registrar recepción de bolsín (contexto)

Registra la recepción en la CM destino y actualiza los estados de remitos y documentación según la situación.

- Contenido completo: remitos y documentación → `Recibido y aceptado`.
- Falta documentación: la faltante → `No recibida`; el remito → `Recibido y aceptado parcial`.
- Documentación que no corresponde: → `Recibida y rechazada`.
- Documentación para derivar a un área de la CMC: → `Para redirigir`.
- El bolsín → `Recibido en CM destino`.

## Fuera de alcance de esta entrega

- Gestión de convenios con el correo y gestión de extravío de bolsines (el ERS ya los declara fuera de alcance).
- Reportes y estadísticas con Power BI.
- Parametrización completa de usuarios, tipos de documento y comisiones médicas.
