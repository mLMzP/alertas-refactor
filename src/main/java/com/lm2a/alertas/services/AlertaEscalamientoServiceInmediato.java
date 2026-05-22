package com.lm2a.alertas.services;// ==================== OPCIÓN 1: ESCALAMIENTO INMEDIATO AL VENCER ====================

// ==================== OPCIÓN 1: ESCALAMIENTO INMEDIATO AL VENCER ====================

import com.lm2a.alertas.entities.Alerta;
import com.lm2a.alertas.entities.ConfiguracionEscalamiento;
import com.lm2a.alertas.entities.Tarea;
import com.lm2a.alertas.entities.Usuario;
import com.lm2a.alertas.entities.enums.EstadoAlerta;
import com.lm2a.alertas.entities.enums.EstadoTarea;
import com.lm2a.alertas.entities.enums.Rol;
import com.lm2a.alertas.entities.enums.TipoAlerta;
import com.lm2a.alertas.repositories.AlertaRepository;
import com.lm2a.alertas.repositories.ConfiguracionEscalamientoRepository;
import com.lm2a.alertas.repositories.TareaRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * NUEVO FLUJO:
 *
 * Antes:
 *   Tarea vence → Espera 60 min → Escala
 *
 * Ahora:
 *   Tarea vence → Escala INMEDIATAMENTE
 */

@Service
@Slf4j
public class AlertaEscalamientoServiceInmediato {

    @Autowired
    private TareaRepository tareaRepository;

    @Autowired
    private AlertaRepository alertaRepository;

    @Autowired
    private ConfiguracionEscalamientoRepository configRepository;

    @Autowired
    private HierarchyService hierarchyService;

    @Autowired
    private NotificacionService notificacionService;

    /**
     * Procesa escalamientos cada minuto
     */
    @Transactional
    @Scheduled(fixedDelay = 60000)
    public void procesarEscalamientos() {
        log.info("[SCHEDULER] Procesando escalamientos automáticos");

        LocalDateTime ahora = LocalDateTime.now();

        // Buscar tareas pendientes o en progreso
        List<Tarea> tareasPendientes = tareaRepository.findByEstadoIn(
                Arrays.asList(EstadoTarea.PENDIENTE, EstadoTarea.EN_PROGRESO)
        );

        for (Tarea tarea : tareasPendientes) {
            procesarTarea(tarea, ahora);
        }
    }

    /**
     * CAMBIO PRINCIPAL: Procesar tarea con escalamiento inmediato
     */
    private void procesarTarea(Tarea tarea, LocalDateTime ahora) {
        // Obtener configuración del rol del asignado
        ConfiguracionEscalamiento config = obtenerConfiguracion(tarea.getAsignadoA().getRol());

        if (config == null || !config.getActivo()) {
            return; // No procesar si no hay configuración
        }

        // 1. Verificar si está próxima a vencer (alerta preventiva)
//        if (!tarea.getFechaLimite().isBefore(ahora)) {
//            verificarProximidadVencimiento(tarea, config, ahora);
//            return; // Aún no ha vencido
//        }

        // 2. La tarea YA VENCIÓ
        log.info("Tarea {} vencida - procesando escalamiento", tarea.getId());

        crearAlertaVencimientoYEscalar(tarea);

        // Verificar si ya tiene alertas de vencimiento
/*        Optional<Alerta> alertaVencimientoOpt = alertaRepository
                .findFirstByTareaAndTipoOrderByFechaCreacionDesc(
                        tarea,
                        TipoAlerta.TAREA_VENCIDA
                );

        if (alertaVencimientoOpt.isEmpty()) {
            // Primera vez que detectamos que está vencida
            // Crear alerta de vencimiento Y escalar inmediatamente
            crearAlertaVencimientoYEscalar(tarea);
        }
        else {
            // Ya existe alerta de vencimiento, verificar si debe escalar al siguiente nivel
            procesarEscalamientoSecundario(tarea, alertaVencimientoOpt.get());
        }*/
    }

