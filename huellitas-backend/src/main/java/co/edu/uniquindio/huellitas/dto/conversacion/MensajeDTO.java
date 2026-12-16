package co.edu.uniquindio.huellitas.dto.conversacion;

import java.time.Instant;

/**
 * DTO para retornar un mensaje en una conversación.
 * M5.CA2: Incluye información del autor SIN correo ni teléfono.
 */
public record MensajeDTO(
        Long id,
        Long conversacionId,
        UsuarioMensajeDTO usuario,
        String contenido,
        Instant fecha
) {}
