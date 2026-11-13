# Índice de specs

Cada spec vive en `specs/NNN-nombre/` con `spec.md`, `plan.md` y `tasks.md`. El flujo está en `.opencode/skills/sdd/SKILL.md`.

| NNN | Nombre | Caso de uso | Estado | Carpeta |
| --- | --- | --- | --- | --- |
| 001 | Seguimiento de bolsines | CU 36 | Pendiente | `specs/001-seguimiento-bolsines/` |

## Convenciones

- `NNN` de tres dígitos, en orden creciente y sin reutilizar.
- Estados: `borrador` → `aprobada` → `implementada`.
- Una spec no se implementa sin aprobación explícita del usuario.
- Los cambios de requisitos se hacen primero en la spec y después en el plan y las tareas.

## Próxima spec sugerida

`001-seguimiento-bolsines`: consulta en el mapa de los bolsines `Enviado` de la CM del usuario, filtros por precinto y CM destino, selección de un bolsín, notificación al GCM y flujos alternativos A1–A3.
