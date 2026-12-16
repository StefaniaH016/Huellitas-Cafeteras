package co.edu.uniquindio.huellitas.service;

import co.edu.uniquindio.huellitas.dto.conversacion.EnviarMensajeDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.MensajeDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.UsuarioBasicoDTO;
import co.edu.uniquindio.huellitas.entity.Caso;
import co.edu.uniquindio.huellitas.entity.Conversacion;
import co.edu.uniquindio.huellitas.entity.Mensaje;
import co.edu.uniquindio.huellitas.entity.Usuario;
import co.edu.uniquindio.huellitas.entity.enums.EstadoCaso;
import co.edu.uniquindio.huellitas.entity.enums.Rol;
import co.edu.uniquindio.huellitas.exception.ResourceNotFoundException;
import co.edu.uniquindio.huellitas.mapper.MensajeMapper;
import co.edu.uniquindio.huellitas.repository.ConversacionRepository;
import co.edu.uniquindio.huellitas.repository.MensajeRepository;
import co.edu.uniquindio.huellitas.repository.UsuarioRepository;
import co.edu.uniquindio.huellitas.service.impl.ConversacionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * M2.5: Unit tests para ConversacionService - métodos de envío y listado de mensajes.
 * Cubre M2.1 (enviarMensaje), M2.2 (listarMensajes), y M2.4 (obtenerMensajesNuevos).
 */
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
@DisplayName("ConversacionService - Mensajes (M2.1, M2.2, M2.4)")
class ConversacionServiceMensajesImplTest {

    private ConversacionService conversacionService;

    @Mock
    private ConversacionRepository conversacionRepository;

    @Mock
    private MensajeRepository mensajeRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private MensajeMapper mensajeMapper;

    private Usuario usuario1;
    private Usuario usuario2;
    private Caso caso;
    private Conversacion conversacion;
    private Mensaje mensaje;

    @BeforeEach
    void setUp() {
        conversacionService = new ConversacionServiceImpl(
                conversacionRepository,
                mensajeRepository,
                null,
                usuarioRepository,
                null,
                mensajeMapper
        );

        // Setup test data
        usuario1 = Usuario.builder()
                .id(1L)
                .nombre("Usuario 1")
                .correo("usuario1@test.com")
                .rol(Rol.CIUDADANO_VOLUNTARIO)
                .build();

        usuario2 = Usuario.builder()
                .id(2L)
                .nombre("Usuario 2")
                .correo("usuario2@test.com")
                .rol(Rol.FUNDACION_REFUGIO)
                .build();

        caso = Caso.builder()
                .id(1L)
                .estado(EstadoCaso.REGISTRADO)
                .reportante(usuario1)
                .build();

        conversacion = Conversacion.builder()
                .id(1L)
                .caso(caso)
                .usuario1(usuario1)
                .usuario2(usuario2)
                .fechaCreacion(Instant.now())
                .fechaUltimoMensaje(Instant.now())
                .build();

        mensaje = Mensaje.builder()
                .id(1L)
                .conversacion(conversacion)
                .usuario(usuario1)
                .contenido("Hola, ¿cómo estás?")
                .fecha(Instant.now())
                .build();
    }

    // ==================== M2.1: enviarMensaje() Tests ====================

    @Test
    @DisplayName("M2.1: Enviar mensaje exitosamente")
    void testEnviarMensajeExitosamente() {
        // Given
        EnviarMensajeDTO dto = new EnviarMensajeDTO("Hola, ¿cómo estás?");
        when(conversacionRepository.findById(1L)).thenReturn(Optional.of(conversacion));
        when(usuarioRepository.findByCorreo("usuario1@test.com")).thenReturn(Optional.of(usuario1));
        when(mensajeRepository.save(any(Mensaje.class))).thenReturn(mensaje);

        co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO usuarioDTO = 
            new co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO(1L, "Usuario 1", "CIUDADANO_VOLUNTARIO");
        MensajeDTO esperadoDTO = new MensajeDTO(1L, 1L, usuarioDTO, "Hola, ¿cómo estás?", Instant.now());
        when(mensajeMapper.toDTO(mensaje)).thenReturn(esperadoDTO);

        // When
        MensajeDTO result = conversacionService.enviarMensaje(1L, "usuario1@test.com", dto);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals("Hola, ¿cómo estás?", result.contenido());
        verify(mensajeRepository).save(any(Mensaje.class));
        verify(conversacionRepository).save(conversacion);
    }

