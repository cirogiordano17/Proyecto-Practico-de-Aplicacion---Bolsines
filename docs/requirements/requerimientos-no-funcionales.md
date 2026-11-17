# Requerimientos no funcionales

Del ERS 1.2 (sección 4.2), con la decisión de implementación para esta entrega académica.

| Nro. | NRF del ERS | Cómo se cumple en el PPAI |
| --- | --- | --- |
| 1 | **Tecnología web.** Todo el sistema debe desarrollarse con tecnología web. | Backend Spring Boot con API REST + frontend React servido por Vite. |
| 2 | **Alta disponibilidad.** Bases de datos espejadas para asegurar 7x24x365. | Fuera del alcance de la entrega local; se documenta como requisito de producción. La arquitectura no lo impide (JPA permite cambiar a PostgreSQL/MySQL espejado). |
| 3 | **Despliegue espejado en la nube.** Base de datos alojada en servidores Amazon. | Fuera del alcance local. En desarrollo se usa H2 en archivo; en producción se reemplaza por la base gestionada. |
| 4 | **Seguridad de usuarios.** Preservar la seguridad lógica de los datos y las transacciones; autenticación y permisos. | Validación de entrada, permisos por rol en el gestor y credenciales por variables de entorno. El mecanismo de login se define en la spec. |
| 5 | **Envío de notificaciones por mail.** Notificar al recibir un bolsín y al consultar la ubicación, detallando la documentación. | Spring Mail con SMTP configurable; en desarrollo, adaptador que registra el correo. La interfaz permite simular Microsoft Graph. |
| 6 | **Dispositivo GPS Tracker.** Cada bolsín cuenta con un dispositivo que reporta coordenadas. | API de GPS provista por la cátedra con los tres modelos del ERS (`XTR-4500L`, `NavTrack QX-7A`, `GeoPulse MTR-900`), consumida con un adaptador por modelo (patrón Adapter, ADR-007). |
| 7 | **Visualización en el mapa.** El EB ve en un mapa la ubicación de los bolsines. | Leaflet + OpenStreetMap. El ERS menciona Google Maps; se evalúa con el tutor por la API key. |
| 8 | **Reportes y estadísticas con Power BI.** | Fuera del alcance de esta entrega. |

## Requisitos derivados

- **Rendimiento:** la consulta del CU 36 debe responder en menos de 2 segundos con hasta 100 bolsines en tránsito y un marcador por bolsín.
- **Disponibilidad de datos:** si el GPS falla, el mapa debe mostrar el error sin perder los bolsines ya cargados.
- **Usabilidad:** interfaz en español, responsive y con estados de carga, error y vacío.
- **Compatibilidad:** navegadores actuales (Chrome, Edge, Firefox) y resolución móvil desde 375 px.
- **Mantenibilidad:** tests de dominio con JUnit 5 y build de frontend sin warnings nuevos.
- **Seguridad:** sin secretos en el repositorio; CORS limitado al frontend local; los errores 500 no exponen detalles internos.
