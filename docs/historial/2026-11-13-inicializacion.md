# Inicialización del proyecto — 2026-11-13

Documento de traspaso de la sesión de arranque. Resume qué se hizo, qué problemas se resolvieron y cómo continuar trabajando.

## 1. Objetivo

Crear el proyecto **Sistema de Bolsines** a partir de los PDFs de `DocumentosBase/`, dejando:

- el harness de agentes, comandos y skills dentro del proyecto;
- la documentación base (constitución, arquitectura, dominio, requisitos y ADRs);
- un esqueleto ejecutable de backend y frontend;
- un repositorio git propio.

Caso de uso asignado: **CU 36 — Consultar seguimiento de bolsines** (grupo impar), con las máquinas de estados de **Remito** y **Bolsín**.

## 2. Resultado

`DSI-PPAI-Bolsines/` es ahora un proyecto autocontenido. La raíz `DSI-PPAI/` quedó solo con los tres proyectos:

```
DSI-PPAI/
├── DSI-PPAI-AdministracionDeCampos/   (referencia)
├── DSI-PPAI-Bolsines/                 (proyecto)
└── DSI-PPAI-RedSismica/               (referencia)
```

## 3. Problema resuelto: los agentes no aparecían

### Causa

En los frontmatter de `.opencode/agents/*.md`, las claves `resource:` y `effect:` estaban al mismo nivel que `action:`:

```yaml
permissions:
- action: edit
resource: "*"     # mal: rompe el YAML
effect: deny
```

Eso generaba claves de primer nivel repetidas. El parser YAML rechazaba el archivo completo y OpenCode lo ignoraba **sin mostrar error**. Los comandos sí cargaban porque su frontmatter es simple.

### Solución

Se indentaron `resource` y `effect` dos espacios:

```yaml
permissions:
- action: edit
  resource: "*"
  effect: deny
```

### Verificación

`opencode debug agents` lista correctamente `coordinator`, `planner`, `implementer` y `reviewer`.

### Cómo se usan

- `coordinator` es **primary**: se elige como agente de la sesión.
- `planner`, `implementer` y `reviewer` son **subagentes**: no se eligen en el selector; los lanza el coordinador (o el agente principal pidiéndolo).

## 4. Documentos base analizados

Se extrajo el texto de los cuatro PDFs y se leyó el modelo de dominio (que es una imagen).

| Documento | Aporte principal |
| --- | --- |
| Consignas | Formato de entrega, alcance y criterios de evaluación. |
| Descripción del Caso | Glosario y contexto del negocio. |
| ERS 1.2 | Actores, casos de uso, reglas de negocio y requerimientos no funcionales. |
| Modelo de Dominio 1.1 | Entidades y relaciones. |

### Lo importante del dominio

- La **CMC** (sede CABA) y las **CMJ** intercambian documentación en **bolsines** con **remitos**.
- Entidades: `Documentacion`, `Remito`, `DetalleRemito`, `Bolsin`, `ComisionMedica`, `Empleado`, `Rol`, `Estado`, `CambioEstadoDocumentacion`, `CambioEstadoBolsin`, `TipoDocumento`, `Archivo`, `Provincia` y `Localidad`.
- Estados del **Remito**: `Creado → En bolsín saliente → En bolsín enviado → Recibido y aceptado / aceptado parcial / rechazado`; `Cancelado` desde `Creado`.
- Estados del **Bolsín**: `Creado → Cerrado → Enviado → Recibido en CM destino`; `De baja` desde `Creado` o `Cerrado`.
- El **CU 36** pide listar los bolsines `Enviado` de la CM del usuario, pedir la ubicación al GPS Tracker, mostrarlos en un mapa, filtrar por precinto o CM destino y notificar por email al GCM destino.
- Se deben simular los tres modelos de GPS del ERS: `XTR-4500L`, `NavTrack QX-7A` y `GeoPulse MTR-900`.

## 5. Proyectos de referencia

