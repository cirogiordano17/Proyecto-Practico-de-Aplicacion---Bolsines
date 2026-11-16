package com.utn.bolsines.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Confirmación del bolsín cuya ubicación se notifica (RF-028, RF-029, CL-015). */
public record NotificacionRequest(
        @NotNull(message = "El número de bolsín es obligatorio.")
        @Positive(message = "El número de bolsín debe ser mayor que cero.") Integer numeroBolsin) {
}
