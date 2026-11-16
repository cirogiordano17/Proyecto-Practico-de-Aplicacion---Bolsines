package com.utn.bolsines.api.dto;

/** Bolsín en tránsito del listado (RF-012, RF-020, RF-028). */
public record BolsinEnTransitoDto(int numeroBolsin, String numeroPrecinto, ComisionMedicaDto cmOrigen,
                                  ComisionMedicaDto cmDestino, String estado, String fechaHoraUltimoCambio) {
}