| | RedSismica | AdministracionDeCampos |
| --- | --- | --- |
| Stack | Spring Boot 3, JPA, H2 archivo, Lombok, Swing | Spring Boot (memoria y JPA) + Django + React/Vite/MUI |
| Capas | Entidades con lógica, `Repositorio`, `Controlador` (gestor), `Patrones`, `Interfaz`, `Config` | `model`, `repository`, `service`, `controller`, `dto`, `config` |
| Aporte | Modelo de backend, gestor transaccional, Observer, datos semilla | Capa REST con DTOs, CORS y frontend React/Vite/MUI |

**Decisión:** estructura de backend de RedSismica + capa web de AdministracionDeCampos.

## 6. Estructura del proyecto

```
DSI-PPAI-Bolsines/
├── backend/
│   ├── pom.xml
│   ├── .env.example
│   └── src/main/
│       ├── java/com/utn/bolsines/
│       │   ├── BolsinesApplication.java
│       │   ├── modelo/          (entidades con lógica)
│       │   ├── repositorio/     (JpaRepository)
│       │   ├── gestor/          (casos de uso, @Transactional)
│       │   ├── api/             (controllers + DTOs)
│       │   ├── patrones/        (Observer, Adapter)
│       │   ├── servicio/        (mail, GPS, reportes)
│       │   └── config/          (BootstrapData, CORS, Clock)
│       └── resources/application.properties
├── frontend/
│   ├── package.json
│   ├── vite.config.js
│   └── src/ (api, componentes, paginas, tema)
├── docs/
│   ├── constitution.md
│   ├── architecture.md
│   ├── domain.md
│   ├── requirements/
│   ├── decisions/
│   └── historial/
├── specs/
├── DocumentosBase/     (PDFs originales, no se editan)
├── AGENTS.md
├── MEMORY.md
├── manifest.md
├── README.md
└── opencode.json
```

## 7. Documentación creada

| Archivo | Contenido |
| --- | --- |
| `AGENTS.md` | Stack, convenciones, reglas de fechas/estados, límites, commits y verificación. |
| `docs/constitution.md` | Seis principios innegociables adaptados a Java/Spring y React. |
| `docs/architecture.md` | Capas, dependencias, flujo de una petición, manejo de errores y patrón GoF. |
| `docs/domain.md` | Glosario, entidades y las tres máquinas de estados. |
| `docs/requirements/` | CU 36 y CU de contexto, reglas de negocio y NRF. |
| `docs/decisions/` | ADR-001 a ADR-004 con alternativas y consecuencias. |
| `specs/INDEX.md` | Índice de specs y próxima spec sugerida. |
| `manifest.md` | Stack, comandos, puertos, datos y puertas de calidad. |
| `MEMORY.md` | Estado, decisiones, próximos pasos y errores a evitar. |
| `README.md` | Presentación, estructura y cómo levantar el proyecto. |

## 8. Decisiones registradas

| ADR | Decisión | Estado |
| --- | --- | --- |
| 001 | Spring Boot en backend y React + Vite + MUI en frontend | Accepted |
| 002 | H2 en archivo + JPA, datos semilla idempotentes | Accepted |
| 003 | GPS, mapas y correo simulados | Proposed |
| 004 | Observer para notificaciones y Adapter para los GPS | Proposed |

### Pendientes de confirmar con el tutor

1. **Patrón GoF:** Observer como patrón principal y Adapter para los tres GPS.
2. **Mapas:** el ERS menciona Google Maps; se propone Leaflet + OpenStreetMap para no depender de una API key.
3. **Autenticación:** el CU 36 necesita la CM del usuario logueado; falta definir login real, JWT o usuario simulado para desarrollo.

## 9. Backend

- **Spring Boot 3.3.5**, Java 17, Spring Web, Data JPA, Validation, Mail, H2 y Lombok.
- Puerto `8080`, contexto `/api`.
- Base H2 en `backend/data/bolsines.mv.db` (ignorada por git).
- Consola H2 en `http://localhost:8080/api/h2-console`.
- Configuración por `backend/.env` (opcional), con `MAIL_*`, `GPS_API_KEY` y `GPS_URL_BASE`.

