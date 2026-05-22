package com.lm2a.alertas.services;

import com.lm2a.alertas.dtos.TareaCreateDTO;
import com.lm2a.alertas.dtos.TareaDTO;
import com.lm2a.alertas.dtos.TareaEstadisticasDTO;
import com.lm2a.alertas.dtos.UsuarioSimpleDTO;
import com.lm2a.alertas.entities.Tarea;
import com.lm2a.alertas.entities.Usuario;
import com.lm2a.alertas.entities.enums.EstadoTarea;
import com.lm2a.alertas.repositories.TareaRepository;
import com.lm2a.alertas.repositories.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@Slf4j
public class TareaService {
    
    @Autowired
    private TareaRepository tareaRepository;
    
    @Autowired
    private UsuarioRepository usuarioRepository;
    
    @Autowired
    private HierarchyService hierarchyService;
    
    @Autowired
    private AlertaEscalamientoServiceInmediato alertaEscalamientoService;
    
    /**
     * Obtiene tareas visibles para el usuario según su jerarquía
     */
    public List<TareaDTO> obtenerTareasVisibles(Long usuarioId, EstadoTarea estado) {
        Set<Long> usuariosAccesibles = hierarchyService.getSubordinadosIds(usuarioId);
        
        if (estado != null) {
            List<Tarea> byAsignadoAIdInAndEstado = tareaRepository.findByAsignadoAIdInAndEstado(usuariosAccesibles, estado);

            List<TareaDTO> tareasDTO = byAsignadoAIdInAndEstado.stream()
                    .map(this::toDTO)
                    .toList();
            return tareasDTO;
        }

        List<Tarea> byAsignadoAIdIn = tareaRepository.findByAsignadoAIdIn(usuariosAccesibles);

        List<TareaDTO> tareasDTO = byAsignadoAIdIn.stream()
                .map(this::toDTO)
                .toList();

        return tareasDTO;
    }
    
    /**
     * Obtiene tareas escaladas que requieren atención del usuario
     */
    public List<TareaDTO> obtenerTareasEscaladas(Long usuarioId) {
        Set<Long> usuariosAccesibles = hierarchyService.getSubordinadosIds(usuarioId);


        List<Tarea> byAsignadoAIdInAndEstado = tareaRepository.findByAsignadoAIdInAndEstado(
                usuariosAccesibles,
                EstadoTarea.ESCALADA
        );

        List<TareaDTO> tareasDTO = byAsignadoAIdInAndEstado.stream()
                .map(this::toDTO)
                .toList();
        // Tareas escaladas que están asignadas a subordinados
        return tareasDTO;
    }
    
