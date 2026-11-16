package com.utn.bolsines.api.dto;

import java.util.List;

/** Resultado de la consulta de bolsines en tránsito (RF-009, RF-013, RF-021 a RF-027). */
public record BolsinesResponse(ComisionMedicaDto cm, int total, int mostrados, FiltrosDto filtros,
                               List<ComisionMedicaDto> comisionesDestino, List<BolsinEnTransitoDto> bolsines,
                               String mensaje) {
}
