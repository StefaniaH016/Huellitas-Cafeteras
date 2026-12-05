package co.edu.uniquindio.huellitas.repository;

import co.edu.uniquindio.huellitas.entity.Conversacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConversacionRepository extends JpaRepository<Conversacion, Long> {

    /**
     * Busca una conversación entre dos usuarios para un caso específico.
     * No importa el orden de los usuarios.
     */
    @Query("SELECT c FROM Conversacion c WHERE c.caso.id = :casoId " +
           "AND ((c.usuario1.id = :usuarioId1 AND c.usuario2.id = :usuarioId2) " +
           "OR (c.usuario1.id = :usuarioId2 AND c.usuario2.id = :usuarioId1))")
    Optional<Conversacion> findByCasoAndUsers(@Param("casoId") Long casoId,
                                              @Param("usuarioId1") Long usuarioId1,
                                              @Param("usuarioId2") Long usuarioId2);

    /**
     * Lista todas las conversaciones de un usuario, ordenadas por último mensaje.
     */
    @Query("SELECT c FROM Conversacion c WHERE c.usuario1.id = :usuarioId OR c.usuario2.id = :usuarioId " +
           "ORDER BY c.fechaUltimoMensaje DESC")
    List<Conversacion> findByUsuario(@Param("usuarioId") Long usuarioId);

    /**
     * Lista conversaciones de un usuario para un caso específico.
     */
    @Query("SELECT c FROM Conversacion c WHERE c.caso.id = :casoId " +
           "AND (c.usuario1.id = :usuarioId OR c.usuario2.id = :usuarioId)")
    List<Conversacion> findByCasoAndUsuario(@Param("casoId") Long casoId, @Param("usuarioId") Long usuarioId);
}
