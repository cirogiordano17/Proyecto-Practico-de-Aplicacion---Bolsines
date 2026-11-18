# Arquitectura

Aplicación web con backend y frontend separados. El backend concentra el dominio y la persistencia; el frontend consume una API REST y no conoce la base de datos.

```
┌─────────────────────────┐        HTTP/JSON        ┌──────────────────────────────┐
│  Frontend React + Vite  │ ──────────────────────> │  API REST (Spring MVC)       │
│  MUI · Axios · Leaflet  │ <────────────────────── │  controllers + DTOs          │
└─────────────────────────┘                         └──────────────┬───────────────┘
                                                                   │
                                                    ┌──────────────▼───────────────┐
                                                    │  Gestores de caso de uso     │
                                                    │  @Transactional · directo    │
                                                    └───────┬──────────────┬───────┘
                                                            │              │
                                              ┌─────────────▼────┐  ┌──────▼─────────────┐
                                              │ Repositorios JPA │  │ Servicios externos │
                                              │ H2 archivo       │  │ mail · GPS · mapa  │
                                              └──────────────────┘  └────────────────────┘
```

## Backend

Paquete base: `com.utn.bolsines`.

| Paquete | Responsabilidad | Puede depender de |
| --- | --- | --- |
| `modelo` | Entidades JPA con su lógica: máquinas de estados, reglas de negocio, invariantes. | `repositorio` solo para `EstadoRepository` en los constructores (D-16); utilidades de dominio. |
| `repositorio` | Interfaces `JpaRepository` y consultas derivadas. | `modelo`. |
| `gestor` | Casos de uso: orquestan repositorios, validan permisos y aplican `@Transactional`. | `modelo`, `repositorio`, `servicio`, `patrones`. |
| `api` | Controllers REST, DTOs de entrada/salida y manejo de errores HTTP. El controller del CU 36 es su boundary, `InterfazConsultarSeguimientoBolsines` (convención de la cátedra, D-24). | `gestor`, DTOs. |
| `patrones` | Patrón Adapter del GPS: `IAdaptadorGPS`, los tres adaptadores y `ValidadorUbicacion` (ADR-007). | `modelo`, `servicio` (`ServicioModelo*`). |
| `servicio` | Fronteras con lo externo y sus implementaciones concretas (correo, mapa), los servicios por modelo de GPS (`ServicioModeloXTR4500L`, `ServicioModeloNavTrackQX7A`, `ServicioModeloGeoPulseMTR900`, con los nombres de operación de la ERS) y el cliente HTTP de la API de la cátedra (`ClienteApiGps`). | `modelo`, configuración. |
| `config` | `BootstrapData`, CORS, reloj, configuración de beans y de la aplicación. | Todo lo anterior. |

Reglas de dependencia:

- `api` no usa repositorios ni entidades directamente: llama a gestores y devuelve DTOs.
- `gestor` no conoce HTTP, DTOs ni `ResponseEntity`.
- `modelo` no conoce Spring Web ni servicios externos. Única excepción: los constructores de `Bolsin` y `Remito` reciben `EstadoRepository` para resolver el estado inicial (D-16).
- Los servicios externos se declaran como interfaces en `servicio` y se implementan con clases concretas; el dominio no depende de una librería concreta.
- Las entidades JPA nunca se serializan: se mapean a DTOs para evitar ciclos y `LazyInitializationException`.

### Excepción aceptada: `modelo` → `repositorio` (D-16)

Los constructores de `Bolsin` y `Remito` resuelven el estado `Creado` de su ámbito con `findByNombreAndAmbito(...)` de `EstadoRepository`, en lugar de recibir un `Estado` ya resuelto. Esto crea una dependencia circular de paquetes (`repositorio` ya depende de `modelo` por las entidades) que se acepta porque el estado inicial debe salir del catálogo persistido y no de una cadena en el código.

Mitigación: el repositorio se usa **solo** en esos constructores. Los tests de dominio no levantan Spring: reciben un doble de `EstadoRepository` (`DominioFixtures.estadoRepository()`), por lo que la dependencia queda acotada y NRF-007 se mantiene.

### Estado del bolsín por cadena de cambios (D-17)

El bolsín no guarda un atributo de estado. `Bolsin.obtenerBolsinesEnviado()` (D-31) compone la cadena `buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()`: busca el cambio vigente por `fechaHoraFin` nula, el cambio comprueba que siga vigente y le pregunta a su `Estado` si es `Enviado`, y el estado responde. Si hubiera más de un cambio vigente, se toma el más reciente por `fechaHoraInicio` y se registra la inconsistencia (CL-003).

