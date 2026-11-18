# Índice de specs

Cada spec vive en `specs/NNN-nombre/` con `spec.md`, `plan.md` y `tasks.md`. El flujo está en `.opencode/skills/sdd/SKILL.md`.

| NNN | Nombre | Caso de uso | Estado | Carpeta |
| --- | --- | --- | --- | --- |
| 001 | Seguimiento de bolsines | CU 36 | aprobada | `specs/001-seguimiento-bolsines/` |

Implementación: `001` completa; v1 (T1 a T11, 2026-11-16), revisión 2 con Adapter y API de GPS de la cátedra (T12 a T17, 2026-11-17) y revisión 3 con consistencia perfecta contra los diagramas de la 2da entrega (T18 a T24, 2026-11-18). Pendiente: validación RF por RF antes de pasar a `implementada`.

## Convenciones

- `NNN` de tres dígitos, en orden creciente y sin reutilizar.
- Estados: `borrador` → `aprobada` → `implementada`.
- Una spec no se implementa sin aprobación explícita del usuario.
- Los cambios de requisitos se hacen primero en la spec y después en el plan y las tareas.

## Próxima spec sugerida

Ninguna por ahora. Antes, validar la revisión 2 de `001-seguimiento-bolsines` con `sdd-validate`.
