package co.edu.uniquindio.huellitas.dto.conversacion;

/**
 * M5.CA2: DTO con información mínima del usuario para mensajes.
 * NO incluye correo ni teléfono para proteger información personal.
 */
public record UsuarioMensajeDTO(
        Long id,
        String nombre,
        String rol
) {}
