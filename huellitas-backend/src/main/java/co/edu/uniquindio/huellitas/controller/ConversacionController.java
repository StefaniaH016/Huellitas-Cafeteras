package co.edu.uniquindio.huellitas.controller;

import co.edu.uniquindio.huellitas.dto.conversacion.*;
import co.edu.uniquindio.huellitas.repository.ConversacionRepository;
import co.edu.uniquindio.huellitas.repository.UsuarioRepository;
import co.edu.uniquindio.huellitas.service.ConversacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping({"/v1/conversaciones", "/api/v1/conversaciones"})
@RequiredArgsConstructor
@Tag(name = "Conversaciones", description = "API para gestión de conversaciones entre usuarios sobre casos")
public class ConversacionController {

    private final ConversacionService conversacionService;
    private final ConversacionRepository conversacionRepository;
    private final UsuarioRepository usuarioRepository;

    /**
     * HU-M1: Inicia una nueva conversación sobre un caso.
     * Si ya existe una conversación entre estos dos usuarios para este caso, la reutiliza.
     *
     * CA1: En el detalle de un caso aparece el botón "Contactar", EXCEPTO para el autor del reporte.
     * CA2: Si ya existe una conversación entre los dos usuarios para ese caso, se reutiliza y no se duplica.
     * CA3: No se puede iniciar conversación sobre un caso archivado (responde 409).
     *
     * @param correoUsuario correo del usuario autenticado (inyectado por Spring Security)
     * @param dto contiene el ID del caso sobre el cual iniciar la conversación
     * @return ConversacionDTO con la conversación creada o existente
     */
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Iniciar conversación sobre un caso", description = "Crea o reutiliza una conversación entre el usuario autenticado y el reportante")
    public ResponseEntity<ConversacionDTO> iniciarConversacion(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody IniciarConversacionDTO dto) {

        ConversacionDTO conversacion = conversacionService.iniciarConversacion(
                userDetails.getUsername(),
                dto
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(conversacion);
    }

    /**
     * Lista las conversaciones del usuario autenticado.
     * Retorna un listado de todas las conversaciones ordenadas por último mensaje (más reciente primero).
     * Útil para el menú/página de mensajería.
     *
     * @param userDetails usuario autenticado
     * @return List de ConversacionDTO ordenadas por fecha de último mensaje
     */
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Listar conversaciones del usuario", description = "Obtiene todas las conversaciones en las que participa el usuario autenticado")
    public ResponseEntity<List<ConversacionDTO>> listarConversaciones(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<ConversacionDTO> conversaciones = conversacionService.listarConversacionesDelUsuario(
                userDetails.getUsername()
        );

        return ResponseEntity.ok(conversaciones);
    }

    /**
     * M2.1: Envía un nuevo mensaje en una conversación.
     * CA1: El mensaje enviado aparece inmediatamente en la conversación.
     * CA2: Valida que el contenido no esté vacío y no exceda 1000 caracteres.
     *
     * @param conversacionId ID de la conversación
     * @param userDetails usuario autenticado
     * @param dto contiene el contenido del mensaje
     * @return MensajeDTO con el mensaje enviado
     */
    @PostMapping("/{conversacionId}/mensajes")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Enviar mensaje en una conversación", description = "Envía un nuevo mensaje de texto en una conversación existente")
    public ResponseEntity<MensajeDTO> enviarMensaje(
            @PathVariable Long conversacionId,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody EnviarMensajeDTO dto) {

        MensajeDTO mensaje = conversacionService.enviarMensaje(
                conversacionId,
                userDetails.getUsername(),
                dto
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(mensaje);
    }

    /**
     * M2.2: Obtiene los mensajes de una conversación paginados.
     * Retorna el historial ordenado por fecha (más reciente al final).
     * M5.1: Valida que el usuario sea participante en la conversación (403 si no).
     *
     * @param conversacionId ID de la conversación
     * @param userDetails usuario autenticado
     * @param pageable configuración de paginación
     * @return Page con los mensajes de la conversación
     */
    @GetMapping("/{conversacionId}/mensajes")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Listar mensajes de una conversación", description = "Obtiene el historial de mensajes paginados, ordenados por fecha")
    public ResponseEntity<Page<MensajeDTO>> listarMensajes(
            @PathVariable Long conversacionId,
            @AuthenticationPrincipal UserDetails userDetails,
            Pageable pageable) {

        // M5.1: Validar que el usuario es participante en la conversación
        var usuario = usuarioRepository.findByCorreo(userDetails.getUsername())
                .orElseThrow();
        var conversacion = conversacionRepository.findById(conversacionId)
                .orElseThrow();
        
        if (!usuario.getId().equals(conversacion.getUsuario1().getId()) &&
            !usuario.getId().equals(conversacion.getUsuario2().getId())) {
            throw new org.springframework.security.access.AccessDeniedException("No tienes acceso a esta conversación");
        }

        Page<MensajeDTO> mensajes = conversacionService.listarMensajes(conversacionId, pageable);
        return ResponseEntity.ok(mensajes);
    }

    /**
     * M2.4: Obtiene mensajes nuevos desde un timestamp específico (polling inteligente).
     * Usado por el frontend para CA3: obtener mensajes nuevos sin recargar la página.
     * El frontend polling cada ~10 segundos con ?desde={ultimoTimestamp}
     * M5.1: Valida que el usuario sea participante en la conversación (403 si no).
     *
     * @param conversacionId ID de la conversación
     * @param userDetails usuario autenticado
     * @param desde timestamp desde el cual buscar (unix milliseconds o ISO 8601)
     * @return List de MensajeDTO ordenados por fecha ascendente
     */
    @GetMapping("/{conversacionId}/mensajes/nuevos")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener mensajes nuevos (polling inteligente)", 
            description = "Retorna solo mensajes posteriores al timestamp indicado, para polling cada ~10 segundos")
    public ResponseEntity<List<MensajeDTO>> obtenerMensajesNuevos(
            @PathVariable Long conversacionId,
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam Instant desde) {

        // M5.1: Validar que el usuario es participante en la conversación
        var usuario = usuarioRepository.findByCorreo(userDetails.getUsername())
                .orElseThrow();
        var conversacion = conversacionRepository.findById(conversacionId)
                .orElseThrow();
        
        if (!usuario.getId().equals(conversacion.getUsuario1().getId()) &&
            !usuario.getId().equals(conversacion.getUsuario2().getId())) {
            throw new org.springframework.security.access.AccessDeniedException("No tienes acceso a esta conversación");
        }

        List<MensajeDTO> mensajes = conversacionService.obtenerMensajesNuevos(conversacionId, desde);
        return ResponseEntity.ok(mensajes);
    }

    /**
     * M3: Obtiene el total de mensajes no leídos del usuario en todas sus conversaciones.
     * Endpoint liviano usado por el menú para mostrar insignia de no leídos.
     * Solo cuenta mensajes donde leido=false y fueron enviados por otro usuario.
     *
     * @param userDetails usuario autenticado
     * @return NoLeidosDTO con el total de mensajes no leídos
     */
    @GetMapping("/no-leidos")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener total de mensajes no leídos", description = "Retorna el total de mensajes no leídos para la insignia del menú")
    public ResponseEntity<NoLeidosDTO> obtenerTotalNoLeidos(
            @AuthenticationPrincipal UserDetails userDetails) {

        Long total = conversacionService.contarTotalNoLeidos(userDetails.getUsername());
        return ResponseEntity.ok(new NoLeidosDTO(total));
    }
}
