package co.edu.uniquindio.huellitas.service;

import co.edu.uniquindio.huellitas.dto.conversacion.ConversacionDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.EnviarMensajeDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.IniciarConversacionDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.MensajeDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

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

    /**
     * Lista todas las conversaciones en las que participa el usuario autenticado.
     * Ordenadas por fecha del último mensaje (más reciente primero).
     * Útil para página de conversaciones/mensajería.
     *
     * @param correoUsuarioActual correo del usuario autenticado
     * @return List de ConversacionDTO ordenadas por fechaUltimoMensaje DESC
     */
    List<ConversacionDTO> listarConversacionesDelUsuario(String correoUsuarioActual);

    /**
     * Envía un nuevo mensaje en una conversación (M2.1).
     * CA2: Valida que el contenido no esté vacío y no exceda 1000 caracteres.
     * CA1: Aparece inmediatamente en la conversación.
     *
     * @param conversacionId ID de la conversación
     * @param correoUsuarioActual correo del usuario autenticado
     * @param dto contiene el contenido del mensaje
     * @return MensajeDTO con el mensaje creado
     * @throws ResourceNotFoundException si la conversación no existe
     * @throws IllegalArgumentException si el usuario no es parte de la conversación
     */
    MensajeDTO enviarMensaje(Long conversacionId, String correoUsuarioActual, EnviarMensajeDTO dto);

    /**
     * Obtiene los mensajes de una conversación paginados (M2.2).
     * Retorna el historial ordenado por fecha (más reciente al final).
     *
     * @param conversacionId ID de la conversación
     * @param pageable configuración de paginación
     * @return Page con los mensajes de la conversación
     * @throws ResourceNotFoundException si la conversación no existe
     */
    Page<MensajeDTO> listarMensajes(Long conversacionId, Pageable pageable);

    /**
     * Obtiene mensajes nuevos desde un timestamp específico (para polling inteligente, M2.4).
     * Usado por el frontend para CA3: obtener mensajes nuevos cada ~10 segundos.
     *
     * @param conversacionId ID de la conversación
     * @param desdeTimestamp timestamp desde el cual buscar (típicamente el fecha del último mensaje visto)
     * @return List de MensajeDTO ordenados por fecha ascendente
     * @throws ResourceNotFoundException si la conversación no existe
     */
    List<MensajeDTO> obtenerMensajesNuevos(Long conversacionId, Instant desdeTimestamp);

    /**
     * M3: Obtiene el total de mensajes no leídos de un usuario en todas sus conversaciones.
     * Solo cuenta mensajes donde leido=false y fueron enviados por otro usuario (no sus propios).
     * Usado por el menú para mostrar insignia de no leídos.
     *
     * @param correoUsuarioActual correo del usuario autenticado
     * @return Long con el total de mensajes no leídos
     */
    Long contarTotalNoLeidos(String correoUsuarioActual);
}
