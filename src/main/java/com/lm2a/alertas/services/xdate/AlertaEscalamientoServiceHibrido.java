package com.lm2a.alertas.services.xdate;// ==================== OPCIÓN 2: ESCALAMIENTO HÍBRIDO ====================

import com.lm2a.alertas.entities.Alerta;
import com.lm2a.alertas.entities.ConfiguracionEscalamiento;
import com.lm2a.alertas.entities.Tarea;
import com.lm2a.alertas.entities.enums.EstadoAlerta;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Combina ambos enfoques:
 * - Escalamiento inmediato al vencer
 * - Escalamientos posteriores con tiempo de espera
 */

// ==================== OPCIÓN 2: ESCALAMIENTO HÍBRIDO ====================

/**
 * Combina ambos enfoques:
 * - Escalamiento inmediato al vencer
 * - Escalamientos posteriores con tiempo de espera
 */

@Service
@Slf4j
public class AlertaEscalamientoServiceHibrido {

    @Transactional
    public void procesarTareaHibrido(Tarea tarea, LocalDateTime ahora) {

        if (!tarea.getFechaLimite().isBefore(ahora)) {
            // Aún no ha vencido
            verificarProximidadVencimiento(tarea, ahora);
            return;
        }

        // Obtener todas las alertas de esta tarea ordenadas por nivel
        List<Alerta> alertas = alertaRepository
                .findByTareaOrderByNivelEscalamientoDesc(tarea);

        if (alertas.isEmpty()) {
            // Primera vez que vence: ESCALAMIENTO INMEDIATO
            log.info("🔺 [INMEDIATO] Tarea {} vencida por primera vez", tarea.getId());
            crearAlertaVencimientoYEscalar(tarea);
        } else {
            // Ya fue escalada antes: usar tiempo de espera configurado
            Alerta ultimaAlerta = alertas.get(0);
            procesarEscalamientoConTiempo(tarea, ultimaAlerta);
        }
    }

    private void procesarEscalamientoConTiempo(Tarea tarea, Alerta ultimaAlerta) {
        // Obtener configuración según el rol del destinatario actual
        ConfiguracionEscalamiento config = configRepository
                .findByRolAplicableAndActivoTrue(ultimaAlerta.getDestinatario().getRol())
                .orElse(null);

        if (config == null || !config.getActivo()) {
            return;
        }

        // Solo escalar si ya pasó el tiempo configurado
        LocalDateTime tiempoEscalamiento = ultimaAlerta.getFechaEnviada()
                .plusMinutes(config.getTiempoEscalamientoMinutos());

        if (LocalDateTime.now().isAfter(tiempoEscalamiento) &&
                ultimaAlerta.getEstado() != EstadoAlerta.ESCALADA) {

            log.info("🔺 [CON TIEMPO] Escalando tarea {} a siguiente nivel", tarea.getId());
            escalarAlSiguienteNivel(tarea, ultimaAlerta);
        }
    }
}
