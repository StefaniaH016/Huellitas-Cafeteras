package co.edu.uniquindio.huellitas.dto.conversacion;

import java.time.Instant;

/**
 * DTO para retornar un mensaje en una conversación.
 * Incluye información del autor y fecha del mensaje.
 */
public record MensajeDTO(
        Long id,
        Long conversacionId,
        UsuarioBasicoDTO usuario,
        String contenido,
        Instant fecha
) {}
