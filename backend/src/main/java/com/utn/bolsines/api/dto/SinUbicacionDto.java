package com.utn.bolsines.api.dto;

/** Bolsín sin ubicación y su motivo (RF-017, RF-037, RF-038, CL-007, CL-008). */
public record SinUbicacionDto(int numeroBolsin, String motivo) {
}
