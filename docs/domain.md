# Modelo de dominio

Basado en `DocumentosBase/2026 DSI Bolsines Modelo de Dominio V 1-1.pdf` y en las reglas de negocio del ERS 1.2.

## Glosario

| Término | Significado |
| --- | --- |
| **EB** | Encargado de Bolsines. |
| **ED** | Encargado de Documentación. |
| **CM** | Comisión Médica. |
| **CMJ** | Comisión Médica Jurisdiccional (las delegaciones del interior). |
| **CMC** | Comisión Médica Central (sede en CABA). |
| **GCM** | Gerente de Comisión Médica. |
| **Bolsín** | Bolsa de tela precintada que transporta documentación entre organismos. Tiene número único y secuencial. |
| **Remito** | Documento que agrupa la documentación dirigida a una única CM destino. |
| **Precinto** | Precinto numerado que cierra el bolsín; su número es un entero. Si se reabre, se cambia por otro número. |
| **Documentación** | Expediente o pieza documental que se envía. |
| **Tipo de documento** | Clasificación de la documentación (parametrizable). |

## Entidades

| Entidad | Responsabilidad | Relaciones principales |
| --- | --- | --- |
| `Documentacion` | Pieza documental que se registra y se envía. Conoce su estado y su historial. | `TipoDocumento`, `ComisionMedica` origen, `Archivo`, `CambioEstadoDocumentacion`, `DetalleRemito`. |
| `Remito` | Agrupa documentación hacia una CM destino. Tiene número único y estado propio. | `DetalleRemito`, `ComisionMedica` destino, `Bolsin` (opcional), `CambioEstadoDocumentacion`. |
| `DetalleRemito` | Línea que vincula un remito con una documentación. | `Remito`, `Documentacion`. |
| `Bolsin` | Unidad de transporte. Tiene número secuencial, precinto, peso y estado. | `ComisionMedica` origen y destino, `Remito`, `Empleado` responsable, `CambioEstadoBolsin`. |
| `ComisionMedica` | Organismo que envía o recibe documentación. Puede ser CMC o CMJ. | `Provincia`, `Localidad`, `Empleado`, remitos y bolsines. |
| `Empleado` | Usuario del sistema, asignado a una CM y con un rol. | `Rol`, `ComisionMedica`; es responsable de cambios de estado. |
| `Rol` | Perfil y permisos del empleado (EB, ED, GCM, parametrizador). | `Empleado`. |
| `Estado` | Estado posible de un documento, remito o bolsín, con su ámbito. | — |
| `CambioEstadoDocumentacion` | Historial: estado anterior/nuevo, fecha/hora y empleado responsable. | `Documentacion`, `Estado`, `Empleado`. |
| `CambioEstadoBolsin` | Historial: estado anterior/nuevo, fecha/hora y empleado responsable. | `Bolsin`, `Estado`, `Empleado`. |
| `TipoDocumento` | Clasificación parametrizable de la documentación. | `Documentacion`. |
| `Archivo` | Archivo digital asociado a una documentación. | `Documentacion`. |
| `Provincia` | Provincia argentina. | `Localidad`, `ComisionMedica`. |
| `Localidad` | Localidad de una provincia. | `Provincia`, `ComisionMedica`. |

Reglas de modelado:

- `Estado` se comparte entre ámbitos (`Documentacion`, `Remito`, `Bolsin`); el ámbito evita mezclar transiciones.
- El historial de estados es la fuente de trazabilidad: nunca se actualiza un estado sin registrar el cambio.
- Las relaciones muchos-a-muchos se resuelven con entidades intermedias (`DetalleRemito`).

## Máquinas de estados

### Documentación (contexto; el grupo par es quien la implementa)

```
Registrada → En remito → En bolsín saliente → En bolsín enviado
                                                    ├→ Recibida y aceptada
                                                    ├→ No recibida → Registrada | De baja
                                                    ├→ Recibida y rechazada → Registrada
                                                    └→ Para redirigir → Recibida y aceptada | rechazada
```

| Desde | Hacia | Disparador |
| --- | --- | --- |
| Registrada | En remito | Se incluye en un remito. |
| En remito | Registrada | Se cancela el remito. |
| En remito | En bolsín saliente | El remito se agrega a un bolsín. |
| En bolsín saliente | En remito | Se quita el remito del bolsín. |
| En bolsín saliente | En bolsín enviado | El correo retira el bolsín. |
| En bolsín enviado | Recibida y aceptada | Recepción conforme. |
| En bolsín enviado | No recibida | Recepción parcial: no llegó. |
| En bolsín enviado | Recibida y rechazada | No corresponde a la CM destino. |
| En bolsín enviado | Para redirigir | La CMC la deriva a un área interna. |
| No recibida | Registrada / De baja | La CM origen decide reenviarla o darla de baja. |

### Remito (máquina asignada)

```
Creado → En bolsín saliente → En bolsín enviado
   │                                ├→ Recibido y aceptado
   │                                ├→ Recibido y aceptado parcial
   │                                └→ Recibido y rechazado
   └→ Cancelado
```

| Desde | Hacia | Disparador |
| --- | --- | --- |
| Creado | En bolsín saliente | Se agrega a un bolsín. |
| Creado | Cancelado | El ED cancela el remito (la documentación vuelve a `Registrada`). |
| En bolsín saliente | Creado | Se quita del bolsín. |
| En bolsín saliente | En bolsín enviado | El correo retira el bolsín. |
| En bolsín enviado | Recibido y aceptado | Recepción completa y conforme. |
| En bolsín enviado | Recibido y aceptado parcial | Faltó documentación. |
| En bolsín enviado | Recibido y rechazado | La documentación no corresponde al destino. |

### Bolsín (máquina asignada)

```
Creado → Cerrado → Enviado → Recibido en CM destino
   │         │
   └─────────┴→ De baja
```

| Desde | Hacia | Disparador |
| --- | --- | --- |
| Creado | Cerrado | Se coloca el precinto y se registra su número. |
| Cerrado | Creado | Se reabre el bolsín (exige cambiar el precinto). |
| Creado | De baja | Se elimina antes de enviarse. |
| Cerrado | De baja | Se elimina antes de que el correo lo retire. |
| Cerrado | Enviado | El correo retira el bolsín de la CM de origen. |
| Enviado | Recibido en CM destino | La CM destino registra la recepción. |

Transiciones prohibidas: un bolsín `Enviado` no se modifica, no se da de baja y no vuelve a `Cerrado`; un remito `Enviado` no se cancela; un remito dentro de un bolsín no se edita.

## Reglas transversales

- Un bolsín contiene documentación para una única CM destino y uno o más remitos.
- Un remito pertenece a una única CM destino y a lo sumo a un bolsín abierto.
- El número de bolsín es secuencial y único; el de precinto cambia si el bolsín se reabre.
- Todo cambio de estado registra empleado responsable y fecha/hora.
- Las fechas se manejan en hora local de Argentina (`America/Argentina/Buenos_Aires`).

El detalle funcional está en `docs/requirements/reglas-de-negocio.md`.
