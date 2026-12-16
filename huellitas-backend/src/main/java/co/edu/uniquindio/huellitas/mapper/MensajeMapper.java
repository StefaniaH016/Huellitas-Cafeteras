package co.edu.uniquindio.huellitas.mapper;

import co.edu.uniquindio.huellitas.dto.conversacion.MensajeDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO;
import co.edu.uniquindio.huellitas.entity.Mensaje;
import co.edu.uniquindio.huellitas.entity.Usuario;
import org.springframework.stereotype.Component;

/**
 * Mapper para convertir entre entidades de Mensaje y DTOs.
 * M5.CA2: Mapea usuario sin incluir correo ni teléfono.
 */
@Component
public class MensajeMapper {

    public MensajeDTO toDTO(Mensaje mensaje) {
        if (mensaje == null) {
            return null;
        }

        return new MensajeDTO(
                mensaje.getId(),
                mensaje.getConversacion().getId(),
                toUsuarioMensajeDTO(mensaje.getUsuario()),
                mensaje.getContenido(),
                mensaje.getFecha()
        );
    }

    private UsuarioMensajeDTO toUsuarioMensajeDTO(Usuario usuario) {
        if (usuario == null) {
            return null;
        }

        return new UsuarioMensajeDTO(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getRol().name()
        );
    }
}
