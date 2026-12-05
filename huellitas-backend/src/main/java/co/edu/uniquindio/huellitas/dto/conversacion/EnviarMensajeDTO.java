package co.edu.uniquindio.huellitas.dto.conversacion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO para enviar un nuevo mensaje en una conversación.
 * Validación CA2: no puede estar vacío ni exceder 1000 caracteres.
 */
public record EnviarMensajeDTO(
        @NotBlank(message = "El contenido del mensaje no puede estar vacío")
        @Size(min = 1, max = 1000, message = "El mensaje debe tener entre 1 y 1000 caracteres")
        String contenido
) {}
