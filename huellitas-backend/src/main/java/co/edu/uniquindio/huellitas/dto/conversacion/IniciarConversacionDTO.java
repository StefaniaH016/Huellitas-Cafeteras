package co.edu.uniquindio.huellitas.dto.conversacion;

import jakarta.validation.constraints.NotNull;

/**
 * DTO para iniciar una conversación sobre un caso.
 * El usuario actual se infierne del contexto de autenticación.
 */
public record IniciarConversacionDTO(
        @NotNull(message = "El ID del caso es obligatorio")
        Long casoId
) {}
