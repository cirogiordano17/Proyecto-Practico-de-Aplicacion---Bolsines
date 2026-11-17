# Registros de decisiones de arquitectura

Un ADR documenta una decisión con consecuencias a largo plazo que afecta a más de una funcionalidad: elección de stack, estructura de datos persistidos, política de tests, límites entre módulos.

Las decisiones que solo afectan a una funcionalidad **no** van aquí: viven en el `plan.md` de su spec, con su alternativa descartada. Se promueven a ADR al cerrar la funcionalidad, si trascienden su alcance.

## Índice

| ADR | Decisión | Estado |
| --- | --- | --- |
| [001](001-stack-spring-boot-react.md) | Spring Boot en el backend y React + Vite + MUI en el frontend | Accepted |
| [002](002-persistencia-h2-archivo.md) | Persistencia con H2 en archivo y JPA | Accepted |
| [003](003-integraciones-externas.md) | GPS, mapas y correo simulados | Proposed — parte de GPS reemplazada por 007 |
| [004](004-patron-gof-observer.md) | Patrón GoF: Observer para notificaciones | Superseded (reemplazado por 005) |
| [005](005-patron-gof-iterator.md) | Patrón GoF: Iterator y Adapter diferidos a la fase 2 | Superseded (reemplazado por 007) |
| [006](006-inicio-sesion-minimo.md) | Inicio de sesión mínimo con la entidad `Sesion` | Accepted |
| [007](007-patron-adapter-gps-catedra.md) | Patrón Adapter para el GPS Tracker contra la API de la cátedra | Accepted |

## Cuándo crear uno

- La decisión es difícil o costosa de revertir.
- Afecta a más de una funcionalidad o a todo el proyecto.
- Alguien va a preguntar dentro de tres meses por qué se hizo así.

## Formato

- **Estado**: Proposed (propuesto) / Accepted (aceptado) / Superseded (sustituido)
- **Contexto**: qué situación obliga a decidir
- **Opciones consideradas**: con ventajas y desventajas de cada una
- **Decisión**: qué se elige
- **Consecuencias**: qué se gana, qué se pierde y qué queda restringido
- **Validación / seguimiento**: cómo se comprueba que la decisión sigue siendo válida

## Nomenclatura

`docs/decisions/NNN-titulo-breve.md`, con `NNN` de tres dígitos en orden creciente.
