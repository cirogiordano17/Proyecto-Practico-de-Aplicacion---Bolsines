# ADR-002 — Persistencia con H2 en archivo y JPA

- **Estado:** Accepted
- **Fecha:** 2026-11-13
- **Decisores:** equipo de desarrollo

## Contexto

La entrega exige **persistencia real** y el ERS pide una base de datos espejada en Amazon. El equipo trabaja en Windows y necesita levantar el proyecto sin infraestructura externa ni credenciales. La aplicación debe conservar los datos entre reinicios.

## Opciones consideradas

1. **H2 en archivo + JPA (elegida).** Ventajas: persistencia real sin servidor, configuración mínima, se versiona el esquema con JPA y se puede migrar a PostgreSQL cambiando el datasource. Desventajas: no soporta concurrencia alta ni espejado.
2. **H2 en memoria.** Ventajas: arranque limpio y tests rápidos. Desventajas: no cumple "persistencia real"; se pierde todo al reiniciar.
3. **PostgreSQL o MySQL local.** Ventajas: más cercano a producción. Desventajas: requiere instalar y administrar un servidor; agrega fricción para corregir y evaluar.
4. **Base en la nube (Amazon RDS).** Ventajas: cumple el NRF. Desventajas: costo, credenciales y dependencia de red para una entrega académica.

## Decisión

Se elige H2 en archivo con JPA/Hibernate:

- URL `jdbc:h2:file:./data/bolsines;AUTO_SERVER=TRUE`.
- `spring.jpa.hibernate.ddl-auto=update` durante el desarrollo.
- Datos semilla idempotentes en `config/BootstrapData`.
- La carpeta `backend/data/` y los archivos `*.mv.db` se ignoran en git; la base se recrea borrando esa carpeta.

## Consecuencias

- Se gana: persistencia real, arranque sin instalación y migración sencilla a otra base cambiando el datasource.
- Se pierde: aislamiento y espejado de producción; `ddl-auto=update` no reemplaza migraciones formales.
- Queda restringido: los cambios de esquema deben mantener compatibilidad con los datos existentes; si se rompe, se documenta la migración.
- Los tests unitarios no usan la base real: se prueban las entidades y gestores con repositorios simulados. Los tests de integración usan H2 en memoria o el archivo de test.

## Validación / seguimiento

- Los datos sobreviven a un reinicio del backend.
- Borrar `backend/data/` y arrancar vuelve a dejar los datos semilla.
- Al cambiar de base, se revisa este ADR y se agrega la configuración por entorno.
