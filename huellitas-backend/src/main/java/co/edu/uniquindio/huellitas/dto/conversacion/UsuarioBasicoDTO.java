package co.edu.uniquindio.huellitas.dto.conversacion;

/**
 * DTO con información básica de un usuario para usar en conversaciones.
 */
public record UsuarioBasicoDTO(
        Long id,
        String nombre,
        String correo,
        String rol
) {}
