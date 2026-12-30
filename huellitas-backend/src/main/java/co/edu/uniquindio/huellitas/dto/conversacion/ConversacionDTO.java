package co.edu.uniquindio.huellitas.dto.conversacion;

import java.time.Instant;

/**
 * DTO para retornar una conversación con información básica.
 * M3: Incluye conteo de mensajes no leídos.
 */
public record ConversacionDTO(
        Long id,
        Long casoId,
        UsuarioBasicoDTO usuario1,
        UsuarioBasicoDTO usuario2,
        String ultimoMensaje,
        Instant fechaUltimoMensaje,
        Long noLeidos
) {}
