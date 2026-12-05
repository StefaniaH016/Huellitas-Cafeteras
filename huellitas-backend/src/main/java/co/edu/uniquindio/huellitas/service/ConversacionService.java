package co.edu.uniquindio.huellitas.service;

import co.edu.uniquindio.huellitas.dto.conversacion.ConversacionDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.IniciarConversacionDTO;

/**
 * Servicio para gestionar conversaciones entre usuarios sobre casos.
 */
public interface ConversacionService {

    /**
     * Inicia una nueva conversación entre el usuario autenticado y otro usuario sobre un caso.
     * Si ya existe una conversación entre estos dos usuarios para este caso, la reutiliza.
     *
     * CA1: No se puede iniciar conversación si el usuario es el autor del reporte.
     * CA3: No se puede iniciar conversación sobre un caso archivado.
     *
     * @param correoUsuarioActual correo del usuario autenticado
     * @param dto contiene el ID del caso
     * @return ConversacionDTO con la conversación creada o existente
     * @throws IllegalArgumentException si el usuario es el autor del reporte
     * @throws IllegalStateException si el caso está archivado
     * @throws ResourceNotFoundException si el caso no existe
     */
    ConversacionDTO iniciarConversacion(String correoUsuarioActual, IniciarConversacionDTO dto);
}