    @Test
    @DisplayName("M2.1: Rechazar mensaje si conversación no existe")
    void testEnviarMensajeConversacionNoExiste() {
        // Given
        EnviarMensajeDTO dto = new EnviarMensajeDTO("Hola");
        when(conversacionRepository.findById(999L)).thenReturn(Optional.empty());

        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            conversacionService.enviarMensaje(999L, "usuario1@test.com", dto);
        });
    }

    @Test
    @DisplayName("M2.1: Rechazar mensaje si usuario no es parte de la conversación")
    void testEnviarMensajeUsuarioNoAutorizado() {
        // Given
        Usuario usuario3 = Usuario.builder().id(3L).correo("usuario3@test.com").build();
        EnviarMensajeDTO dto = new EnviarMensajeDTO("Hola");
        when(conversacionRepository.findById(1L)).thenReturn(Optional.of(conversacion));
        when(usuarioRepository.findByCorreo("usuario3@test.com")).thenReturn(Optional.of(usuario3));

        // When/Then - M5.1: Debe lanzar AccessDeniedException (403) no IllegalArgumentException (400)
        assertThrows(AccessDeniedException.class, () -> {
            conversacionService.enviarMensaje(1L, "usuario3@test.com", dto);
        });
    }

    @Test
    @DisplayName("M2.1 CA1: Mensaje enviado aparece inmediatamente")
    void testMensajeApareceInmediatamente() {
        // Given
        EnviarMensajeDTO dto = new EnviarMensajeDTO("Mensaje inmediato");
        co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO usuarioDTO = 
            new co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO(1L, "Usuario 1", "CIUDADANO_VOLUNTARIO");
        MensajeDTO esperado = new MensajeDTO(1L, 1L, usuarioDTO, "Mensaje inmediato", Instant.now());

        when(conversacionRepository.findById(1L)).thenReturn(Optional.of(conversacion));
        when(usuarioRepository.findByCorreo("usuario1@test.com")).thenReturn(Optional.of(usuario1));
        when(mensajeRepository.save(any(Mensaje.class))).thenReturn(mensaje);
        when(mensajeMapper.toDTO(mensaje)).thenReturn(esperado);

        // When
        MensajeDTO result = conversacionService.enviarMensaje(1L, "usuario1@test.com", dto);

        // Then - Se retorna inmediatamente sin delay
        assertNotNull(result);
        assertEquals(esperado.contenido(), result.contenido());
    }

    // ==================== M2.2: listarMensajes() Tests ====================

    @Test
    @DisplayName("M2.2: Listar mensajes paginados exitosamente")
    void testListarMensajesPaginados() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        List<Mensaje> mensajes = new ArrayList<>();
        mensajes.add(mensaje);
        Page<Mensaje> page = new PageImpl<>(mensajes, pageable, 1);

        co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO usuarioDTO = 
            new co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO(1L, "Usuario 1", "CIUDADANO_VOLUNTARIO");
        MensajeDTO msgDTO = new MensajeDTO(1L, 1L, usuarioDTO, "Hola, ¿cómo estás?", Instant.now());

        when(conversacionRepository.existsById(1L)).thenReturn(true);
        when(mensajeRepository.findByConversacionIdOrderByFechaAsc(1L, pageable)).thenReturn(page);
        when(mensajeMapper.toDTO(mensaje)).thenReturn(msgDTO);

        // When
        Page<MensajeDTO> result = conversacionService.listarMensajes(1L, pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals("Hola, ¿cómo estás?", result.getContent().get(0).contenido());
    }

    @Test
    @DisplayName("M2.2: Rechazar si conversación no existe")
    void testListarMensajesConversacionNoExiste() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        when(conversacionRepository.existsById(999L)).thenReturn(false);

        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            conversacionService.listarMensajes(999L, pageable);
        });
    }

    @Test
    @DisplayName("M2.2: Listar mensajes vacío si no hay mensajes")
    void testListarMensajesVacio() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Mensaje> emptyPage = new PageImpl<>(new ArrayList<>(), pageable, 0);

        when(conversacionRepository.existsById(1L)).thenReturn(true);
        when(mensajeRepository.findByConversacionIdOrderByFechaAsc(1L, pageable)).thenReturn(emptyPage);

        // When
        Page<MensajeDTO> result = conversacionService.listarMensajes(1L, pageable);

        // Then
        assertNotNull(result);
        assertEquals(0, result.getContent().size());
        assertTrue(result.isEmpty());
    }

    // ==================== M2.4: obtenerMensajesNuevos() Tests ====================

    @Test
    @DisplayName("M2.4: Obtener mensajes nuevos desde timestamp")
    void testObtenerMensajesNuevos() {
        // Given
        Instant timestamp = Instant.now().minusSeconds(60);
        List<Mensaje> nuevos = new ArrayList<>();
        nuevos.add(mensaje);

        co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO usuarioDTO = 
            new co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO(1L, "Usuario 1", "CIUDADANO_VOLUNTARIO");
        MensajeDTO msgDTO = new MensajeDTO(1L, 1L, usuarioDTO, "Hola, ¿cómo estás?", Instant.now());

        when(conversacionRepository.existsById(1L)).thenReturn(true);
        when(mensajeRepository.findNewMessagesSince(1L, timestamp)).thenReturn(nuevos);
        when(mensajeMapper.toDTO(mensaje)).thenReturn(msgDTO);

        // When
        List<MensajeDTO> result = conversacionService.obtenerMensajesNuevos(1L, timestamp);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Hola, ¿cómo estás?", result.get(0).contenido());
    }

    @Test
    @DisplayName("M2.4 CA3: Polling inteligente - solo mensajes posteriores al timestamp")
    void testPollingInteligenteFiltraTimestamp() {
        // Given
        Instant timestamp = Instant.now().minusSeconds(30);

        Mensaje mensajeNuevo = Mensaje.builder()
                .id(2L)
                .conversacion(conversacion)
                .usuario(usuario2)
                .contenido("Respuesta nueva")
                .fecha(Instant.now().minusSeconds(10))
                .build();

        List<Mensaje> filtrados = new ArrayList<>();
        filtrados.add(mensajeNuevo);

        co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO usuarioDTO = 
            new co.edu.uniquindio.huellitas.dto.conversacion.UsuarioMensajeDTO(2L, "Usuario 2", "FUNDACION_REFUGIO");
        MensajeDTO msgDTO = new MensajeDTO(2L, 1L, usuarioDTO, "Respuesta nueva", Instant.now());

        when(conversacionRepository.existsById(1L)).thenReturn(true);
        when(mensajeRepository.findNewMessagesSince(1L, timestamp)).thenReturn(filtrados);
        when(mensajeMapper.toDTO(mensajeNuevo)).thenReturn(msgDTO);

        // When
        List<MensajeDTO> result = conversacionService.obtenerMensajesNuevos(1L, timestamp);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Respuesta nueva", result.get(0).contenido());
        verify(mensajeRepository).findNewMessagesSince(1L, timestamp);
    }

    @Test
    @DisplayName("M2.4: Retornar lista vacía si no hay mensajes nuevos")
    void testObtenerMensajesNuevosVacio() {
        // Given
        Instant timestamp = Instant.now();
        when(conversacionRepository.existsById(1L)).thenReturn(true);
        when(mensajeRepository.findNewMessagesSince(1L, timestamp)).thenReturn(new ArrayList<>());

        // When
        List<MensajeDTO> result = conversacionService.obtenerMensajesNuevos(1L, timestamp);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("M2.4: Rechazar si conversación no existe")
    void testObtenerMensajesNuevosConversacionNoExiste() {
        // Given
        Instant timestamp = Instant.now();
        when(conversacionRepository.existsById(999L)).thenReturn(false);

        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            conversacionService.obtenerMensajesNuevos(999L, timestamp);
        });
    }
}
