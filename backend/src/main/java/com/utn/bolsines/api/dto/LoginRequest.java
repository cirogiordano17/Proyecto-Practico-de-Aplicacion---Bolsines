package com.utn.bolsines.api.dto;

import jakarta.validation.constraints.NotBlank;

/** Credenciales del inicio de sesión (RF-001). */
public record LoginRequest(@NotBlank(message = "El usuario es obligatorio.") String usuario,
                           @NotBlank(message = "La contraseña es obligatoria.") String password) {
}