    /**
     * NUEVO MÉTODO: Crear alerta de vencimiento y escalar inmediatamente
     */
    @Transactional
    public void crearAlertaVencimientoYEscalar(Tarea tarea) {
        log.info("[ESCALAMIENTO INMEDIATO] Tarea {} vencida, escalando a superior",
                tarea.getId());

        Usuario asignadoOriginal = tarea.getAsignadoA();

        // PASO 1: Crear alerta de vencimiento para el asignado original
        Alerta alertaOriginal = new Alerta();
        alertaOriginal.setTarea(tarea);
        alertaOriginal.setDestinatario(asignadoOriginal);
        alertaOriginal.setTipo(TipoAlerta.TAREA_VENCIDA);
        alertaOriginal.setEstado(EstadoAlerta.ESCALADA); // Ya marcada como escalada
        alertaOriginal.setFechaCreacion(LocalDateTime.now());
        alertaOriginal.setFechaEnviada(LocalDateTime.now());
        alertaOriginal.setNivelEscalamiento(0);
        alertaOriginal.setMensaje(String.format(
                "Tu tarea '%s' ha vencido y se ha escalado a tu superior",
                tarea.getTitulo()
        ));

        alertaOriginal = alertaRepository.save(alertaOriginal);

        // Notificar al asignado original que su tarea venció
        notificacionService.enviarNotificacion(alertaOriginal);

        // PASO 2: Obtener superior inmediato
        Optional<Usuario> superiorOpt = hierarchyService
                .getSuperiorInmediato(asignadoOriginal.getId());

        if (superiorOpt.isEmpty()) {
            log.warn("No hay superior para escalar tarea {}", tarea.getId());
            tarea.setEstado(EstadoTarea.VENCIDA);
            tareaRepository.save(tarea);
            return;
        }

        Usuario superior = superiorOpt.get();

        // PASO 3: Crear alerta escalada inmediatamente
        Alerta alertaEscalada = new Alerta();
        alertaEscalada.setTarea(tarea);
        alertaEscalada.setDestinatario(superior);
        alertaEscalada.setTipo(TipoAlerta.TAREA_ESCALADA);
        alertaEscalada.setEstado(EstadoAlerta.ENVIADA);
        alertaEscalada.setFechaCreacion(LocalDateTime.now());
        alertaEscalada.setFechaEnviada(LocalDateTime.now());
        alertaEscalada.setNivelEscalamiento(1); // Primer nivel de escalamiento
        alertaEscalada.setAlertaPadre(alertaOriginal);
        alertaEscalada.setMensaje(String.format(
                "ESCALAMIENTO AUTOMÁTICO: La tarea '%s' de %s ha vencido el %s",
                tarea.getTitulo(),
                asignadoOriginal.getNombre(),
                tarea.getFechaLimite().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ));

        alertaEscalada = alertaRepository.save(alertaEscalada);

        // PASO 4: Actualizar estado de tarea
        tarea.setEstado(EstadoTarea.ESCALADA);
        tareaRepository.save(tarea);

        // PASO 5: Enviar notificación al superior
        notificacionService.enviarNotificacion(alertaEscalada);

        log.info("Tarea {} escalada inmediatamente a {} (Rol {})",
                tarea.getId(), superior.getNombre(), superior.getRol());
    }

//    /**
//     * Procesar escalamientos secundarios (siguientes niveles)
//     */
//    private void procesarEscalamientoSecundario(Tarea tarea, Alerta ultimaAlerta) {
//        // Obtener configuración del destinatario actual
//        ConfiguracionEscalamiento config = configRepository
//                .findByRolAplicableAndActivoTrue(ultimaAlerta.getDestinatario().getRol())
//                .orElse(null);
//
//        if (config == null || !config.getActivo()) {
//            return; // No hay configuración o está inactiva
//        }
//
//        // Calcular tiempo de escalamiento
//        LocalDateTime tiempoEscalamiento = ultimaAlerta.getFechaEnviada()
//                .plusMinutes(config.getTiempoEscalamientoMinutos());
//
//        LocalDateTime ahora = LocalDateTime.now();
//
//        // ¿Ya pasó el tiempo?
//        if (ahora.isAfter(tiempoEscalamiento) &&
//                ultimaAlerta.getEstado() != EstadoAlerta.ESCALADA) {
//
//            // Escalar al siguiente nivel
//            escalarAlSiguienteNivel(tarea, ultimaAlerta);
//        }
//    }

