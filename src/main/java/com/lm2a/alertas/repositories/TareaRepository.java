package com.lm2a.alertas.repositories;

import com.lm2a.alertas.entities.Alerta;
import com.lm2a.alertas.entities.Tarea;
import com.lm2a.alertas.entities.enums.EstadoTarea;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface TareaRepository extends JpaRepository<Tarea, Long> {

    // El atributo "asignadoA" debe coincidir con el nombre del campo en tu entidad Tarea
    @EntityGraph(attributePaths = {"asignadoA", "asignadoA.superior"})
    List<Tarea> findByAsignadoAIdIn(Set<Long> usuarioIds);

    @EntityGraph(attributePaths = {"asignadoA"})
    List<Tarea> findByAsignadoAIdInAndEstado(Set<Long> usuarioIds, EstadoTarea estado);

    @EntityGraph(attributePaths = {"asignadoA"})
    List<Tarea> findByEstadoIn(List<EstadoTarea> estados);
    
    long countByAsignadoAIdIn(Set<Long> usuarioIds);
    
    long countByAsignadoAIdInAndEstado(Set<Long> usuarioIds, EstadoTarea estado);

    long countByEstado(EstadoTarea estado);

    @EntityGraph(attributePaths = {"asignadoA"})
    List<Tarea> findByFechaLimiteBetweenAndEstadoIn(
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin,
            List<EstadoTarea> estados
    );


}