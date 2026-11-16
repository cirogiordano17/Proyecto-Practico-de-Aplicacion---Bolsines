package com.utn.bolsines.api.dto;

/** Sesión autenticada que consume el frontend (RF-003, RF-007, RF-009). */
public record SesionResponse(String sesionId, String usuario, String rol, ComisionMedicaDto comisionMedica) {
}
