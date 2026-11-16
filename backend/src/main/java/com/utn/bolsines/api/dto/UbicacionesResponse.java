package com.utn.bolsines.api.dto;

import java.util.List;

/** Resultado de la consulta de ubicaciones (RF-018, RF-019, RF-037 a RF-039). */
public record UbicacionesResponse(List<UbicacionDto> ubicaciones, List<SinUbicacionDto> sinUbicacion,
                                  MapaDto mapa, String mensaje) {
}
