---
name: local-dates
description: Úsala siempre que escribas, modifiques o revises código que trabaje con fechas u horas en el Sistema de Bolsines (backend Java/Spring o frontend React).
---
# Fechas y horas

Las fechas son una fuente típica de bugs. Sigue estas reglas siempre que toques fechas, horas, vencimientos o historiales de estado.

## Backend (Java)

- Usa solo `java.time`: `LocalDate`, `LocalTime`, `LocalDateTime`, `ZonedDateTime`, `Duration` e `Instant`.
- La zona del dominio es `America/Argentina/Buenos_Aires`, configurada en `app.zona-horaria`.
- Obtén la fecha y hora con un `Clock` inyectado: `LocalDate.now(clock)`, `LocalDateTime.now(clock)`. En producción el bean usa la zona del dominio; en tests se inyecta un `Clock.fixed(...)`.
- Prohibido para lógica de negocio: `new Date()`, `Calendar`, `System.currentTimeMillis()`, `Instant.now()` sin reloj y `LocalDateTime.now()` sin reloj.
- Persiste `LocalDate`/`LocalDateTime` (Hibernate los mapea a `DATE`/`TIMESTAMP`). No uses `java.sql.Date` ni `Timestamp`.
- Para sumar o restar días usa `plusDays`/`minusDays`; para comparar, `isBefore`/`isAfter`/`isEqual`. Nunca sumes milisegundos para "un día".
- En JSON, las fechas viajan en ISO-8601 (`2026-11-13T14:30:00`). Configura el `ObjectMapper` con la zona del dominio.
- No calcules "hoy" en el frontend para reglas de negocio: la fecha la decide el servidor.

## Frontend (React)

- Muestra las fechas con `Intl.DateTimeFormat('es-AR', { timeZone: 'America/Argentina/Buenos_Aires' })` o `dayjs` con la zona configurada.
- Nunca uses `new Date("AAAA-MM-DD")` para una fecha sin hora: se interpreta en UTC y puede mostrar el día anterior. Si el backend manda `AAAA-MM-DD`, trátalo como texto o parsealo con año, mes y día.
- No uses `toISOString()` para mostrar una fecha local: devuelve UTC.
- Para "hoy" en la interfaz (por ejemplo, un filtro), usa la fecha que devuelve el backend o `dayjs()` con la zona configurada.

## Checklist de revisión

- [ ] ¿Hay algún `new Date()`/`Instant.now()` sin `Clock`?
- [ ] ¿Hay `java.util.Date`, `Calendar` o `Timestamp`?
- [ ] ¿Se suman días con milisegundos?
- [ ] ¿Se respeta `America/Argentina/Buenos_Aires` al persistir, serializar y mostrar?
- [ ] ¿Una fecha sin hora se parsea como local y no como UTC?
- [ ] ¿El historial de estados guarda fecha y hora con el empleado responsable?

## Al terminar

Indica qué puntos del checklist comprobaste y cómo.
