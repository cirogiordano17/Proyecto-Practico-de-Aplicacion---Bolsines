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
                                                    │  @Transactional · Iterator   │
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
| `modelo` | Entidades JPA con su lógica: máquinas de estados, reglas de negocio, invariantes. | Nada del resto del proyecto salvo utilidades de dominio. |
| `repositorio` | Interfaces `JpaRepository` y consultas derivadas. | `modelo`. |
| `gestor` | Casos de uso: orquestan repositorios, validan permisos y aplican `@Transactional`. | `modelo`, `repositorio`, `servicio`, `patrones`. |
| `api` | Controllers REST, DTOs de entrada/salida y manejo de errores HTTP. | `gestor`, DTOs. |
| `patrones` | Patrón Iterator: interfaces `IIterador` e `IAgregado` y sus iteradores concretos `IteradorBolsines` e `IteradorCambiosEstado`. | `modelo`. |
| `servicio` | Fronteras con lo externo y sus adaptadores (GPS, correo, mapa) y simuladores. | `modelo`, configuración. |
| `config` | `BootstrapData`, CORS, reloj, configuración de beans y de la aplicación. | Todo lo anterior. |

Reglas de dependencia:

- `api` no usa repositorios ni entidades directamente: llama a gestores y devuelve DTOs.
- `gestor` no conoce HTTP, DTOs ni `ResponseEntity`.
- `modelo` no conoce Spring Web, repositorios ni servicios externos.
- Los servicios externos se declaran como interfaces en `servicio` y se implementan con adaptadores; el dominio no depende de una librería concreta.
- Las entidades JPA nunca se serializan: se mapean a DTOs para evitar ciclos y `LazyInitializationException`.

### Flujo de una petición

1. El controller recibe el DTO, valida el formato con Bean Validation y llama al gestor.
2. El gestor abre la transacción, carga las entidades, ejecuta la regla de negocio y persiste.
3. La entidad valida la transición de estado y registra el cambio en su historial (`CambioEstadoBolsin`).
4. Si corresponde, el gestor delega en la frontera del servicio externo (por ejemplo, el envío del correo al GCM destino).
5. El controller mapea el resultado a un DTO de respuesta o a un error HTTP con un mensaje en español.

### Manejo de errores

- Errores de negocio (transición inválida, bolsín inexistente, sin permiso): excepción de dominio y respuesta 400/404/409 con un mensaje claro.
- Errores de validación: 400 con el detalle de los campos.
- Errores inesperados: 500 sin filtrar detalles internos.
- El frontend muestra el mensaje del backend, no un texto genérico.

### Patrón GoF

El patrón de referencia del proyecto es **Iterator**; **Adapter** lo complementa para las integraciones externas. Ver `docs/decisions/005-patron-gof-iterator.md`.

- **Iterator** (paquete `patrones`): `IIterador` (`posicion`, `primero()`, `siguiente()`, `haFinalizado()`, `comprobarFiltro()`, `elementoActual()`) e `IAgregado` (`crearIterador(elementos)`), con dos iteradores concretos:
  - `IteradorBolsines`: recorre los bolsines en tránsito y resuelve en `comprobarFiltro()` el filtro por número de precinto y por CM destino.
  - `IteradorCambiosEstado`: recorre los cambios de estado de un bolsín y devuelve el vigente.
  - Las realizaciones `GestorConsultarSeguimientoBolsines ⇢ IAgregado`, `Bolsin ⇢ IAgregado`, `Bolsin ⇢ IIterador` y `CambioEstadoBolsin ⇢ IIterador` se declaran tal como figuran en los diagramas del RCU36.
