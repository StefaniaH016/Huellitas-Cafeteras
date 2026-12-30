package co.edu.uniquindio.huellitas.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Mensaje dentro de una conversación.
 * Almacena el contenido, autor y timestamp de cada mensaje.
 */
@Entity
@Table(name = "mensajes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Mensaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Conversación a la que pertenece este mensaje.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversacion_id", nullable = false)
    private Conversacion conversacion;

    /**
     * Usuario que envía el mensaje.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /**
     * Contenido del mensaje.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenido;

    /**
     * Fecha y hora del mensaje.
     */
    @Column(nullable = false, updatable = false)
    private Instant fecha;

    /**
     * M3: Indica si el mensaje ha sido leído.
     * Por defecto false. Se marca como leído en M4 vía PATCH /v1/conversaciones/{id}/leido
     */
    @Column(nullable = false)
    private Boolean leido = false;

    @PrePersist
    public void prePersist() {
        if (this.fecha == null) {
            this.fecha = Instant.now();
        }
        if (this.leido == null) {
            this.leido = false;
        }
    }
}
