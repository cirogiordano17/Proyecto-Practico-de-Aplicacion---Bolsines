# ADR-006 — Inicio de sesión mínimo con la entidad `Sesion`

- **Estado:** Accepted
- **Fecha:** 2026-11-15
- **Decisores:** equipo de desarrollo

## Contexto

El CU 36 necesita saber **quién** consulta y **cuál es su comisión médica** para filtrar los bolsines y denegar el acceso a los roles que no operan el caso de uso (RF-001 a RF-009). El ERS exige autenticación y permisos, pero no impone un mecanismo. El sistema no tiene directorio corporativo, tenant ni credenciales reales a disposición, y la entrega exige persistencia real y que las contraseñas se guarden hasheadas (NRF-006). Además, el estado de negocio no puede vivir en el navegador y recargar la página no debe permitir seguir operando con una sesión que ya no está (RF-003, CL-013).

## Opciones consideradas

1. **Sesión persistida con la entidad `Sesion` e identificador solo en memoria (elegida).** El diagrama del RCU36 ya modela `Sesion` con `getUsuarioLogueado()`; se agregan solo la creación y el cierre (desviación documentada en la spec). No agrega dependencias ni infraestructura, deja evidencia persistida del acceso y permite demostrar CL-001 y A1 cambiando de usuario.
2. **JWT.** Descartada: obliga a firmar y rotar claves, a definir expiración y refresco, y a agregar una dependencia; además el token transportaría estado que el diagrama ya modela como entidad `Sesion` y complicaría el cierre de sesión (RF-005 exige registrar la fecha/hora de fin). Para una entrega académica no aporta nada que la sesión persistida no dé.
3. **SSO corporativo (Microsoft Entra / Google).** Descartada: requiere tenant, credenciales de aplicación y conectividad que el equipo no tiene; queda explícitamente fuera del alcance de la spec.
4. **Usuario fijo de demostración (sin login).** Descartada: no permite saber quién consulta, impide demostrar la denegación por rol (CL-001) y el flujo A1 cambiando de EB, y contradice la persistencia real que exige la entrega.

## Decisión

Se implementa un inicio de sesión mínimo:

- **Entidad `Sesion` persistida:** `id` UUID generado por el servidor, `fechaHoraInicio`, `fechaHoraFin` (nula mientras la sesión está activa) y el usuario asociado.
- **Credenciales:** se verifican contra `Usuario.password`, guardada **hasheada con PBKDF2WithHmacSHA256 del JDK y sal por usuario** (D-P1). No se agregan dependencias. Las credenciales de los datos semilla son de demostración y también se guardan hasheadas.
- **Identificador de sesión:** se entrega al iniciar sesión, viaja en el encabezado `X-Sesion-Id` y el frontend lo conserva **solo en memoria** (variable de módulo). No se usa `localStorage`, `sessionStorage` ni cookies.
- **Operaciones:** iniciar sesión, recuperar la sesión actual y cerrarla. Cerrar sesión registra `fechaHoraFin` y deja el identificador inválido para operaciones posteriores.
- **Sin expiración automática:** una sesión termina solo cuando el usuario la cierra; un identificador inexistente, cerrado o inválido se trata como "sin sesión" y la API responde 401.
- **Resolución de la CM:** en el gestor, desde `Sesion.getUsuarioLogueado()` y `Empleado.esTuCM()`; el navegador nunca envía ni elige la comisión médica.
- **Privacidad:** la contraseña no se devuelve en ninguna respuesta ni se escribe en el registro de la aplicación.

## Consecuencias

- **Se gana:** trazabilidad de quién consultó y cuándo, denegación por rol y por falta de asignación verificable, y ninguna dependencia nueva.
- **Se pierde:** recargar la página pierde la sesión y obliga a iniciar sesión de nuevo (CL-013), y la sesión no sobrevive al cierre de la pestaña. Es una consecuencia aceptada del requisito de no persistir estado en el navegador.
- **Queda restringido:** no hay expiración por inactividad, bloqueo por intentos fallidos, política de contraseñas, recuperación ni TLS. Por eso **este mecanismo no sirve para producción**: es un mínimo de demostración, y así queda declarado en la spec.
- Las sesiones cerradas quedan en la base como evidencia; en desarrollo no se purgan.
- El hashing es responsabilidad de un único componente (`PasswordHasher`), usado tanto por la semilla como por el login.

## Validación / seguimiento

- Tests de login **válido** e **inválido**: con credenciales incorrectas se responde con un mensaje genérico que no revela cuál dato falló y no se crea ninguna sesión (RF-002, CL-002).
- Test de **rol sin permiso**: un empleado ED inicia sesión correctamente y la consulta del CU se deniega sin llamar al GPS (RF-008, CL-001).
- Test de **sesión inválida o cerrada**: recuperar o usar un identificador inexistente o ya cerrado devuelve 401 y no datos parciales (RF-004, CL-012); cerrar sesión registra `fechaHoraFin` y el identificador deja de operar (RF-005).
- Test de **privacidad**: ninguna respuesta ni registro de la aplicación contiene la contraseña; el valor almacenado no coincide con el texto plano.
- Verificación manual del frontend: recargar pierde la sesión y no hay identificador en `localStorage`, `sessionStorage` ni cookies (RF-003, CL-013).
