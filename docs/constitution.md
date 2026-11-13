# Constitución del proyecto

Principios innegociables. Toda spec, plan y tarea debe cumplirlos. Si algo aquí choca con una petición, se para y se pregunta antes de seguir.

1. **La spec manda.** Nada se implementa si no está en la spec activa. Si falta una decisión, se para y se pregunta en lugar de suponer. El código que contradice la spec es un error, no una mejora.

2. **El dominio manda.** Las reglas de negocio viven en las entidades y en los gestores de caso de uso; los controllers solo traducen HTTP a llamadas del gestor y devuelven DTOs. Un controller no valida reglas de negocio ni accede a repositorios directamente.

3. **Tests como puerta.** Ninguna tarea se cierra con tests en rojo. El comportamiento nuevo o modificado trae su prueba: tests de dominio sin Spring y tests de API con MockMvc cuando corresponda. Los comandos están en `manifest.md`.

4. **Estados y fechas verificables.** Cada cambio de estado pasa por la máquina de estados del Remito o del Bolsín y deja registro del empleado responsable y de la fecha/hora. Se usa `java.time` con zona `America/Argentina/Buenos_Aires` y un `Clock` inyectado; nunca `java.util.Date`, `Calendar` ni la hora del navegador como fuente de verdad.

5. **Los datos son sagrados.** La documentación, los remitos y los bolsines no se borran: se dan de baja con su historial de estados. Un cambio de esquema exige compatibilidad o una migración explícita, y nunca se pierde información en silencio.

6. **Trazabilidad de las decisiones.** Cada decisión técnica relevante se registra con su justificación y la alternativa descartada. Lo que se convierte en regla permanente se promueve a este documento o a `AGENTS.md`; lo que afecta a más de una funcionalidad, a un ADR en `docs/decisions/`.
