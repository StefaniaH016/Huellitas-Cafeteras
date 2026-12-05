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

    @Override
    public ConversacionDTO iniciarConversacion(String correoUsuarioActual, IniciarConversacionDTO dto) {
        // Validar que el caso existe
        Caso caso = casoRepository.findById(dto.casoId())
                .orElseThrow(() -> new ResourceNotFoundException("Caso", dto.casoId()));

        // CA3: No se puede iniciar conversación sobre un caso archivado/resuelto
        if (caso.getEstado() == EstadoCaso.ARCHIVADO || caso.getEstado() == EstadoCaso.RESUELTO) {
            throw new IllegalStateException("No se puede iniciar conversación sobre un caso archivado o resuelto");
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

        // Mapear a DTO
        return conversacionMapper.toDTO(conversacion, ultimoMensaje);
    }

    @Override
    public MensajeDTO enviarMensaje(Long conversacionId, String correoUsuarioActual, EnviarMensajeDTO dto) {
        // Validar que la conversación existe
        Conversacion conversacion = conversacionRepository.findById(conversacionId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversación", conversacionId));

        // Buscar el usuario autenticado
        Usuario usuarioActual = usuarioRepository.findByCorreo(correoUsuarioActual)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con correo: " + correoUsuarioActual));

        // Validar que el usuario es parte de la conversación
        if (!usuarioActual.getId().equals(conversacion.getUsuario1().getId()) &&
            !usuarioActual.getId().equals(conversacion.getUsuario2().getId())) {
            throw new IllegalArgumentException("No tienes permisos para enviar mensajes en esta conversación");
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
        // Validar que la conversación existe
        if (!conversacionRepository.existsById(conversacionId)) {
            throw new ResourceNotFoundException("Conversación", conversacionId);
        }

        // M2.2: Obtener mensajes paginados, ordenados por fecha (más reciente al final)
        Page<Mensaje> mensajes = mensajeRepository.findByConversacionIdOrderByFechaAsc(conversacionId, pageable);
        return mensajes.map(mensajeMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MensajeDTO> obtenerMensajesNuevos(Long conversacionId, Instant desdeTimestamp) {
        // Validar que la conversación existe
        if (!conversacionRepository.existsById(conversacionId)) {
            throw new ResourceNotFoundException("Conversación", conversacionId);
        }

        // M2.4: Polling inteligente - obtener mensajes más recientes que el timestamp dado
        List<Mensaje> mensajes = mensajeRepository.findNewMessagesSince(conversacionId, desdeTimestamp);
        return mensajes.stream()
                .map(mensajeMapper::toDTO)
                .toList();
    }
}
