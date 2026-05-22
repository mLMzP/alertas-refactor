package com.lm2a.alertas.repositories;

import com.lm2a.alertas.entities.Alerta;
import com.lm2a.alertas.entities.Tarea;
import com.lm2a.alertas.entities.enums.EstadoAlerta;
import com.lm2a.alertas.entities.enums.TipoAlerta;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    // 1. Añadimos el grafo para que al listar las alertas de un usuario ya traiga sus datos
    @EntityGraph(attributePaths = {"destinatario", "tarea"})
    List<Alerta> findByDestinatarioIdOrderByFechaCreacionDesc(Long usuarioId);

    // 2. Este es muy útil si las notificaciones se filtran por estado (ej. PENDIENTES)
    @EntityGraph(attributePaths = {"destinatario", "tarea"})
    List<Alerta> findByDestinatarioIdAndEstadoOrderByFechaCreacionDesc(
        Long usuarioId, EstadoAlerta estado);

    // 3. Esta opción carga la Alerta y el Destinatario en una sola consulta SQL
    @EntityGraph(attributePaths = {"destinatario", "tarea"})
    List<Alerta> findByDestinatarioIdAndEstadoIn(Long usuarioId, List<EstadoAlerta> estados);
    
    long countByDestinatarioIdAndEstadoIn(Long usuarioId, List<EstadoAlerta> estados);

    // 4. Si al escalar necesitas saber quién era el destinatario anterior
    @EntityGraph(attributePaths = {"destinatario", "tarea"})
    Optional<Alerta> findTopByTareaOrderByNivelEscalamientoDesc(Tarea tarea);
    
    boolean existsByTareaAndTipo(Tarea tarea, TipoAlerta tipo);

    //-------------Agregados para refactorizar AlertasxFecha

    /**
     * NUEVO: Buscar primera alerta por tarea y tipo
     */
    Optional<Alerta> findFirstByTareaAndTipoOrderByFechaCreacionDesc(
            Tarea tarea,
            TipoAlerta tipo
    );

    /**
     * NUEVO: Buscar la última alerta enviada de una tarea
     */
    @Query("SELECT a FROM Alerta a WHERE a.tarea = :tarea " +
            "AND a.estado IN ('ENVIADA', 'ESCALADA') " +
            "ORDER BY a.nivelEscalamiento DESC, a.fechaCreacion DESC")
    Optional<Alerta> findUltimaAlertaActiva(@Param("tarea") Tarea tarea);



}