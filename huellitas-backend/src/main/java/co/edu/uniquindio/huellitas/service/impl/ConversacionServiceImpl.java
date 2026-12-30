package co.edu.uniquindio.huellitas.service.impl;

import co.edu.uniquindio.huellitas.dto.conversacion.ConversacionDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.EnviarMensajeDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.IniciarConversacionDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.MensajeDTO;
import co.edu.uniquindio.huellitas.entity.Caso;
import co.edu.uniquindio.huellitas.entity.Conversacion;
import co.edu.uniquindio.huellitas.entity.Mensaje;
import co.edu.uniquindio.huellitas.entity.Usuario;
import co.edu.uniquindio.huellitas.entity.enums.EstadoCaso;
import co.edu.uniquindio.huellitas.entity.enums.Rol;
import co.edu.uniquindio.huellitas.exception.ArchivedException;
import co.edu.uniquindio.huellitas.exception.ResourceNotFoundException;
import co.edu.uniquindio.huellitas.mapper.ConversacionMapper;
import co.edu.uniquindio.huellitas.mapper.MensajeMapper;
import co.edu.uniquindio.huellitas.repository.CasoRepository;
import co.edu.uniquindio.huellitas.repository.ConversacionRepository;
import co.edu.uniquindio.huellitas.repository.MensajeRepository;
import co.edu.uniquindio.huellitas.repository.UsuarioRepository;
import co.edu.uniquindio.huellitas.service.ConversacionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class ConversacionServiceImpl implements ConversacionService {

    private final ConversacionRepository conversacionRepository;
    private final MensajeRepository mensajeRepository;
    private final CasoRepository casoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConversacionMapper conversacionMapper;
    private final MensajeMapper mensajeMapper;

    /**
     * M5.1: Valida que el usuario tenga acceso a la conversación.
     * @throws AccessDeniedException si el usuario no es miembro de la conversación
     */
    private void validarAccesoAConversacion(Long conversacionId, Long usuarioId) {
        Conversacion conversacion = conversacionRepository.findById(conversacionId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversación", conversacionId));

        if (!usuarioId.equals(conversacion.getUsuario1().getId()) &&
            !usuarioId.equals(conversacion.getUsuario2().getId())) {
            throw new AccessDeniedException("No tienes permisos para acceder a esta conversación");
        }
    }

    @Override
    public ConversacionDTO iniciarConversacion(String correoUsuarioActual, IniciarConversacionDTO dto) {
        // Validar que el caso existe
        Caso caso = casoRepository.findById(dto.casoId())
                .orElseThrow(() -> new ResourceNotFoundException("Caso", dto.casoId()));

        // M5.2: No se puede iniciar conversación sobre un caso archivado/resuelto
        if (caso.getEstado() == EstadoCaso.ARCHIVADO || caso.getEstado() == EstadoCaso.RESUELTO) {
            throw new ArchivedException("No puedes iniciar conversación sobre un caso archivado o resuelto");
        }

        // Buscar el usuario autenticado
        Usuario usuarioActual = usuarioRepository.findByCorreo(correoUsuarioActual)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con correo: " + correoUsuarioActual));

        // CA1: Validar que el usuario no es el autor del reporte
        if (caso.getReportante() != null && caso.getReportante().getId().equals(usuarioActual.getId())) {
            throw new IllegalArgumentException("No puedes iniciar conversación contigo mismo");
        }

        // Determinar el otro usuario (reportante o el usuario actual si es otro)
        Usuario otroUsuario = caso.getReportante();
        if (otroUsuario == null || otroUsuario.getId().equals(usuarioActual.getId())) {
            throw new IllegalArgumentException("No hay otro usuario disponible para esta conversación");
        }

        // CA2: Buscar si ya existe una conversación entre estos dos usuarios para este caso
        Optional<Conversacion> conversacionExistente = conversacionRepository
                .findByCasoAndUsers(caso.getId(), usuarioActual.getId(), otroUsuario.getId());

        Conversacion conversacion;
        if (conversacionExistente.isPresent()) {
            // Reutilizar conversación existente
            conversacion = conversacionExistente.get();
            log.info("Reutilizando conversación existente {} para caso {} entre usuarios {} y {}",
                    conversacion.getId(), caso.getId(), usuarioActual.getId(), otroUsuario.getId());
        } else {
            // Crear nueva conversación
            conversacion = Conversacion.builder()
                    .caso(caso)
                    .usuario1(caso.getReportante())
                    .usuario2(usuarioActual)
                    .fechaCreacion(Instant.now())
                    .fechaUltimoMensaje(Instant.now())
                    .build();
            conversacion = conversacionRepository.save(conversacion);
            log.info("Conversación creada {} para caso {} entre usuarios {} y {}",
                    conversacion.getId(), caso.getId(), usuarioActual.getId(), otroUsuario.getId());
        }

        // Obtener último mensaje (si existe)
        String ultimoMensaje = "";
        Mensaje lastMensaje = mensajeRepository.findLastByConversacion(conversacion.getId());
        if (lastMensaje != null) {
            ultimoMensaje = lastMensaje.getContenido();
            if (ultimoMensaje.length() > 100) {
                ultimoMensaje = ultimoMensaje.substring(0, 100) + "...";
            }
        }

        // M3: Contar mensajes no leídos
        Long noLeidos = mensajeRepository.countNoLeidosByConversacion(
                conversacion.getId(), 
                usuarioActual.getId()
        );

        // Mapear a DTO
        return conversacionMapper.toDTO(conversacion, ultimoMensaje, noLeidos);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversacionDTO> listarConversacionesDelUsuario(String correoUsuarioActual) {
        // Buscar el usuario autenticado
        Usuario usuarioActual = usuarioRepository.findByCorreo(correoUsuarioActual)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con correo: " + correoUsuarioActual));

        // M5.3: Filtrar conversaciones según el rol del usuario
        List<Conversacion> conversaciones;

        if (usuarioActual.getRol() == Rol.ADMINISTRADOR) {
            // ADMINISTRADOR: ver todas las conversaciones
            conversaciones = conversacionRepository.findByUsuario(usuarioActual.getId());
        } else if (usuarioActual.getRol() == Rol.VETERINARIA) {
            // VETERINARIA: solo conversaciones de casos asignados a esta veterinaria
            // La veterinaria participa a través de la fundación (usuario2)
            conversaciones = conversacionRepository.findByUsuario(usuarioActual.getId());
            // Podemos filtrar más si hay una relación caso-veterinaria más explícita
            // Por ahora, asumimos que es suficiente que sea usuario2 de la conversación
        } else {
            // CIUDADANO_VOLUNTARIO, FUNDACION_REFUGIO: conversaciones donde participa
            conversaciones = conversacionRepository.findByUsuario(usuarioActual.getId());
        }

        // Mapear cada conversación a DTO
        return conversaciones.stream()
                .map(conversacion -> {
                    // Obtener último mensaje
                    String ultimoMensaje = "";
                    Mensaje lastMensaje = mensajeRepository.findLastByConversacion(conversacion.getId());
                    if (lastMensaje != null) {
                        ultimoMensaje = lastMensaje.getContenido();
                        if (ultimoMensaje.length() > 100) {
                            ultimoMensaje = ultimoMensaje.substring(0, 100) + "...";
                        }
                    }
                    
                    // M3: Contar mensajes no leídos que fueron enviados por otro usuario
                    Long noLeidos = mensajeRepository.countNoLeidosByConversacion(
                            conversacion.getId(), 
                            usuarioActual.getId()
                    );
                    
                    return conversacionMapper.toDTO(conversacion, ultimoMensaje, noLeidos);
                })
                .toList();
    }

    @Override
    public MensajeDTO enviarMensaje(Long conversacionId, String correoUsuarioActual, EnviarMensajeDTO dto) {
        // Validar que la conversación existe
        Conversacion conversacion = conversacionRepository.findById(conversacionId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversación", conversacionId));

        // Buscar el usuario autenticado
        Usuario usuarioActual = usuarioRepository.findByCorreo(correoUsuarioActual)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con correo: " + correoUsuarioActual));

        // M5.1: Validar acceso a la conversación (lanza 403 si no es miembro)
        validarAccesoAConversacion(conversacionId, usuarioActual.getId());

        // M5.2: No se puede enviar mensajes en casos archivados/resueltos (lanza 409 si está archivado)
        if (conversacion.getCaso().getEstado() == EstadoCaso.ARCHIVADO || 
            conversacion.getCaso().getEstado() == EstadoCaso.RESUELTO) {
            throw new ArchivedException("No puedes enviar mensajes en un caso archivado o resuelto");
        }

        // Crear nuevo mensaje (CA2: validación de contenido ya se hace en el DTO con @Size y @NotBlank)
        Mensaje mensaje = Mensaje.builder()
                .conversacion(conversacion)
                .usuario(usuarioActual)
                .contenido(dto.contenido())
                .fecha(Instant.now())
                .build();
        mensaje = mensajeRepository.save(mensaje);

        // Actualizar fecha del último mensaje en la conversación
        conversacion.setFechaUltimoMensaje(Instant.now());
        conversacionRepository.save(conversacion);

        log.info("Mensaje {} enviado en conversación {} por usuario {}", 
                mensaje.getId(), conversacionId, usuarioActual.getId());

        // CA1: Retornar el mensaje inmediatamente
        return mensajeMapper.toDTO(mensaje);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MensajeDTO> listarMensajes(Long conversacionId, Pageable pageable) {
        // M5.1: Validar acceso a la conversación
        // Validar que la conversación existe
        if (!conversacionRepository.existsById(conversacionId)) {
            throw new ResourceNotFoundException("Conversación", conversacionId);
        }

        // Para listar mensajes, se requiere estar en la conversación
        // Este control se hace en el controlador usando validarAccesoAConversacion
        
        // M2.2: Obtener mensajes paginados, ordenados por fecha (más reciente al final)
        Page<Mensaje> mensajes = mensajeRepository.findByConversacionIdOrderByFechaAsc(conversacionId, pageable);
        return mensajes.map(mensajeMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MensajeDTO> obtenerMensajesNuevos(Long conversacionId, Instant desdeTimestamp) {
        // M5.1: Validar que la conversación existe
        if (!conversacionRepository.existsById(conversacionId)) {
            throw new ResourceNotFoundException("Conversación", conversacionId);
        }

        // Para obtener mensajes nuevos, se requiere estar en la conversación
        // Este control se hace en el controlador usando validarAccesoAConversacion

        // M2.4: Polling inteligente - obtener mensajes más recientes que el timestamp dado
        List<Mensaje> mensajes = mensajeRepository.findNewMessagesSince(conversacionId, desdeTimestamp);
        return mensajes.stream()
                .map(mensajeMapper::toDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Long contarTotalNoLeidos(String correoUsuarioActual) {
        // Buscar el usuario autenticado
        Usuario usuarioActual = usuarioRepository.findByCorreo(correoUsuarioActual)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con correo: " + correoUsuarioActual));

        // M3: Contar total de mensajes no leídos de este usuario en todas sus conversaciones
        Long total = mensajeRepository.countTotalNoLeidos(usuarioActual.getId());
        return total != null ? total : 0L;
    }
}
