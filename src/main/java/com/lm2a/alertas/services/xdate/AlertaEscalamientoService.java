package com.lm2a.alertas.services.xdate;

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
import com.lm2a.alertas.services.HierarchyService;
import com.lm2a.alertas.services.NotificacionService;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class AlertaEscalamientoService {
    
    @Autowired
    private AlertaRepository alertaRepository;
    
    @Autowired
    private TareaRepository tareaRepository;
    
    @Autowired
    private ConfiguracionEscalamientoRepository configRepository;
    
    @Autowired
    private HierarchyService hierarchyService;
    
    @Autowired
    private NotificacionService notificacionService;
    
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
    
    /**
     * Procesa tareas vencidas y escala alertas cuando es necesario
     * Este método debe ser ejecutado por un scheduler
     */
    @Transactional
    @Scheduled(fixedDelay = 60000) // Cada minuto
    public void procesarEscalamientos() {
        log.info("Iniciando proceso de escalamiento de alertas");
        
        LocalDateTime ahora = LocalDateTime.now();
        
        // Buscar tareas pendientes o en progreso
        List<Tarea> tareasPendientes = tareaRepository.findByEstadoIn(
            Arrays.asList(EstadoTarea.PENDIENTE, EstadoTarea.EN_PROGRESO)
        );
        
        for (Tarea tarea : tareasPendientes) {
            procesarTarea(tarea, ahora);
        }
    }

/*    //Version anterior, escalando por rol

    private void procesarTarea(Tarea tarea, LocalDateTime ahora) {
        ConfiguracionEscalamiento config = obtenerConfiguracion(tarea.getAsignadoA().getRol());
        
        if (config == null || !config.getActivo()) {
            return;
        }
        
        // Verificar si la tarea está vencida
        if (tarea.getFechaLimite().isBefore(ahora)) {
            manejarTareaVencida(tarea, config);
        } 
        // Verificar si está próxima a vencer
        else {
            verificarProximidadVencimiento(tarea, config, ahora);
        }
    }*/

    private void procesarTarea(Tarea tarea, LocalDateTime ahora) {
        // 1. Verificar si está próxima a vencer
        if (!tarea.getFechaLimite().isBefore(ahora)) {
            verificarProximidadVencimiento(tarea, ahora);
            return; // Aún no ha vencido
        }

        // 2. La tarea YA VENCIÓ
        log.info("Tarea {} vencida - procesando escalamiento", tarea.getId());

        // Verificar si ya tiene alertas de vencimiento
        Optional<Alerta> alertaVencimientoOpt = alertaRepository
                .findFirstByTareaAndTipoOrderByFechaCreacionDesc(
                        tarea,
                        TipoAlerta.TAREA_VENCIDA
                );

        if (alertaVencimientoOpt.isEmpty()) {
            // Primera vez: ESCALAR INMEDIATAMENTE
            crearAlertaVencimientoYEscalar(tarea);
        } else {
            // Ya escalada antes: verificar siguiente nivel
            procesarEscalamientoSecundario(tarea, alertaVencimientoOpt.get());
        }
    }

    private void manejarTareaVencida(Tarea tarea, ConfiguracionEscalamiento config) {
        // Obtener la última alerta de esta tarea
        Optional<Alerta> ultimaAlerta = alertaRepository
            .findTopByTareaOrderByNivelEscalamientoDesc(tarea);
        
        if (ultimaAlerta.isEmpty()) {
            // No hay alertas previas, crear una
            crearAlertaVencimiento(tarea, tarea.getAsignadoA(), 0, null);
            return;
        }
        
        Alerta alerta = ultimaAlerta.get();
        LocalDateTime tiempoEscalamiento = alerta.getFechaEnviada() != null 
            ? alerta.getFechaEnviada() 
            : alerta.getFechaCreacion();
        
        tiempoEscalamiento = tiempoEscalamiento.plusMinutes(config.getTiempoEscalamientoMinutos());
        
        // Verificar si es momento de escalar
        if (LocalDateTime.now().isAfter(tiempoEscalamiento) 
            && alerta.getEstado() != EstadoAlerta.ESCALADA) {
            
            escalarAlerta(tarea, alerta);
        }
    }
    
    @Transactional
    public void escalarAlerta(Tarea tarea, Alerta alertaAnterior) {
        log.info("Escalando alerta {} de tarea {}", alertaAnterior.getId(), tarea.getId());
        
        // Marcar alerta anterior como escalada
        alertaAnterior.setEstado(EstadoAlerta.ESCALADA);
        alertaRepository.save(alertaAnterior);
        
        // Obtener el siguiente nivel en la jerarquía
        Optional<Usuario> superiorOpt = hierarchyService
            .getSiguienteNivelEscalamiento(alertaAnterior.getDestinatario().getId());
        
        if (superiorOpt.isEmpty()) {
            log.warn("No hay superior para escalar la tarea {}", tarea.getId());
            return;
        }
        
        Usuario superior = superiorOpt.get();
        
        // Crear nueva alerta escalada
        Alerta nuevaAlerta = new Alerta();
        nuevaAlerta.setTarea(tarea);
        nuevaAlerta.setDestinatario(superior);
        nuevaAlerta.setTipo(TipoAlerta.TAREA_ESCALADA);
        nuevaAlerta.setEstado(EstadoAlerta.PENDIENTE);
        nuevaAlerta.setFechaCreacion(LocalDateTime.now());
        nuevaAlerta.setNivelEscalamiento(alertaAnterior.getNivelEscalamiento() + 1);
        nuevaAlerta.setAlertaPadre(alertaAnterior);
        nuevaAlerta.setMensaje(String.format(
            "ESCALAMIENTO NIVEL %d: La tarea '%s' asignada a %s está vencida desde %s",
            nuevaAlerta.getNivelEscalamiento(),
            tarea.getTitulo(),
            tarea.getAsignadoA().getNombre(),
            tarea.getFechaLimite().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ));
        
        nuevaAlerta = alertaRepository.save(nuevaAlerta);
        
        // Actualizar estado de la tarea
        tarea.setEstado(EstadoTarea.ESCALADA);
        tareaRepository.save(tarea);
        
        // Enviar notificación
        enviarAlerta(nuevaAlerta);
    }
    
    private void verificarProximidadVencimiento(Tarea tarea, ConfiguracionEscalamiento config, 
                                                LocalDateTime ahora) {
        LocalDateTime tiempoAlerta = tarea.getFechaLimite()
            .minusMinutes(config.getTiempoAlertaProximidadMinutos());
        
        if (ahora.isAfter(tiempoAlerta)) {
            // Verificar si ya se envió alerta de proximidad
            boolean yaEnviada = alertaRepository.existsByTareaAndTipo(
                tarea, TipoAlerta.TAREA_PROXIMA_VENCER
            );
            
            if (!yaEnviada) {
                crearAlertaProximidad(tarea);
            }
        }
    }
    
    private void crearAlertaProximidad(Tarea tarea) {
        Alerta alerta = new Alerta();
        alerta.setTarea(tarea);
        alerta.setDestinatario(tarea.getAsignadoA());
        alerta.setTipo(TipoAlerta.TAREA_PROXIMA_VENCER);
        alerta.setEstado(EstadoAlerta.PENDIENTE);
        alerta.setFechaCreacion(LocalDateTime.now());
        alerta.setNivelEscalamiento(0);
        alerta.setMensaje(String.format(
            "La tarea '%s' vence pronto: %s",
            tarea.getTitulo(),
            tarea.getFechaLimite().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ));
        
        alerta = alertaRepository.save(alerta);
        enviarAlerta(alerta);
    }
    
    private void crearAlertaVencimiento(Tarea tarea, Usuario destinatario,
                                       int nivelEscalamiento, Alerta alertaPadre) {
        Alerta alerta = new Alerta();
        alerta.setTarea(tarea);
        alerta.setDestinatario(destinatario);
        alerta.setTipo(TipoAlerta.TAREA_VENCIDA);
        alerta.setEstado(EstadoAlerta.PENDIENTE);
        alerta.setFechaCreacion(LocalDateTime.now());
        alerta.setNivelEscalamiento(nivelEscalamiento);
        alerta.setAlertaPadre(alertaPadre);
        alerta.setMensaje("La tarea '" + tarea.getTitulo() + "' está VENCIDA");
        
        alerta = alertaRepository.save(alerta);
        enviarAlerta(alerta);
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
    
    private ConfiguracionEscalamiento obtenerConfiguracion(Rol rol) {
        return configRepository.findByRolAplicableAndActivoTrue(rol)
            .orElse(null);
    }
    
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

    //--------------agregado en refactor xfecha------------------------

    @Transactional
    public void crearAlertaVencimientoYEscalar(Tarea tarea) {
        log.info("[ESCALAMIENTO INMEDIATO] Tarea {} vencida", tarea.getId());

        Usuario asignadoOriginal = tarea.getAsignadoA();

        // PASO 1: Alerta al asignado original
        Alerta alertaOriginal = new Alerta();
        alertaOriginal.setTarea(tarea);
        alertaOriginal.setDestinatario(asignadoOriginal);
        alertaOriginal.setTipo(TipoAlerta.TAREA_VENCIDA);
        alertaOriginal.setEstado(EstadoAlerta.ESCALADA);
        alertaOriginal.setFechaCreacion(LocalDateTime.now());
        alertaOriginal.setFechaEnviada(LocalDateTime.now());
        alertaOriginal.setNivelEscalamiento(0);
        alertaOriginal.setMensaje(String.format(
                "⚠️ Tu tarea '%s' ha vencido y se ha escalado a tu superior",
                tarea.getTitulo()
        ));

        alertaOriginal = alertaRepository.save(alertaOriginal);
        notificacionService.enviarNotificacion(alertaOriginal);

        // PASO 2: Obtener superior
        Optional<Usuario> superiorOpt = hierarchyService
                .getSuperiorInmediato(asignadoOriginal.getId());

        if (superiorOpt.isEmpty()) {
            log.warn("⚠️ No hay superior para escalar");
            tarea.setEstado(EstadoTarea.VENCIDA);
            tareaRepository.save(tarea);
            return;
        }

        Usuario superior = superiorOpt.get();

        // PASO 3: Crear alerta escalada INMEDIATAMENTE
        Alerta alertaEscalada = new Alerta();
        alertaEscalada.setTarea(tarea);
        alertaEscalada.setDestinatario(superior);
        alertaEscalada.setTipo(TipoAlerta.TAREA_ESCALADA);
        alertaEscalada.setEstado(EstadoAlerta.ENVIADA);
        alertaEscalada.setFechaCreacion(LocalDateTime.now());
        alertaEscalada.setFechaEnviada(LocalDateTime.now());
        alertaEscalada.setNivelEscalamiento(1);
        alertaEscalada.setAlertaPadre(alertaOriginal);
        alertaEscalada.setMensaje(String.format(
                "ESCALAMIENTO AUTOMÁTICO: Tarea '%s' de %s vencida el %s",
                tarea.getTitulo(),
                asignadoOriginal.getNombre(),
                tarea.getFechaLimite().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        ));

        alertaEscalada = alertaRepository.save(alertaEscalada);

        // PASO 4: Actualizar tarea
        tarea.setEstado(EstadoTarea.ESCALADA);
        tareaRepository.save(tarea);

        // PASO 5: Notificar al superior
        notificacionService.enviarNotificacion(alertaEscalada);

        log.info("✅ Escalado inmediatamente a {} (Rol {})",
                superior.getNombre(), superior.getRol());
    }


    private void procesarEscalamientoSecundario(Tarea tarea, Alerta ultimaAlerta) {
        ConfiguracionEscalamiento config = configRepository
                .findByRolAplicableAndActivoTrue(ultimaAlerta.getDestinatario().getRol())
                .orElse(null);

        if (config == null || !config.getActivo()) {
            return;
        }

        // Calcular tiempo de escalamiento
        LocalDateTime tiempoEscalamiento = ultimaAlerta.getFechaEnviada()
                .plusMinutes(config.getTiempoEscalamientoMinutos());

        LocalDateTime ahora = LocalDateTime.now();

        // ¿Ya pasó el tiempo?
        if (ahora.isAfter(tiempoEscalamiento) &&
                ultimaAlerta.getEstado() != EstadoAlerta.ESCALADA) {

            escalarAlerta(tarea, ultimaAlerta);
        }
    }



}