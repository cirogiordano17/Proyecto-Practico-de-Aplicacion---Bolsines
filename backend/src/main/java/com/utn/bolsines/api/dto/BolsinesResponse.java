package com.utn.bolsines.api.dto;

import java.util.List;

/**
 * Resultado de la consulta de bolsines en tránsito (RF-009, RF-013, RF-021 a
 * RF-027). La consulta inicial trae además las ubicaciones, los bolsines sin
 * ubicación y el mapa en la misma respuesta (D-26); al filtrar esos tres
 * campos vienen nulos y el frontend conserva los que ya tiene.
 */
public record BolsinesResponse(ComisionMedicaDto cm, int total, int mostrados, FiltrosDto filtros,
                               List<ComisionMedicaDto> comisionesDestino, List<BolsinEnTransitoDto> bolsines,
                               List<UbicacionDto> ubicaciones, List<SinUbicacionDto> sinUbicacion,
                               MapaDto mapa, String mensaje) {
}
