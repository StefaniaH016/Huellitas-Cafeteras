package co.edu.uniquindio.huellitas.mapper;

import co.edu.uniquindio.huellitas.dto.conversacion.ConversacionDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.UsuarioBasicoDTO;
import co.edu.uniquindio.huellitas.entity.Conversacion;
import co.edu.uniquindio.huellitas.entity.Usuario;
import org.springframework.stereotype.Component;

/**
 * Mapper para convertir entre entidades de Conversación y DTOs.
 */
@Component
public class ConversacionMapper {

    public ConversacionDTO toDTO(Conversacion conversacion, String ultimoMensaje, Long noLeidos) {
        if (conversacion == null) {
            return null;
        }

        return new ConversacionDTO(
                conversacion.getId(),
                conversacion.getCaso().getId(),
                toUsuarioBasicoDTO(conversacion.getUsuario1()),
                toUsuarioBasicoDTO(conversacion.getUsuario2()),
                ultimoMensaje,
                conversacion.getFechaUltimoMensaje(),
                noLeidos != null ? noLeidos : 0L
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