    /**
     * Escalar al siguiente nivel en la jerarquía
     */
    @Transactional
    public void escalarAlSiguienteNivel(Tarea tarea, Alerta alertaAnterior) {
        log.info("[ESCALAMIENTO NIVEL {}] Tarea {}",
                alertaAnterior.getNivelEscalamiento() + 1, tarea.getId());

        // Marcar alerta anterior como escalada
        alertaAnterior.setEstado(EstadoAlerta.ESCALADA);
        alertaRepository.save(alertaAnterior);

        // Obtener superior
        Optional<Usuario> superiorOpt = hierarchyService
                .getSuperiorInmediato(alertaAnterior.getDestinatario().getId());

        if (superiorOpt.isEmpty()) {
            log.warn("⚠️ Nivel máximo alcanzado para tarea {}", tarea.getId());
            return;
        }

        Usuario superior = superiorOpt.get();

        // Crear nueva alerta escalada
        Alerta nuevaAlerta = new Alerta();
        nuevaAlerta.setTarea(tarea);
        nuevaAlerta.setDestinatario(superior);
        nuevaAlerta.setTipo(TipoAlerta.TAREA_ESCALADA);
        nuevaAlerta.setEstado(EstadoAlerta.ENVIADA);
        nuevaAlerta.setFechaCreacion(LocalDateTime.now());
        nuevaAlerta.setFechaEnviada(LocalDateTime.now());
        nuevaAlerta.setNivelEscalamiento(alertaAnterior.getNivelEscalamiento() + 1);
        nuevaAlerta.setAlertaPadre(alertaAnterior);
        nuevaAlerta.setMensaje(String.format(
                "🔺 ESCALAMIENTO NIVEL %d: Tarea '%s' de %s sin resolver",
                nuevaAlerta.getNivelEscalamiento(),
                tarea.getTitulo(),
                tarea.getAsignadoA().getNombre()
        ));

        nuevaAlerta = alertaRepository.save(nuevaAlerta);

        // Enviar notificación
        notificacionService.enviarNotificacion(nuevaAlerta);

        log.info("✅ Escalado a nivel {} - Destinatario: {} (Rol {})",
                nuevaAlerta.getNivelEscalamiento(),
                superior.getNombre(),
                superior.getRol());
    }



    /**
     * Verificar si está próxima a vencer (alerta preventiva)
     */
//    private void verificarProximidadVencimiento(Tarea tarea, LocalDateTime ahora) {
//        Usuario asignado = tarea.getAsignadoA();
//
//        ConfiguracionEscalamiento config = configRepository
//                .findByRolAplicableAndActivoTrue(asignado.getRol())
//                .orElse(null);
//
//        if (config == null) {
//            return;
//        }
//
//        // Calcular tiempo de alerta preventiva
//        LocalDateTime tiempoAlerta = tarea.getFechaLimite()
//                .minusMinutes(config.getTiempoAlertaProximidadMinutos());
//
//        if (ahora.isAfter(tiempoAlerta)) {
//            // Verificar si ya se envió esta alerta
//            boolean yaEnviada = alertaRepository.existsByTareaAndTipo(
//                    tarea,
//                    TipoAlerta.TAREA_PROXIMA_VENCER
//            );
//
//            if (!yaEnviada) {
//                crearAlertaProximidad(tarea);
//            }
//        }
//    }

