# Reglas de negocio

Extraídas del ERS 1.2 (sección 2.2). Son la base de las máquinas de estados y de los tests de dominio.

## Empleados y permisos

- Los empleados usuarios del sistema deben estar asignados a una comisión médica con los permisos correspondientes para operar.
- Cada cambio de estado registra el empleado responsable.

## Identificación y contenido

- El bolsín se registra al momento de su armado y recibe un número secuencial y único.
- Un bolsín contiene documentación para una única CM destino.
- Un bolsín puede contener uno o más remitos; los remitos pueden generarse en distintos momentos.
- Para agregar un remito a un bolsín, el remito debe existir previamente.
- Si se envía documentación a distintas CM destino, se genera un remito por cada CM destino.
- Un bolsín se puede modificar quitando remitos completos (con toda su documentación) o agregando remitos.

## Precinto y cierre

- El bolsín se cierra cuando se le coloca un precinto y se registra su número.
- Si se reabre para agregar o quitar remitos, el precinto debe cambiarse por otro de número diferente y actualizarse en el sistema.

## Retiro y envío

- Al final de la jornada, el EB separa los bolsines cerrados porque el correo los retira a primera hora del día siguiente.
- Cuando el correo retira el bolsín, se actualizan:
  - bolsín: `Cerrado` → `Enviado`;
  - remitos: `En bolsín saliente` → `En bolsín enviado`;
  - documentación: `En bolsín saliente` → `En bolsín enviado`.

## Modificación y baja

- Mientras el bolsín está en la CM de origen (creado o cerrado) se puede eliminar o modificar.
- Un bolsín `Creado` o `Cerrado` puede darse de baja.
- Al quitar un remito de un bolsín, el remito vuelve a `Creado` y su documentación a `En remito`.
- Al agregar un remito a un bolsín, la documentación pasa a `En bolsín saliente`.
- Al eliminar un bolsín, la documentación de sus remitos vuelve a `En remito`.
- Un bolsín `Enviado` no se modifica, no se da de baja y no vuelve a `Cerrado`.

## Remitos

- Un remito puede cancelarse solo en estado `Creado`; en ese caso su documentación vuelve a `Registrada`.
- Al cancelar un remito, la documentación vuelve a `Registrada` hasta que se incorpore a un nuevo remito.
- Un remito dentro de un bolsín no se edita ni se cancela.

## Documentación

- Al registrarse, la documentación queda en `Registrada`.
- Al incluirse en un remito, pasa a `En remito`.
- Al agregarse el remito a un bolsín, pasa a `En bolsín saliente`.
- Al retirarse el bolsín, pasa a `En bolsín enviado`.

## Recepción en la CM destino

- Al registrar la recepción, el bolsín pasa a `Recibido en CM destino`.
- Si el contenido coincide con lo registrado, remitos y documentación pasan a `Recibido y aceptado`.
- Si no llega toda la documentación:
  - la documentación faltante queda `No recibida`;
  - se notifica a la CM origen para que vuelva a `Registrada` o se dé de baja;
  - el remito queda `Recibido y aceptado parcial`.
- Si la documentación no corresponde a la CM destino, se marca `Recibida y rechazada` y se devuelve al origen para asociarla a un nuevo remito.
- Si la CMC recibe documentación para un área interna, la documentación pasa a `Para redirigir` y el envío interno no se hace por bolsín.
- Cuando el área interna la recibe, la marca `Recibida y aceptada` o `Recibida y rechazada` según corresponda.

## Trazabilidad

- Se debe poder informar en todo momento el estado de cada documentación y de cada bolsín.
- Se debe saber qué empleado efectuó cada actualización.
- El historial de cambios es obligatorio; no se sobrescribe el estado sin registrar el cambio.
