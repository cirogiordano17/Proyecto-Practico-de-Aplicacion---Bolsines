# ADR-001 — Spring Boot en el backend y React + Vite + MUI en el frontend

- **Estado:** Accepted
- **Fecha:** 2026-11-13
- **Decisores:** equipo de desarrollo

## Contexto

El PPAI exige tecnología web, persistencia real y al menos un patrón GoF. El equipo ya desarrolló `DSI-PPAI-RedSismica` con Spring Boot 3, JPA, H2 archivo, Lombok y Observer, y tiene como referencia `DSI-PPAI-AdministracionDeCampos` con API REST, DTOs y frontend React + Vite + MUI. El caso de uso 36 necesita un mapa, filtros y formularios, lo que favorece un frontend con componentes.

## Opciones consideradas

1. **Spring Boot + React/Vite/MUI (elegida).** Ventajas: se reutiliza la estructura de RedSismica (entidades con lógica, gestor transaccional, Observer) y la capa web del ejemplo de la profesora; el frontend resuelve mapa, filtros y responsive con poco código. Desventajas: dos procesos y más configuración que una app de escritorio.
2. **Spring Boot + HTML/CSS/JS sin build.** Ventajas: menos herramientas. Desventajas: el mapa, los filtros y el estado del CU 36 se vuelven manuales y difíciles de mantener.
3. **Spring Boot + Swing (como RedSismica).** Ventajas: continuidad total. Desventajas: incumple el NRF de tecnología web.
4. **Django + React (como AdministracionDeCampos).** Ventajas: capa web ya probada. Desventajas: obliga a aprender un segundo backend y no aprovecha el modelo propio de RedSismica.

## Decisión

Se elige la opción 1:

- **Backend:** Java 17, Spring Boot 3.3, Spring Web, Spring Data JPA, Validation, Mail, H2 en archivo y Lombok.
- **Frontend:** React 18, Vite 5, MUI 5, Axios, Leaflet y dayjs.
- **Estructura backend:** `modelo`, `repositorio`, `gestor`, `api`, `patrones`, `servicio`, `config`.
- **Comunicación:** API REST con DTOs y CORS limitado a `http://localhost:5173`.

## Consecuencias

- Se gana: dominio Java reutilizable, API REST testeable, frontend con componentes y un mapa sencillo de integrar.
- Se pierde: simplicidad de un único proceso y algo de configuración inicial (dos servidores, proxy de Vite).
- Queda restringido: no se agregan frameworks, ORMs ni librerías de UI sin un ADR que los justifique.
- Las entidades JPA no se serializan: siempre se usan DTOs.

## Validación / seguimiento

- `mvn test` y `npm run build` pasan sin errores.
- El frontend funciona contra la API local y la consola no muestra errores.
- Si el tutor exige otra tecnología, se revisa este ADR antes de cambiarla.
