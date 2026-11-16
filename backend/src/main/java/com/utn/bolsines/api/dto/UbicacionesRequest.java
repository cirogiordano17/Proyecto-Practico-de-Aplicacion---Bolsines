package com.utn.bolsines.api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

/** Bolsines cuya ubicación se consulta; el reintento envía solo los fallidos (RF-014, RF-039). */
public record UbicacionesRequest(
        @NotEmpty(message = "Debe indicar al menos un bolsín para consultar su ubicación.")
        List<@NotNull(message = "El número de bolsín es obligatorio.")
                @Positive(message = "El número de bolsín debe ser mayor que cero.") Integer> numerosBolsines) {
}
