---
description: SDD · Valida la spec RF por RF (tests + Chrome DevTools)
agent: reviewer
subagent: true
---
Recorre specs/$1/spec.md requisito por requisito. Para cada RF indica qué test
lo cubre y el resultado de ejecutarlo con `mvn -f backend/pom.xml test`.
Los RF de interfaz que no se puedan testear con JUnit, verifícalos con
`npm --prefix frontend run build` y con el MCP de Chrome DevTools (incluida la
vista móvil de 375 px).
Si algún RF no está cubierto o falla, dilo claramente. NO arregles nada todavía.
Después comprueba los criterios de finalización y devuelve un veredicto:
¿la spec está cumplida?