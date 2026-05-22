package com.lm2a.alertas.repositories;

import com.lm2a.alertas.entities.ConfiguracionEscalamiento;
import com.lm2a.alertas.entities.enums.Rol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// ==================== CONFIGURACION ESCALAMIENTO REPOSITORY ====================

@Repository
public interface ConfiguracionEscalamientoRepository
        extends JpaRepository<ConfiguracionEscalamiento, Long> {

    /**
     * Buscar configuración activa por rol
     */
    Optional<ConfiguracionEscalamiento> findByRolAplicableAndActivoTrue(Rol rol);

    /**
     * Buscar configuración por rol (activa o no)
     */
    Optional<ConfiguracionEscalamiento> findByRolAplicable(Rol rol);

    /**
     * Listar todas las configuraciones activas
     */
    List<ConfiguracionEscalamiento> findByActivoTrue();

    /**
     * Listar todas ordenadas por rol
     */
    @Query("SELECT c FROM ConfiguracionEscalamiento c ORDER BY " +
            "CASE c.rolAplicable " +
            "WHEN 'A' THEN 0 " +
            "WHEN 'B' THEN 1 " +
            "WHEN 'C' THEN 2 " +
            "WHEN 'D' THEN 3 " +
            "END")
    List<ConfiguracionEscalamiento> findAllOrderedByRol();
}