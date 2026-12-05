package co.edu.uniquindio.huellitas.repository;

import co.edu.uniquindio.huellitas.entity.Mensaje;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MensajeRepository extends JpaRepository<Mensaje, Long> {

    /**
     * Lista todos los mensajes de una conversación, ordenados por fecha.
     */
    @Query("SELECT m FROM Mensaje m WHERE m.conversacion.id = :conversacionId ORDER BY m.fecha ASC")
    List<Mensaje> findByConversacion(@Param("conversacionId") Long conversacionId);

    /**
     * Obtiene el último mensaje de una conversación.
     */
    @Query("SELECT m FROM Mensaje m WHERE m.conversacion.id = :conversacionId " +
           "ORDER BY m.fecha DESC LIMIT 1")
    Mensaje findLastByConversacion(@Param("conversacionId") Long conversacionId);
}
