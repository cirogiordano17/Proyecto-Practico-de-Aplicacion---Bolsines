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
                                                    │  @Transactional · Observer   │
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
| `patrones` | Implementaciones de patrones GoF (Observer, Adapter). | `modelo`. |
| `servicio` | Adaptadores de servicios externos (email, GPS, reportes) y simuladores. | `modelo`, configuración. |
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
3. La entidad valida la transición de estado y actualiza su historial (`CambioEstadoBolsin`, `CambioEstadoDocumentacion`).
4. Si corresponde, el gestor notifica a los observadores (por ejemplo, el envío de email).
5. El controller mapea el resultado a un DTO de respuesta o a un error HTTP con un mensaje en español.

### Manejo de errores

- Errores de negocio (transición inválida, bolsín inexistente, sin permiso): excepción de dominio y respuesta 400/404/409 con un mensaje claro.
- Errores de validación: 400 con el detalle de los campos.
- Errores inesperados: 500 sin filtrar detalles internos.
- El frontend muestra el mensaje del backend, no un texto genérico.

### Patrón GoF

- **Observer** para los cambios de estado que disparan notificaciones (por ejemplo, avisar al GCM destino). El gestor publica el evento y los observadores se registran al arrancar.
- **Adapter** para los tres modelos de GPS Tracker (`XTR-4500L`, `NavTrack QX-7A`, `GeoPulse MTR-900`): una interfaz común normaliza los tres formatos de respuesta.

El patrón principal debe acordarse con el tutor; ver `docs/decisions/004-patron-gof-observer.md`.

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
- Datos semilla idempotentes en `config/BootstrapData`: comisiones médicas, empleados, roles, estados, tipos de documento y bolsines de ejemplo en estado `Enviado`.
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

- **Seguridad:** sin credenciales en el código; validación de entrada; CORS restringido al frontend local; permisos por rol en el gestor.
- **Fiabilidad:** transacciones por caso de uso; transiciones de estado validadas; datos semilla idempotentes.
- **Mantenibilidad:** capas con dependencias en un solo sentido, DTOs y tests de dominio sin Spring.
- **Trazabilidad:** historial de cambios de estado con empleado y fecha/hora.
- **Usabilidad:** mensajes en español, estados de carga/error/vacío y diseño responsive.

## Decisiones abiertas

1. **Autenticación:** el ERS exige login y permisos; para el CU 36 se necesita saber la CM del usuario logueado. ¿Se implementa login con sesión, JWT o un usuario simulado en desarrollo? Debe cerrarlo la spec.
2. **Proveedor de mapas:** el ERS menciona Google Maps; Leaflet + OSM evita la API key. Confirmar con el tutor.
3. **Alcance del seguimiento:** ¿solo bolsines `Enviado` de la CM del usuario, como dice el CU 36, o también históricos? La spec debe fijarlo.
4. **Patrón GoF definitivo:** Observer es la propuesta; el tutor debe aprobarlo.