El historial `cambioEstado` se mapea unidireccional con `@JoinColumn(name = "bolsin_id", nullable = false)`; no se agrega una navegación inversa desde `CambioEstadoBolsin`. La UI y el gestor consumen el resultado de `esEnviado()` y no reimplementan la comparación de estados.

### Flujo de una petición

1. El controller recibe el DTO, valida el formato con Bean Validation y llama al gestor.
2. El gestor abre la transacción, carga las entidades, ejecuta la regla de negocio y persiste.
3. La entidad valida la transición de estado y registra el cambio en su historial (`CambioEstadoBolsin`).
4. Si corresponde, el gestor delega en la frontera del servicio externo (por ejemplo, el envío del correo al GCM destino).
5. El controller mapea el resultado a un DTO de respuesta o a un error HTTP con un mensaje en español.

**CU 36 (revisión 3, D-25):** el boundary `InterfazConsultarSeguimientoBolsines` crea el gestor cuando el EB elige la opción (`POST /seguimiento/consulta`) y lo conserva por sesión en `EjecucionesConsultarSeguimiento`; los filtros (`GET /seguimiento/bolsines`), el reintento (`POST /seguimiento/ubicaciones/reintento`) y la confirmación (`POST /seguimiento/notificaciones`, que termina la ejecución con `finCU()`) usan ese mismo gestor sin recargar. Sin ejecución en curso se responde 409 `EJECUCION_NO_INICIADA`. El gestor lee la sesión del pedido con `SesionDelPedido`, así sus operaciones no llevan el identificador por parámetro.

### Manejo de errores

- Errores de negocio (transición inválida, bolsín inexistente, sin permiso): excepción de dominio y respuesta 400/404/409 con un mensaje claro.
- Errores de validación: 400 con el detalle de los campos.
- Ruta inexistente: 404 `RECURSO_NO_ENCONTRADO`; método no admitido: 405 `METODO_NO_PERMITIDO`.
- Errores inesperados: 500 sin filtrar detalles internos.
- El frontend muestra el mensaje del backend, no un texto genérico.

### Patrones GoF

**Adapter** para el GPS Tracker (D-18 a D-22 de la spec 001; `docs/decisions/007-patron-adapter-gps-catedra.md`).

- Roles: `GestorConsultarSeguimientoBolsines` es el *Client*, `IAdaptadorGPS` el *Target*, `AdaptadorXTR4500L`, `AdaptadorNavTrackQX7A` y `AdaptadorGeoPulseMTR900` los *Adapter*, y las operaciones de la API de GPS de la cátedra el *Adaptee*.
- El gestor crea el adaptador del modelo configurado (`app.gps.modelo`) con `new` en `crearAdaptadorGPS()`, único lugar donde conoce los adaptadores concretos, y le envía toda la colección en una sola llamada. El recorrido por bolsín vive en el adaptador, que devuelve filas `[numero, latitud, longitud, fechaHora]`.
- `solicitarDatosLocalizacion()` anida `crearAdaptadorGPS()`, que guarda el adaptador en `adaptadorGPS`, y luego le envía `obtenerDatosLocalizacion(arrayBolsinesEnviados)`: es el orden de la vista dinámica de la 2da entrega (RF-014d).
- Los adaptadores son de uso único por consulta y se crean con los constructores del diagrama. Cada uno crea y conserva su `ServicioModelo*` (agregación), cuya operación se llama como el endpoint de la ERS; por dentro el servicio usa `ClienteApiGps.actual()` (clave en `X-API-Key`, URL base y tiempo de espera).
- El recorrido de bolsines y cambios de estado sigue siendo directo, sin Iterator; el Iterator se eliminó del proyecto. Observer queda fuera de alcance (ADR-004 reemplazado).

### Autenticación y sesión

- Inicio de sesión mínimo con la entidad `Sesion` persistida (`fechaHoraInicio`, `fechaHoraFin` nula mientras está activa) y el usuario asociado.
- El identificador de sesión viaja en el encabezado `X-Sesion-Id` y el frontend lo conserva solo en memoria; no se guarda en `localStorage`, `sessionStorage` ni cookies.
- Sin JWT, sin SSO corporativo y sin expiración automática por inactividad. La CM del usuario se resuelve en el gestor a partir de la sesión, nunca la envía el navegador.
- Las contraseñas se guardan hasheadas con PBKDF2WithHmacSHA256 del JDK y sal por usuario, sin dependencias nuevas; nunca se devuelven ni se registran.
- Ver `docs/decisions/006-inicio-sesion-minimo.md`.

## Frontend

| Carpeta | Responsabilidad |
| --- | --- |
| `src/api` | Cliente Axios, URLs y normalización de respuestas/errores. |
| `src/componentes` | Componentes reutilizables (mapa, filtros, tablas, diálogos). |
| `src/paginas` | Pantallas del CU y sus flujos alternativos. |
| `src/tema` | Tema MUI y estilos globales. |

