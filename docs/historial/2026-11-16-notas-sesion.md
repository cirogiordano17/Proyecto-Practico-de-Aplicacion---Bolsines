# Notas de sesión — 2026-11-16

Documento de apoyo para el usuario: resume el estado del proyecto, el diagnóstico de los tests en rojo y el plan para usar mejor el límite del asistente.

## 1. Punto de partida

- Se intentó hacer un commit de respaldo antes de seguir construyendo. **Ese commit todavía NO se hizo.**
- `MEMORY.md` está desactualizado: dice "131 tests verdes" y "no hay gestores", pero el compañero ya avanzó con T7 (gestores).
- Hoy `mvn test` en `backend/` da **181 tests, 2 fallos y 12 errores**, todos en los tests de T7.

## 2. Diagnóstico de los 14 tests rojos

### 12 errores: `UnfinishedStubbingException` (Mockito)

Archivo: `backend/src/test/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsinesTest.java`

Causa: el helper `catalogo()` crea un mock de `EstadoRepository` y lo stubbea dentro del propio helper (`lenient().when(...)`). Se lo llama desde `bolsinEnviado()` y `bolsinCerrado()`, que se usan como argumento de:

```java
when(bolsinRepository.findByOrigenCodigo("CMC")).thenReturn(semillaConBolsinesAjenos());
```

Mockito detecta stubbing anidado y falla.

Arreglo: crear **un solo mock compartido** de `EstadoRepository` en `preparar()`, con `findByNombreAndAmbito` devolviendo el `Estado` construido con los argumentos, y reutilizarlo en todos los helpers.

### 1 fallo: mensaje de éxito con el nombre en vez del código

Test: `notificaLaUbicacionAlGCMConLaDocumentacionDelBolsín` (línea ~396)

- Espera: `"Se informó la ubicación del bolsín 1001 al GCM de CMJ1."`
- Recibe: `"Se informó la ubicación del bolsín 1001 al GCM de Comisión Médica Jurisdiccional 1."`

`specs/001-seguimiento-bolsines/plan.md` (línea 287) fija el **código** de la CM en ese mensaje. Arreglo: en `GestorConsultarSeguimientoBolsines.informarEjecucionExitosa()` usar `getCodigo()` (null-safe). El nombre se mantiene en `DatosNotificacion` y en el log (el test línea ~404 espera el nombre completo).

### 1 fallo: test de contraseña que no mide lo que dice

Archivo: `GestorSesionTest.java`, test `elResultadoNuncaContieneLaContrasena` (línea ~205)

`assertFalse(resultado.toString().contains("CMC"))` falla porque la contraseña del fixture es literalmente `"CMC"` y el código de la comisión médica también es `"CMC"`. Arreglo: usar una contraseña única que no colisione con otros datos del fixture (p. ej. `"clave-eb-2026"`), hashearla con el `PasswordHasher` real y ajustar las aserciones para que verifiquen lo que el test declara.

### Extra: base H2 huérfana en la raíz

Hay `data/bolsines.mv.db` y `data/bolsines.lock.db` en la raíz del repo, sin ignorar. Nunca deben commitearse: agregar `/data/` al `.gitignore` (la regla `backend/data/` ya existe).

## 3. Por qué se agotó el cupo tan rápido

1. **Herramientas MCP en cada llamada.** Hay ~70 herramientas habilitadas (`lucid` 36, `chrome-devtools` 33, `context7` 2). Sus esquemas van en el prompt de todas las llamadas aunque no se usen: 4–8k tokens fijos por request.
2. **Los subagentes pagan contexto completo.** Cada uno arranca de cero, con todas las herramientas, el prompt de la tarea y sus propias lecturas.
3. **Salida de tests muy verbosa.** Cada `UnfinishedStubbingException` repite ~12 líneas de ayuda; los XML de surefire multiplican eso.
4. **Plan gratuito con cupo bajo y compartido.** Cambiar de un modelo free a otro free probablemente no alcance.

## 4. Plan para usar mejor el límite

### 4.1 Desactivar los MCP que no se usan

En `opencode.json` de la raíz, agregar `"enabled": false` a `lucid` y a `chrome-devtools`:

