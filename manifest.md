# Manifiesto — Sistema de Bolsines

Fuente de verdad operativa: stack, comandos y puertas de calidad. Los principios están en `docs/constitution.md` y las decisiones en `docs/decisions/`.

## Identidad
- Proyecto: Sistema de Bolsines — PPAI 2026, DSI, UTN FRC.
- Caso de uso: CU 36 Consultar seguimiento de bolsines (grupo impar) + al menos 2 flujos alternativos.
- Documentos fuente: `DocumentosBase/` (ERS 1.2, Descripción del Caso 1.1, Consignas y Modelo de Dominio 1.1).

## Stack
| Capa | Tecnología | Versión |
| --- | --- | --- |
| Lenguaje backend | Java | 17 (LTS) |
| Backend | Spring Boot (web, data-jpa, validation, mail) | 3.3.x |
| Persistencia | H2 en archivo + Hibernate/JPA | 2.2.x |
| Utilidades | Lombok | 1.18.x |
| Frontend | React + Vite | 18 / 5 |
| UI | MUI (Material UI) | 5 |
| Mapas | Leaflet + react-leaflet | 1.9 / 4 |
| Cliente HTTP | Axios | 1 |
| Tests backend | JUnit 5 + Spring Boot Test / MockMvc | — |

## Comandos
| Acción | Comando | Dónde |
| --- | --- | --- |
| Levantar API | `mvn spring-boot:run` | `backend/` |
| Tests backend | `mvn test` | `backend/` |
| Empaquetar | `mvn clean package` | `backend/` |
| Instalar frontend | `npm install` | `frontend/` |
| Levantar frontend | `npm run dev` | `frontend/` |
| Build frontend | `npm run build` | `frontend/` |

## Puertos y datos
- API: `http://localhost:8080`, con contexto `/api` y documentación de endpoints en el README del backend.
- Frontend: `http://localhost:5173`, con proxy `/api` hacia el puerto 8080.
- H2: archivo `backend/data/bolsines.mv.db`; consola en `/api/h2-console` (solo desarrollo).
- Datos semilla: `config/BootstrapData` al arrancar (idempotente).
- Variables de entorno: `MAIL_*`, `GPS_API_KEY`, `GPS_URL_BASE` (backend) y `CONTEXT7_API_KEY` (OpenCode); ver `.env.example`.

## Puertas de calidad
1. `mvn test` en verde; ninguna tarea se cierra con tests rojos.
2. `npm run build` sin errores ni warnings nuevos.
3. Verificación manual con Chrome DevTools: consola sin errores y vista móvil correcta.
4. Sin secretos ni `backend/data/` en el commit.
5. La spec y el plan aprobados cubren lo implementado.

## Convenciones
- Español en interfaz, documentación y mensajes de error; identificadores en inglés.
- Conventional commits en español.
- Un ADR por cada decisión que trascienda una funcionalidad.
