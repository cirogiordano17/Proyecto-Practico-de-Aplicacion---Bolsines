---
description: SDD · Revisa la spec como un QA (solo detecta, no resuelve)
agent: reviewer
subagent: true
---
Revisa specs/$1/spec.md como si fueras un QA muy profesional. Usa la skill sdd.
Devuelve una lista:
1. Ambigüedades restantes (requisitos que no se pueden verificar).
2. Contradicciones entre requisitos.
3. Casos límite no cubiertos.
4. Conflictos con docs/constitution.md.
No propongas soluciones todavía: solo detecta. Formato: lista numerada.
No modifiques archivos.