# AGENTS.md — Sistema de Bolsines

Proyecto del PPAI (UTN FRC, DSI, 2026). Caso de estudio: gestión de documentación entre la CMC y las comisiones médicas jurisdiccionales mediante bolsines y remitos.

**Caso de uso asignado: CU 36 — Consultar seguimiento de bolsines (grupo impar)**, con las máquinas de estados de **Remito** y **Bolsín**. La entrega incluye el CU, al menos 2 flujos alternativos, persistencia real y un patrón GoF acordado con el tutor.

Los PDFs de `DocumentosBase/` son la fuente de verdad: no se editan.

## Stack y estructura
- Backend: Java 17 + Spring Boot 3 (web, data-jpa, validation, mail), H2 en archivo y Lombok. API REST en `backend/`.
- Frontend: React 18 + Vite + MUI en `frontend/`. Mapas con Leaflet + OpenStreetMap (ver ADR-003).
- Sin otros frameworks ni dependencias sin un ADR que los justifique.
- Backend por capas: `modelo` (entidades con lógica), `repositorio`, `gestor` (casos de uso, `@Transactional`), `api` (controllers + DTOs), `patrones`, `servicio` y `config`.
- El frontend solo habla con la API REST: nunca con la base de datos ni con servicios externos.

## Convenciones
- Código (clases, métodos, variables) en inglés; interfaz, documentación y mensajes en español.
- Nombres descriptivos, métodos cortos y comentarios solo donde aporten.
- La API expone DTOs: las entidades JPA no se serializan directamente.
- Diseño responsive; toda pantalla nueva se verifica también en móvil.

## Dominio, fechas y estados
- Fechas con `java.time` (`LocalDate`/`LocalDateTime`), zona `America/Argentina/Buenos_Aires` y un `Clock` inyectado. Nunca `java.util.Date`, `Calendar` ni `Instant.now()` sin reloj.
- En el frontend, no se calcula "hoy" para reglas de negocio: la fecha la decide el servidor. Para mostrar se usa `Intl`/`dayjs` con zona horaria.
- Los cambios de estado se validan en el modelo (máquina de estados) y se registran con empleado responsable y fecha/hora.
- Una transición inválida es un error de negocio: se rechaza, no se corrige en el controller.
- Entidades, estados y transiciones: `docs/domain.md`.

## Datos
- Persistencia real en H2 archivo (`backend/data/`), con JPA. No se guarda estado de negocio en el navegador.
- Los datos semilla se cargan desde `config/BootstrapData` (idempotente) o `data.sql`, nunca a mano en la base.
- Si cambia el esquema, se mantiene compatibilidad o se documenta la migración: no se pierden datos en silencio.
- Secretos (SMTP, API keys) por variables de entorno. `.env` está ignorado por git.

## Forma de trabajar
- Haz solo lo que se pide: no añadas funcionalidades por tu cuenta.
- Antes de tocar código, lee `docs/constitution.md`, `docs/domain.md` y la spec activa (`specs/NNN-*/`).
- Cambios pequeños y enfocados; no reescribas lo que ya funciona.
- Al terminar, resume qué cambiaste y qué decisiones debe revisar el usuario.

## Límites
- ✅ Siempre: actualizar `MEMORY.md` al cerrar o bloquear cada tarea o fase.
- ✅ Siempre: mantener la documentación y la interfaz en español.
- ⚠️ Pregunta antes: crear archivos nuevos, cambiar el formato de datos persistidos o agregar dependencias.
- 🚫 Nunca: subir secretos, claves ni la base H2 al repositorio.

## Commits
- Se hace commit cuando el usuario lo pide o aprueba el cierre de una funcionalidad, usando la skill `git-commit`.
- Antes de commitear, resumir qué incluye.
- Conventional commits en español (`feat:`, `fix:`, `docs:`, `test:`, `refactor:`).

## Verificación
- Backend: `mvn test` en `backend/` (JUnit 5; los tests de dominio no levantan Spring).
- Frontend: `npm run build` en `frontend/` y verificación manual con Chrome DevTools (consola y vista móvil).
- Para empezar de cero: borrar `backend/data/` y reiniciar el backend; los datos semilla se recargan.

## Memoria
- Al empezar, lee `MEMORY.md`.
- Al cerrar o bloquear cada tarea o fase, actualízalo: estado y próximo paso en 2-3 líneas. El detalle va a `docs/historial/`.
- Registra decisiones (con el porqué) y errores a evitar. Máximo ~50 líneas.
- Si algo se vuelve regla permanente, muévelo a este archivo o a un ADR, no a la memoria.

## Comandos
- Backend: `mvn spring-boot:run` · Tests: `mvn test`
- Frontend: `npm install` · `npm run dev` · `npm run build`
- Detalle, puertos y puertas de calidad: `manifest.md`.
