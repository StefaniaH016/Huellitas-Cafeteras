package co.edu.uniquindio.huellitas.repository;

import co.edu.uniquindio.huellitas.entity.Mensaje;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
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

    /**
     * Obtiene mensajes de una conversación paginados, ordenados por fecha (más reciente al final).
     * Para M2.2: listado paginado del historial de mensajes.
     */
    Page<Mensaje> findByConversacionIdOrderByFechaAsc(Long conversacionId, Pageable pageable);

    /**
     * Obtiene mensajes nuevos desde un timestamp específico (para polling inteligente CA3).
     * Filtra mensajes con fecha > desdeTimestamp, ordenados por fecha ascendente.
     * Para M2.4: polling cada 10s que solo devuelve mensajes nuevos.
     */
    @Query("SELECT m FROM Mensaje m WHERE m.conversacion.id = :conversacionId AND m.fecha > :desdeTimestamp " +
           "ORDER BY m.fecha ASC")
    List<Mensaje> findNewMessagesSince(@Param("conversacionId") Long conversacionId, 
                                        @Param("desdeTimestamp") Instant desdeTimestamp);

    /**
     * M3: Cuenta mensajes no leídos en una conversación que fueron enviados por otro usuario.
     * Solo cuenta mensajes donde leido=false y usuario.id != usuarioId (no los propios).
     */
    @Query("SELECT COUNT(m) FROM Mensaje m WHERE m.conversacion.id = :conversacionId " +
           "AND m.leido = false AND m.usuario.id != :usuarioId")
    Long countNoLeidosByConversacion(@Param("conversacionId") Long conversacionId, 
                                      @Param("usuarioId") Long usuarioId);

    /**
     * M3: Cuenta total de mensajes no leídos de un usuario en todas sus conversaciones.
     * Solo cuenta mensajes donde leido=false y fueron enviados por otro usuario.
     * Usado por GET /v1/conversaciones/no-leidos para la insignia del menú.
     */
    @Query("SELECT COUNT(m) FROM Mensaje m JOIN m.conversacion c WHERE " +
           "(c.usuario1.id = :usuarioId OR c.usuario2.id = :usuarioId) " +
           "AND m.leido = false AND m.usuario.id != :usuarioId")
    Long countTotalNoLeidos(@Param("usuarioId") Long usuarioId);
}
