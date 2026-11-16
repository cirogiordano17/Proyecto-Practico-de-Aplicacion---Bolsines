package com.utn.bolsines.api.dto;

/** Ubicación normalizada de un bolsín (RF-015, RF-019, RF-020, RF-048). */
public record UbicacionDto(int numeroBolsin, double latitud, double longitud, String fechaHoraActualizacion) {
}