- El frontend no calcula reglas de negocio ni estados: solo presenta lo que devuelve la API.
- Las fechas se muestran con `Intl.DateTimeFormat('es-AR', { timeZone: 'America/Argentina/Buenos_Aires' })` o `dayjs`.
- El estado de la aplicación es local a cada pantalla; no se persiste en el navegador.
- El mapa usa Leaflet + OpenStreetMap y recibe las coordenadas de la API.

## Persistencia

- H2 en archivo (`backend/data/bolsines.mv.db`) con `ddl-auto=update` durante el desarrollo.
- Datos semilla idempotentes en `config/BootstrapData`, alineados con la API de GPS de la cátedra (las 11 CM y los bolsines 101 a 110, más 111 a 113): comisiones médicas, empleados, roles, usuarios, estados de bolsín y de remito, tipos de documento, y bolsines con sus remitos, documentaciones y cambios de estado.
- **Entidades mínimas de documentación:** además de las entidades que opera el CU (`Usuario`, `Rol`, `ComisionMedica`, `Empleado`, `Sesion`, `Estado`, `Bolsin`, `Remito`, `CambioEstadoBolsin`), el modelo incluye `Documentacion`, `DetalleRemito` y `TipoDocumento` con las relaciones `Documentacion → TipoDocumento`, `Documentacion → ComisionMedica` (origen), `DetalleRemito → Remito` y `DetalleRemito → Documentacion`. No tienen CU ni pantalla de alta: existen por el modelo de dominio y la semilla, y alimentan el detalle de la notificación al GCM (D-12 de la spec 001).
- La base local no se versiona; se recrea borrando `backend/data/`.
- Ver `docs/decisions/002-persistencia-h2-archivo.md`.

## Integraciones externas

| Integración | Implementación en el PPAI | Alternativa real |
| --- | --- | --- |
| Email al GCM | Spring Mail con SMTP configurable; en desarrollo, implementación que registra el correo en el log. | Microsoft Graph / Outlook. |
| GPS Tracker | API de GPS de la cátedra (`LiberaeMentis/dsi-api-bolsines`, puerto 8080) con los tres modelos del ERS, consumida con el patrón Adapter (ADR-007). | Dispositivo físico o servicio de geolocalización. |
| Mapas | Leaflet + OpenStreetMap. | Google Maps (requiere API key). |
| Power BI | Fuera de alcance de esta entrega. | Conexión directa a la base. |

Detalle y justificación: `docs/decisions/003-integraciones-externas.md`.

## Atributos de calidad

- **Seguridad:** sin credenciales en el código; contraseñas hasheadas y nunca devueltas; validación de entrada; CORS restringido al frontend local; permisos por rol en el gestor.
- **Fiabilidad:** transacciones por caso de uso; transiciones de estado validadas; datos semilla idempotentes.
- **Mantenibilidad:** capas con dependencias acotadas (la excepción D-16 está limitada a los constructores), DTOs y tests de dominio sin Spring.
- **Trazabilidad:** historial de cambios de estado con empleado y fecha/hora.
- **Usabilidad:** mensajes en español, estados de carga/error/vacío y diseño responsive.

## Decisiones resueltas

Las decisiones que este documento dejaba pendientes quedaron cerradas por la spec `001-seguimiento-bolsines`. No queda ninguna pendiente.

| Decisión | Resolución | Registro |
| --- | --- | --- |
| Autenticación y sesión | Inicio de sesión mínimo con la entidad `Sesion` persistida y el identificador solo en memoria del navegador; sin JWT ni SSO corporativo. | D-7 de la spec 001; ADR-006 |
| Proveedor de mapas | Leaflet + OpenStreetMap en el frontend, sin clave de API; Google Maps queda como alternativa real. | D-4 de la spec 001; ADR-003 |
| GPS y correo | GPS: API de la cátedra con un adaptador por modelo. Correo: implementación que registra el mensaje en el log. | D-3 y D-18 a D-22 de la spec 001; ADR-003 y ADR-007 |
| Alcance del seguimiento | Solo los bolsines `Enviado` de la CM del usuario logueado; los recibidos y el histórico quedan fuera de alcance. | RF-010 a RF-013 de la spec 001 |
| Estado del bolsín | No se guarda en la entidad: se resuelve por la cadena de cambios `buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()`. | D-17 de la spec 001 |
| Patrón GoF | Adapter para los tres modelos de GPS; el Iterator se eliminó y Observer queda fuera de alcance. | D-18 y D-20 de la spec 001; ADR-007 (reemplaza el ADR-005) |
| Persistencia | H2 en archivo con JPA y datos semilla idempotentes. | ADR-002 |