```jsonc
{
  "$schema": "https://opencode.ai/config.json",
  "mcp": {
    "lucid": {
      "type": "remote",
      "url": "https://mcp.lucid.app/mcp",
      "enabled": false
    },
    "chrome-devtools": {
      "type": "local",
      "command": ["npx", "-y", "chrome-devtools-mcp@latest", "--autoConnect"],
      "enabled": false
    },
    "context7": {
      "type": "remote",
      "url": "https://mcp.context7.com/mcp",
      "headers": {
        "CONTEXT7_API_KEY": "{env:CONTEXT7_API_KEY}"
      }
    }
  }
}
```

No hace falta reiniciar: OpenCode recarga el config al guardar (`/reload` para forzar). Volver a poner `"enabled": true` en `chrome-devtools` cuando llegue T10 y haya que verificar el frontend en móvil.

### 4.2 Elegir modelos baratos y no cambiarlos a mitad de sesión

| Modelo | Entrada /M | Salida /M | Cache read /M |
| --- | --- | --- | --- |
| `opencode/deepseek-v4.1-flash` | $0.30 | $1.20 | $0.006 |
| `opencode/gpt-6-luna` | $0.10 | $0.50 | $0.01 |
| `opencode/claude-haiku-5-5` | $0.10 | $0.50 | $0.01 |
| `opencode/qwen3.8-flash` | $0.15 | $0.47 | $0.016 |

Recomendación:
- Coordinador e @implementer: `opencode/deepseek-v4.1-flash` (versión paga, **no** la `-free`).
- @reviewer: `opencode/claude-haiku-5-5` o `opencode/gpt-6-luna`.
- Evitar en bucles agénticos: `claude-opus-5-5` ($4/$20) y `gpt-5.5-pro` ($30/$180).

Por qué no cambiar de modelo a mitad de sesión: la caché de prompt es por modelo; al cambiar se reprocesa todo el contexto a precio de entrada completa.

Por qué conviene una sesión larga: cache read a $0.006/M contra $0.30/M de entrada nueva (50 veces más barato). Los subagentes son caros y hay que reservarlos para implementación real.

### 4.3 Higiene al correr tests

```sh
mvn test > out.txt
grep "Tests run:" out.txt
```

y para iterar:

```sh
mvn test -Dtest=GestorSesionTest
```

No volcar los XML de `target/surefire-reports`.

## 5. Próximos pasos

1. Aplicar el cambio de `opencode.json` (desactivar `lucid` y `chrome-devtools`).
2. Cambiar a `opencode/deepseek-v4.1-flash` con `/models`.
3. Arreglar los 4 puntos del diagnóstico y dejar `mvn test` con 0 fallos y 0 errores.
4. Recién entonces, el commit de respaldo (el que se quería hacer al principio y sigue pendiente).
5. Actualizar `MEMORY.md`, que hoy no refleja T7.

## 6. Estado del repositorio

- Rama: `main`. Último commit: `0e980f3 docs: agregar documento de traspaso de la inicialización`.
- Sin commitear: T2 a T6 completas (modelo, repositorios, patrón Iterator, GPS) y T7 en curso (gestores, API, servicios).
- Archivos sin trackear destacados: `specs/001-seguimiento-bolsines/`, `docs/decisions/005-*`, `docs/decisions/006-*`, `backend/src/test/`, `backend/src/main/java/.../gestor/`.
- No commitear: `data/` de la raíz, `backend/data/`, `.env`.

## 7. Cierre de T7 (2026-11-16)

- `mvn test` en `backend/`: **181 tests, 0 fallos, 0 errores**.
- `catalogo()` ya no stubea dentro del argumento de `thenReturn`: los bolsines se construyen antes del `when` y el mock de `EstadoRepository` usa un `Answer` por constructor.
- `informarEjecucionExitosa()` usa el código de la CM (`CMJ1`); el nombre se mantiene en `DatosNotificacion` y en el log.
- `elResultadoNuncaContieneLaContrasena` usa una clave que no colisiona con el código de la CM y verifica que no aparezcan ni el texto plano ni el hash.
- T7 marcada como hecha en `tasks.md`; próximo paso: T8.
