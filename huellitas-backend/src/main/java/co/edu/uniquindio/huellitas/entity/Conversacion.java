package co.edu.uniquindio.huellitas.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.List;

/**
 * Conversación entre dos usuarios sobre un caso específico.
 * Permite que reportante, fundación y veterinaria se comuniquen sin exponer contactos.
 */
@Entity
@Table(name = "conversaciones")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Conversacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Caso sobre el cual se conversa.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "caso_id", nullable = false)
    private Caso caso;

    /**
     * Primer usuario (típicamente el reportante).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id_1", nullable = false)
    private Usuario usuario1;

    /**
     * Segundo usuario (fundación o veterinaria).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id_2", nullable = false)
    private Usuario usuario2;

    /**
     * Fecha de creación de la conversación.
     */
    @Column(nullable = false, updatable = false)
    private Instant fechaCreacion;

    /**
     * Fecha de último mensaje (para ordenar conversaciones en el listado).
     */
    @Column(nullable = false)
    private Instant fechaUltimoMensaje;

    /**
     * Mensajes en esta conversación (relación one-to-many).
     */
    @OneToMany(mappedBy = "conversacion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Mensaje> mensajes;

    @PrePersist
    public void prePersist() {
        if (this.fechaCreacion == null) {
            this.fechaCreacion = Instant.now();
        }
        if (this.fechaUltimoMensaje == null) {
            this.fechaUltimoMensaje = Instant.now();
        }
    }
}