    /**
     * Crea una nueva tarea y envía alerta inicial
     */
    @Transactional
    public TareaDTO crearTarea(TareaCreateDTO dto, Long creadorId) {
        Usuario creador = usuarioRepository.findById(creadorId)
            .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));
        
        Usuario asignado = usuarioRepository.findById(dto.getAsignadoAId())
            .orElseThrow(() -> new EntityNotFoundException("Usuario asignado no encontrado"));
        
        // Verificar que el creador puede asignar tareas a este usuario
        if (!hierarchyService.puedeVerDatosDeUsuario(creadorId, asignado.getId())) {
            throw new SecurityException("No tienes permiso para asignar tareas a este usuario");
        }
        
        Tarea tarea = new Tarea();
        tarea.setTitulo(dto.getTitulo());
        tarea.setDescripcion(dto.getDescripcion());
        tarea.setAsignadoA(asignado);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        tarea.setFechaCreacion(LocalDateTime.now());
        tarea.setFechaLimite(dto.getFechaLimite());
        tarea.setEsCritica(dto.getEsCritica() != null ? dto.getEsCritica() : false);
        
        tarea = tareaRepository.save(tarea);
        
        // Crear alerta inicial
        alertaEscalamientoService.crearAlertaInicial(tarea);
        
        log.info("Tarea creada: {} asignada a {}", tarea.getId(), asignado.getNombre());

        return toDTO(tarea);

    }
    
    /**
     * Actualiza el estado de una tarea
     */
    @Transactional
    public TareaDTO actualizarEstado(Long tareaId, EstadoTarea nuevoEstado, Long usuarioId) {
        Tarea tarea = tareaRepository.findById(tareaId)
            .orElseThrow(() -> new EntityNotFoundException("Tarea no encontrada"));
        
        // Verificar permisos
        if (!puedeModificarTarea(usuarioId, tarea)) {
            throw new SecurityException("No tienes permiso para modificar esta tarea");
        }
        
        tarea.setEstado(nuevoEstado);
        
        if (nuevoEstado == EstadoTarea.COMPLETADA) {
            tarea.setFechaCompletada(LocalDateTime.now());
        }
        
        Tarea t = tareaRepository.save(tarea);
        return toDTO(t);
    }
    
    /**
     * Toma posesión de una tarea escalada
     */
    @Transactional
    public TareaDTO tomarPosesionTareaEscalada(Long tareaId, Long usuarioId) {
        Tarea tarea = tareaRepository.findById(tareaId)
            .orElseThrow(() -> new EntityNotFoundException("Tarea no encontrada"));
        
        if (tarea.getEstado() != EstadoTarea.ESCALADA) {
            throw new IllegalStateException("La tarea no está escalada");
        }
        
        Usuario usuario = usuarioRepository.findById(usuarioId)
            .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));
        
        // Verificar que el usuario tiene permiso (debe ser superior del asignado original)
        if (!hierarchyService.puedeVerDatosDeUsuario(usuarioId, tarea.getAsignadoA().getId())) {
            throw new SecurityException("No tienes permiso para tomar posesión de esta tarea");
        }
        
        // Cambiar asignación
        tarea.setAsignadoA(usuario);
        tarea.setEstado(EstadoTarea.EN_PROGRESO);
        
        log.info("Usuario {} tomó posesión de la tarea {}", usuario.getNombre(), tareaId);

        Tarea t = tareaRepository.save(tarea);
        
        return toDTO(t);
    }
    
    /**
     * Reasigna una tarea a otro subordinado
     */
    @Transactional
    public TareaDTO reasignarTarea(Long tareaId, Long nuevoAsignadoId, Long usuarioId) {
        Tarea tarea = tareaRepository.findById(tareaId)
            .orElseThrow(() -> new EntityNotFoundException("Tarea no encontrada"));
        
        Usuario nuevoAsignado = usuarioRepository.findById(nuevoAsignadoId)
            .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));
        
        // Verificar permisos: debe poder ver tanto la tarea actual como el nuevo asignado
        if (!puedeModificarTarea(usuarioId, tarea) || 
            !hierarchyService.puedeVerDatosDeUsuario(usuarioId, nuevoAsignadoId)) {
            throw new SecurityException("No tienes permiso para reasignar esta tarea");
        }
        
        tarea.setAsignadoA(nuevoAsignado);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        tarea = tareaRepository.save(tarea);
        
        // Crear nueva alerta para el nuevo asignado
        alertaEscalamientoService.crearAlertaInicial(tarea);
        
        log.info("Tarea {} reasignada a {}", tareaId, nuevoAsignado.getNombre());
        
        return toDTO(tarea);
    }
    
    /**
     * Obtiene detalles de una tarea si el usuario tiene permiso
     */
    @Transactional
    public TareaDTO obtenerTarea(Long tareaId, Long usuarioId) {
        Tarea tarea = tareaRepository.findById(tareaId)
            .orElseThrow(() -> new EntityNotFoundException("Tarea no encontrada"));
        
        if (!hierarchyService.puedeVerDatosDeUsuario(usuarioId, tarea.getAsignadoA().getId())) {
            throw new SecurityException("No tienes permiso para ver esta tarea");
        }
        
        return toDTO(tarea);
    }


    private TareaDTO toDTO(Tarea tarea) {
        return new TareaDTO(
                tarea.getId(),
                tarea.getTitulo(),
                tarea.getDescripcion(),
                new UsuarioSimpleDTO(
                        tarea.getAsignadoA().getId(),
                        tarea.getAsignadoA().getNombre(),
                        tarea.getAsignadoA().getRol()
                ),
                tarea.getEstado(),
                tarea.getFechaCreacion(),
                tarea.getFechaLimite(),
                tarea.getFechaCompletada(),
                tarea.getEsCritica()
        );
    }
    
    /**
     * Obtiene estadísticas de tareas para el dashboard
     */
    public TareaEstadisticasDTO obtenerEstadisticas(Long usuarioId) {
        Set<Long> usuariosAccesibles = hierarchyService.getSubordinadosIds(usuarioId);
        
        long totalTareas = tareaRepository.countByAsignadoAIdIn(usuariosAccesibles);
        long tareasPendientes = tareaRepository.countByAsignadoAIdInAndEstado(
            usuariosAccesibles, EstadoTarea.PENDIENTE
        );
        long tareasEnProgreso = tareaRepository.countByAsignadoAIdInAndEstado(
            usuariosAccesibles, EstadoTarea.EN_PROGRESO
        );
        long tareasCompletadas = tareaRepository.countByAsignadoAIdInAndEstado(
            usuariosAccesibles, EstadoTarea.COMPLETADA
        );
        long tareasVencidas = tareaRepository.countByAsignadoAIdInAndEstado(
            usuariosAccesibles, EstadoTarea.VENCIDA
        );
        long tareasEscaladas = tareaRepository.countByAsignadoAIdInAndEstado(
            usuariosAccesibles, EstadoTarea.ESCALADA
        );
        
        return new TareaEstadisticasDTO(
            totalTareas,
            tareasPendientes,
            tareasEnProgreso,
            tareasCompletadas,
            tareasVencidas,
            tareasEscaladas
        );
    }
    
    private boolean puedeModificarTarea(Long usuarioId, Tarea tarea) {
        // Puede modificar si es el asignado o un superior
        return tarea.getAsignadoA().getId().equals(usuarioId) ||
               hierarchyService.puedeVerDatosDeUsuario(usuarioId, tarea.getAsignadoA().getId());
    }
}



