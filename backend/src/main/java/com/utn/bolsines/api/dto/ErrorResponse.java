package com.utn.bolsines.api.dto;

import java.util.List;

/** Cuerpo uniforme de error de la API (NRF-009). */
public record ErrorResponse(String codigo, String mensaje, List<String> detalles) {
}