### Problema resuelto al arrancar

La URL inicial de H2 combinaba `AUTO_SERVER=TRUE` con `DB_CLOSE_ON_EXIT=FALSE`. H2 no admite esa combinación y Spring no arrancaba. Se quitó `DB_CLOSE_ON_EXIT=FALSE` y el backend inició correctamente.

## 10. Frontend

- React 18, Vite 5, MUI 5, Axios, dayjs y Leaflet.
- Proxy de Vite: `/api` → `http://localhost:8080`.
- Pantalla inicial mínima; el módulo del CU 36 se implementa desde la spec.

## 11. Agentes, comandos y skills

- Se adaptaron `coordinator`, `planner`, `implementer` y `reviewer`: `node --test` → `mvn test` / `npm run build`.
- Se actualizó la skill `sdd` para JUnit 5 y `Clock` inyectado.
- Se reescribió `local-dates` para `java.time`, zona `America/Argentina/Buenos_Aires` y `Clock`; en el frontend, `Intl`/`dayjs`.
- Se eliminó `grill-me` (llamaba a una skill inexistente) y la copia duplicada de `find-skills`.
- Se eliminó el ADR de la app vanilla y `skills-lock.json`.

## 12. Seguridad

- La API key de Context7 salió de `opencode.json`: ahora se lee de `{env:CONTEXT7_API_KEY}`.
- `.env` y `.env.*` están ignorados; se versiona solo `.env.example`.
- No se versionan `backend/data/`, `target/`, `node_modules/` ni `dist/`.

## 13. Verificación realizada

| Comprobación | Resultado |
| --- | --- |
| `mvn -DskipTests compile` | OK |
| `mvn test` | OK (todavía sin tests) |
| `mvn package` | OK |
| Arranque del backend | Tomcat en 8080, contexto `/api` |
| Consola H2 | Responde 302 en `/api/h2-console` |
| `npm install` | OK (151 paquetes) |
| `npm run build` | OK (343 módulos) |
| Chrome DevTools | No disponible en la sesión tras mover la configuración; no había lógica de UI que verificar |

## 14. Git

- Repositorio inicializado con rama `main`.
- Commit inicial: `ee5aa79 — feat: estructura y documentación inicial del proyecto`.
- 64 archivos versionados y árbol limpio al cierre de la sesión.

## 15. Cómo empezar a trabajar

1. Abrir OpenCode directamente en `DSI-PPAI-Bolsines/` para que carguen sus agentes, comandos y MCP.
2. Definir la variable de entorno de Context7 (PowerShell):

   ```powershell
   setx CONTEXT7_API_KEY "tu-clave"
   ```

   Cerrar y reabrir OpenCode para que la tome.
3. Levantar el backend:

   ```bash
   cd backend
   mvn spring-boot:run
   ```

4. Levantar el frontend (en otra terminal):

   ```bash
   cd frontend
   npm run dev
   ```

5. Crear la primera spec:

   ```text
   /sdd-spec 001-seguimiento-bolsines
   ```

## 16. Próximos pasos

1. Confirmar con el tutor el patrón GoF y el proveedor de mapas.
2. Definir el mecanismo de autenticación para conocer la CM del usuario.
3. Escribir y aprobar la spec `001-seguimiento-bolsines`.
4. Implementar el CU 36 con sus flujos alternativos A1–A3.
5. Agregar los datos semilla (comisiones, empleados, bolsines `Enviado`) y el simulador de GPS.

## 17. Errores a evitar

- `new Date()`/`Instant.now()` sin `Clock`, o fechas sin zona: desfase de horas o días.
- Serializar entidades JPA con relaciones lazy: usar DTOs.
- Hardcodear la API key del GPS o las credenciales SMTP.
- Permitir transiciones de estado sin validar la máquina de estados.
- Combinar `AUTO_SERVER=TRUE` con `DB_CLOSE_ON_EXIT=FALSE` en H2.
