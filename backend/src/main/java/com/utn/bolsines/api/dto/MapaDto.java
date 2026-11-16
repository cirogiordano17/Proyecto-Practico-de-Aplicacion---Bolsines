package com.utn.bolsines.api.dto;

import java.util.List;

/** Parámetros de dibujo del mapa (RF-019, RF-020, RF-049). */
public record MapaDto(CentroDto centro, int zoom, List<MarcadorDto> marcadores) {

    /** Centro geográfico del conjunto de ubicaciones. */
    public record CentroDto(double latitud, double longitud) {
    }

    /** Marcador de un bolsín ubicado. */
    public record MarcadorDto(int numeroBolsin, double latitud, double longitud) {
    }
}
