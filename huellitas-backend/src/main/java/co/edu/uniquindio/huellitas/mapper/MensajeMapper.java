package co.edu.uniquindio.huellitas.mapper;

import co.edu.uniquindio.huellitas.dto.conversacion.MensajeDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.UsuarioBasicoDTO;
import co.edu.uniquindio.huellitas.entity.Mensaje;
import co.edu.uniquindio.huellitas.entity.Usuario;
import org.springframework.stereotype.Component;

/**
 * Mapper para convertir entre entidades de Mensaje y DTOs.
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
                toUsuarioBasicoDTO(mensaje.getUsuario()),
                mensaje.getContenido(),
                mensaje.getFecha()
        );
    }

    private UsuarioBasicoDTO toUsuarioBasicoDTO(Usuario usuario) {
        if (usuario == null) {
            return null;
        }

        return new UsuarioBasicoDTO(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRol().name()
        );
    }
}
