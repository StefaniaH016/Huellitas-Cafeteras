package co.edu.uniquindio.huellitas.dto.conversacion;

/**
 * M3: DTO para retornar el total de mensajes no leídos.
 * Usado por GET /v1/conversaciones/no-leidos para la insignia del menú.
 */
public record NoLeidosDTO(
        Long total
) {}
