---
description: SDD · Implementa UNA tarea, tests primero (uso - /sdd-implement 002-nombre T3)
agent: implementer
subagent: true
---
Implementa SOLO la tarea $2 de specs/$1/tasks.md, siguiendo specs/$1/plan.md,
docs/constitution.md y la skill sdd.
1. Escribe primero los tests y comprueba que fallan.
2. Escribe el código hasta que pasen.
3. Ejecuta `mvn -f backend/pom.xml test` (y `npm --prefix frontend run build`
si tocaste el frontend) y devuelve el resultado.
4. Marca $2 como hecha en tasks.md e indica qué RF cubre.
5. Actualiza `MEMORY.md`: 2-3 líneas en "Estado actual" y "Próximos pasos";
si la tarea queda bloqueada o con tests rojos, regístralo de inmediato.
Después PÁRATE. No empieces la siguiente tarea.