package com.utn.bolsines.api.dto;

/** Resultado de la notificación al GCM destino (RF-031, RF-031b, RF-032, RF-048). */
public record NotificacionResponse(String destinatario, int numeroBolsin, String fechaHora, String mensaje) {
}
