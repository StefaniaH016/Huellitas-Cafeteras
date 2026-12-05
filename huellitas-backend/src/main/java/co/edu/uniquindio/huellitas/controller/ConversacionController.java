package co.edu.uniquindio.huellitas.controller;

import co.edu.uniquindio.huellitas.dto.conversacion.ConversacionDTO;
import co.edu.uniquindio.huellitas.dto.conversacion.IniciarConversacionDTO;
import co.edu.uniquindio.huellitas.service.ConversacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/v1/conversaciones", "/api/v1/conversaciones"})
@RequiredArgsConstructor
@Tag(name = "Conversaciones", description = "API para gestión de conversaciones entre usuarios sobre casos")
public class ConversacionController {

    private final ConversacionService conversacionService;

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
}
