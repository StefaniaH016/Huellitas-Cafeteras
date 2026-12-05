package co.edu.uniquindio.huellitas.service;

import co.edu.uniquindio.huellitas.dto.conversacion.IniciarConversacionDTO;
import co.edu.uniquindio.huellitas.entity.Caso;
import co.edu.uniquindio.huellitas.entity.Conversacion;
import co.edu.uniquindio.huellitas.entity.Mensaje;
import co.edu.uniquindio.huellitas.entity.Usuario;
import co.edu.uniquindio.huellitas.entity.enums.EstadoCaso;
import co.edu.uniquindio.huellitas.entity.enums.Rol;
import co.edu.uniquindio.huellitas.exception.ResourceNotFoundException;
import co.edu.uniquindio.huellitas.mapper.ConversacionMapper;
import co.edu.uniquindio.huellitas.repository.CasoRepository;
import co.edu.uniquindio.huellitas.repository.ConversacionRepository;
import co.edu.uniquindio.huellitas.repository.MensajeRepository;
import co.edu.uniquindio.huellitas.repository.UsuarioRepository;
import co.edu.uniquindio.huellitas.service.impl.ConversacionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversacionServiceImplTest {

    @Mock
    private ConversacionRepository conversacionRepository;
    @Mock
    private MensajeRepository mensajeRepository;
    @Mock
    private CasoRepository casoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private ConversacionMapper conversacionMapper;
    @Mock
    private co.edu.uniquindio.huellitas.mapper.MensajeMapper mensajeMapper;

    private ConversacionServiceImpl conversacionService;
    private Usuario reportante;
    private Usuario fundacion;
    private Caso caso;

    @BeforeEach
    void setUp() {
        conversacionService = new ConversacionServiceImpl(
                conversacionRepository,
                mensajeRepository,
                casoRepository,
                usuarioRepository,
                conversacionMapper,
                mensajeMapper
        );

        // Setup datos de prueba
        reportante = Usuario.builder()
                .id(1L)
                .nombre("Juan Reportante")
                .correo("juan@example.com")
                .rol(Rol.CIUDADANO_VOLUNTARIO)
                .build();

        fundacion = Usuario.builder()
                .id(2L)
                .nombre("Fundación Patitas")
                .correo("fundacion@example.com")
                .rol(Rol.FUNDACION_REFUGIO)
                .build();

        caso = Caso.builder()
                .id(1L)
                .descripcion("Perro perdido")
                .estado(EstadoCaso.REGISTRADO)
                .reportante(reportante)
                .build();
    }

    @Test
    void testIniciarConversacion_CreaNuevaConversacionExitosamente() {
        // Arrange
        IniciarConversacionDTO dto = new IniciarConversacionDTO(1L);
        Conversacion conversacionEsperada = Conversacion.builder()
                .id(1L)
                .caso(caso)
                .usuario1(reportante)
                .usuario2(fundacion)
                .fechaCreacion(Instant.now())
                .fechaUltimoMensaje(Instant.now())
                .build();

        var dtoEsperado = new co.edu.uniquindio.huellitas.dto.conversacion.ConversacionDTO(
                1L, 1L, null, null, "", Instant.now()
        );

        when(casoRepository.findById(1L)).thenReturn(Optional.of(caso));
        when(usuarioRepository.findByCorreo("fundacion@example.com")).thenReturn(Optional.of(fundacion));
        when(conversacionRepository.findByCasoAndUsers(1L, 2L, 1L)).thenReturn(Optional.empty());
        when(conversacionRepository.save(any(Conversacion.class))).thenReturn(conversacionEsperada);
        when(mensajeRepository.findLastByConversacion(1L)).thenReturn(null);
        when(conversacionMapper.toDTO(any(Conversacion.class), any(String.class))).thenReturn(dtoEsperado);

        // Act
        var resultado = conversacionService.iniciarConversacion("fundacion@example.com", dto);

        // Assert
        assertThat(resultado).isNotNull();
        assertThat(resultado.id()).isEqualTo(1L);
        assertThat(resultado.casoId()).isEqualTo(1L);
        verify(conversacionRepository).save(any(Conversacion.class));
    }

    @Test
    void testIniciarConversacion_ReutilizaConversacionExistente() {
        // Arrange
        IniciarConversacionDTO dto = new IniciarConversacionDTO(1L);
        Conversacion conversacionExistente = Conversacion.builder()
                .id(99L)
                .caso(caso)
                .usuario1(reportante)
                .usuario2(fundacion)
                .fechaCreacion(Instant.now())
                .fechaUltimoMensaje(Instant.now())
                .build();

        var dtoEsperado = new co.edu.uniquindio.huellitas.dto.conversacion.ConversacionDTO(
                99L, 1L, null, null, "", Instant.now()
        );

        when(casoRepository.findById(1L)).thenReturn(Optional.of(caso));
        when(usuarioRepository.findByCorreo("fundacion@example.com")).thenReturn(Optional.of(fundacion));
        when(conversacionRepository.findByCasoAndUsers(1L, 2L, 1L))
                .thenReturn(Optional.of(conversacionExistente));
        when(mensajeRepository.findLastByConversacion(99L)).thenReturn(null);
        when(conversacionMapper.toDTO(any(Conversacion.class), any(String.class))).thenReturn(dtoEsperado);

        // Act
        var resultado = conversacionService.iniciarConversacion("fundacion@example.com", dto);

        // Assert
        assertThat(resultado).isNotNull();
        assertThat(resultado.id()).isEqualTo(99L);
        // No debe crear nueva conversación, solo reutilizar
        verify(conversacionRepository, never()).save(any(Conversacion.class));
    }

    @Test
    void testIniciarConversacion_CA1_NoPermiteReportanteContactarseConsigoMismo() {
        // Arrange
        IniciarConversacionDTO dto = new IniciarConversacionDTO(1L);

        when(casoRepository.findById(1L)).thenReturn(Optional.of(caso));
        when(usuarioRepository.findByCorreo("juan@example.com")).thenReturn(Optional.of(reportante));

        // Act & Assert
        assertThatThrownBy(() -> conversacionService.iniciarConversacion("juan@example.com", dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No puedes iniciar conversación contigo mismo");
    }

    @Test
    void testIniciarConversacion_CA3_NoPermiteCasosArchivados() {
        // Arrange
        IniciarConversacionDTO dto = new IniciarConversacionDTO(1L);
        caso.setEstado(EstadoCaso.ARCHIVADO);

        when(casoRepository.findById(1L)).thenReturn(Optional.of(caso));
        // No es necesario mockear findByCorreo porque la excepción se lanza antes

        // Act & Assert
        assertThatThrownBy(() -> conversacionService.iniciarConversacion("fundacion@example.com", dto))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No se puede iniciar conversación sobre un caso archivado");
    }

    @Test
    void testIniciarConversacion_CA3_NoPermiteCasosResueltos() {
        // Arrange
        IniciarConversacionDTO dto = new IniciarConversacionDTO(1L);
        caso.setEstado(EstadoCaso.RESUELTO);

        when(casoRepository.findById(1L)).thenReturn(Optional.of(caso));
        // No es necesario mockear findByCorreo porque la excepción se lanza antes

        // Act & Assert
        assertThatThrownBy(() -> conversacionService.iniciarConversacion("fundacion@example.com", dto))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No se puede iniciar conversación sobre un caso archivado");
    }

    @Test
    void testIniciarConversacion_CasoNoExiste() {
        // Arrange
        IniciarConversacionDTO dto = new IniciarConversacionDTO(999L);

        when(casoRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> conversacionService.iniciarConversacion("fundacion@example.com", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Caso");
    }

    @Test
    void testIniciarConversacion_UsuarioNoExiste() {
        // Arrange
        IniciarConversacionDTO dto = new IniciarConversacionDTO(1L);

        when(casoRepository.findById(1L)).thenReturn(Optional.of(caso));
        when(usuarioRepository.findByCorreo("noexiste@example.com")).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> conversacionService.iniciarConversacion("noexiste@example.com", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Usuario no encontrado");
    }

    @Test
    void testIniciarConversacion_ConUltimoMensaje() {
        // Arrange
        IniciarConversacionDTO dto = new IniciarConversacionDTO(1L);
        Conversacion conversacionEsperada = Conversacion.builder()
                .id(1L)
                .caso(caso)
                .usuario1(reportante)
                .usuario2(fundacion)
                .build();

        Mensaje ultimoMensaje = Mensaje.builder()
                .id(1L)
                .contenido("Hola, esto es un mensaje de prueba muy largo que debe truncarse")
                .usuario(reportante)
                .fecha(Instant.now())
                .build();

        var dtoEsperado = new co.edu.uniquindio.huellitas.dto.conversacion.ConversacionDTO(
                1L, 1L, null, null, "Hola, esto es un mensaje de prueba muy largo que debe...", Instant.now()
        );

        when(casoRepository.findById(1L)).thenReturn(Optional.of(caso));
        when(usuarioRepository.findByCorreo("fundacion@example.com")).thenReturn(Optional.of(fundacion));
        when(conversacionRepository.findByCasoAndUsers(1L, 2L, 1L)).thenReturn(Optional.empty());
        when(conversacionRepository.save(any(Conversacion.class))).thenReturn(conversacionEsperada);
        when(mensajeRepository.findLastByConversacion(1L)).thenReturn(ultimoMensaje);
        when(conversacionMapper.toDTO(any(Conversacion.class), any(String.class))).thenReturn(dtoEsperado);

        // Act
        var resultado = conversacionService.iniciarConversacion("fundacion@example.com", dto);

        // Assert
        assertThat(resultado).isNotNull();
        // El mensaje debe estar truncado a 100 caracteres
        assertThat(resultado.ultimoMensaje()).contains("...");
    }

    @Test
    void testIniciarConversacion_ReportanteSinDefinirEnCaso() {
        // Arrange
        IniciarConversacionDTO dto = new IniciarConversacionDTO(1L);
        caso.setReportante(null);

        when(casoRepository.findById(1L)).thenReturn(Optional.of(caso));
        when(usuarioRepository.findByCorreo("fundacion@example.com")).thenReturn(Optional.of(fundacion));

        // Act & Assert
        assertThatThrownBy(() -> conversacionService.iniciarConversacion("fundacion@example.com", dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No hay otro usuario disponible");
    }
}