    /**
     * Crear alerta de proximidad al vencimiento
     */
    private void crearAlertaProximidad(Tarea tarea) {
        Alerta alerta = new Alerta();
        alerta.setTarea(tarea);
        alerta.setDestinatario(tarea.getAsignadoA());
        alerta.setTipo(TipoAlerta.TAREA_PROXIMA_VENCER);
        alerta.setEstado(EstadoAlerta.ENVIADA);
        alerta.setFechaCreacion(LocalDateTime.now());
        alerta.setFechaEnviada(LocalDateTime.now());
        alerta.setNivelEscalamiento(0);

        long minutosRestantes = Duration.between(
                LocalDateTime.now(),
                tarea.getFechaLimite()
        ).toMinutes();

        alerta.setMensaje(String.format(
                "⏰ Tu tarea '%s' vence en %d minutos (%s)",
                tarea.getTitulo(),
                minutosRestantes,
                tarea.getFechaLimite().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ));

        alerta = alertaRepository.save(alerta);
        notificacionService.enviarNotificacion(alerta);

        log.info("⏰ Alerta de proximidad enviada para tarea {}", tarea.getId());
    }


    /**
     * Helper: Obtener configuración de escalamiento por rol
     */
    private ConfiguracionEscalamiento obtenerConfiguracion(Rol rol) {
        return configRepository.findByRolAplicableAndActivoTrue(rol)
                .orElse(null);
    }

    /**
     * Verificar si está próxima a vencer (alerta preventiva)
     */
//    private void verificarProximidadVencimiento(Tarea tarea, ConfiguracionEscalamiento config, LocalDateTime ahora) {
//        // Calcular tiempo de alerta preventiva
//        LocalDateTime tiempoAlerta = tarea.getFechaLimite()
//                .minusMinutes(config.getTiempoAlertaProximidadMinutos());
//
//        if (ahora.isAfter(tiempoAlerta)) {
//            // Verificar si ya se envió esta alerta
//            boolean yaEnviada = alertaRepository.existsByTareaAndTipo(
//                    tarea,
//                    TipoAlerta.TAREA_PROXIMA_VENCER
//            );
//
//            if (!yaEnviada) {
//                crearAlertaProximidad(tarea);
//            }
//        }
//    }

    /**
     * Marca una alerta como leída
     */
    @Transactional
    public void marcarAlertaComoLeida(Long alertaId, Long usuarioId) {
        Alerta alerta = alertaRepository.findById(alertaId)
                .orElseThrow(() -> new EntityNotFoundException("Alerta no encontrada"));

        // Verificar que el usuario tiene permiso
        if (!alerta.getDestinatario().getId().equals(usuarioId)) {
            throw new SecurityException("No tienes permiso para marcar esta alerta");
        }

        alerta.setEstado(EstadoAlerta.LEIDA);
        alerta.setFechaLeida(LocalDateTime.now());
        alertaRepository.save(alerta);
    }

    /**
     * Crea una alerta inicial cuando se asigna una tarea
     */
    @Transactional
    public Alerta crearAlertaInicial(Tarea tarea) {
        Alerta alerta = new Alerta();
        alerta.setTarea(tarea);
        alerta.setDestinatario(tarea.getAsignadoA());
        alerta.setTipo(TipoAlerta.TAREA_ASIGNADA);
        alerta.setEstado(EstadoAlerta.PENDIENTE);
        alerta.setFechaCreacion(LocalDateTime.now());
        alerta.setNivelEscalamiento(0);
        alerta.setMensaje("Se te ha asignado la tarea: " + tarea.getTitulo());

        alerta = alertaRepository.save(alerta);

        // Enviar notificación inmediata
        enviarAlerta(alerta);

        return alerta;
    }

    private void enviarAlerta(Alerta alerta) {
        try {
            notificacionService.enviarNotificacion(alerta);
            alerta.setEstado(EstadoAlerta.ENVIADA);
            alerta.setFechaEnviada(LocalDateTime.now());
            alertaRepository.save(alerta);
        } catch (Exception e) {
            log.error("Error al enviar alerta {}: {}", alerta.getId(), e.getMessage());
        }
    }
}