- **Adapter** (paquete `servicio`): `InterfazGPS.obtenerDatosLocalizacion()` como frontera común y un adaptador por modelo de GPS Tracker (`Xtr4500LAdapter`, `NavTrackQx7AAdapter`, `GeoPulseMtr900Adapter`), que normalizan a una misma ubicación los tres formatos del ERS. El correo y el mapa siguen el mismo criterio de frontera (`InterfazCUNotificarUbicacionBolsin`, `InterfazGoogleMaps`).
- Los iteradores se crean y se consumen dentro de la transacción del gestor: nunca se recorre una colección JPA desasociada.
- Observer no forma parte de esta entrega; el ADR-004 quedó reemplazado por el ADR-005.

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
- Datos semilla idempotentes en `config/BootstrapData`: comisiones médicas, empleados, roles, usuarios, estados de bolsín y de remito, tipos de documento, y bolsines con sus remitos, documentaciones y cambios de estado.
- **Entidades mínimas de documentación:** además de las entidades que opera el CU (`Usuario`, `Rol`, `ComisionMedica`, `Empleado`, `Sesion`, `Estado`, `Bolsin`, `Remito`, `CambioEstadoBolsin`), el modelo incluye `Documentacion`, `DetalleRemito` y `TipoDocumento` con las relaciones `Documentacion → TipoDocumento`, `Documentacion → ComisionMedica` (origen), `DetalleRemito → Remito` y `DetalleRemito → Documentacion`. No tienen CU ni pantalla de alta: existen por el modelo de dominio y la semilla, y alimentan el detalle de la notificación al GCM (D-12 de la spec 001).
- La base local no se versiona; se recrea borrando `backend/data/`.
- Ver `docs/decisions/002-persistencia-h2-archivo.md`.

## Integraciones externas

| Integración | Implementación en el PPAI | Alternativa real |
| --- | --- | --- |
| Email al GCM | Spring Mail con SMTP configurable; en desarrollo, adaptador que registra el correo en el log. | Microsoft Graph / Outlook. |
| GPS Tracker | Simulador REST propio que implementa los tres modelos del ERS. | Dispositivo físico o servicio de geolocalización. |
| Mapas | Leaflet + OpenStreetMap. | Google Maps (requiere API key). |
| Power BI | Fuera de alcance de esta entrega. | Conexión directa a la base. |

Detalle y justificación: `docs/decisions/003-integraciones-externas.md`.

## Atributos de calidad

- **Seguridad:** sin credenciales en el código; contraseñas hasheadas y nunca devueltas; validación de entrada; CORS restringido al frontend local; permisos por rol en el gestor.
- **Fiabilidad:** transacciones por caso de uso; transiciones de estado validadas; datos semilla idempotentes.
- **Mantenibilidad:** capas con dependencias en un solo sentido, DTOs y tests de dominio sin Spring.
- **Trazabilidad:** historial de cambios de estado con empleado y fecha/hora.
- **Usabilidad:** mensajes en español, estados de carga/error/vacío y diseño responsive.

## Decisiones resueltas

Las decisiones que este documento dejaba pendientes quedaron cerradas por la spec `001-seguimiento-bolsines`. No queda ninguna pendiente.

| Decisión | Resolución | Registro |
| --- | --- | --- |
| Autenticación y sesión | Inicio de sesión mínimo con la entidad `Sesion` persistida y el identificador solo en memoria del navegador; sin JWT ni SSO corporativo. | D-7 de la spec 001; ADR-006 |
| Proveedor de mapas | Leaflet + OpenStreetMap en el frontend, sin clave de API; Google Maps queda como alternativa real. | D-4 de la spec 001; ADR-003 |
| GPS y correo | Simulados: simulador REST propio con los tres formatos del ERS y adaptador de correo que registra el mensaje en el log. | D-3 y D-4 de la spec 001; ADR-003 |
| Alcance del seguimiento | Solo los bolsines `Enviado` de la CM del usuario logueado; los recibidos y el histórico quedan fuera de alcance. | RF-010 a RF-013 de la spec 001 |
| Patrón GoF | Iterator como patrón de referencia y Adapter para los tres GPS; Observer fuera de esta entrega. | D-1 de la spec 001; ADR-005 (reemplaza el ADR-004) |
| Persistencia | H2 en archivo con JPA y datos semilla idempotentes. | ADR-002 |
