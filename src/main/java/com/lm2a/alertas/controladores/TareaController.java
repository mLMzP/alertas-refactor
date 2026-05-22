package com.lm2a.alertas.controladores;

import com.lm2a.alertas.controladores.facades.AuthenticationFacade;
import com.lm2a.alertas.dtos.*;
import com.lm2a.alertas.entities.Tarea;
import com.lm2a.alertas.entities.enums.EstadoTarea;
import com.lm2a.alertas.services.TareaService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/tareas")
@Slf4j
public class TareaController {
    
    @Autowired
    private TareaService tareaService;
    
    @Autowired
    private AuthenticationFacade authFacade;
    
    /**
     * Obtiene todas las tareas visibles para el usuario
     */
    @Operation(summary = "(Todas las tareas del usuario)", description = "Obtiene todas las tareas visibles para el usuario que se ha logueado")
    @GetMapping
    public ResponseEntity<List<TareaDTO>> obtenerTareas(
            @RequestParam(required = false) EstadoTarea estado) {
        
        Long usuarioId = authFacade.getCurrentUserId();
        List<TareaDTO> tareas = tareaService.obtenerTareasVisibles(usuarioId, estado);
        
        return ResponseEntity.ok(tareas);
    }
    
    /**
     * Obtiene tareas escaladas que requieren atención
     */
    @Operation(summary = "(Todas las tareas escaladas del usuario)", description = "Obtiene todas las tareas escaladas del usuario que se ha logueado")
    @GetMapping("/escaladas")
    public ResponseEntity<List<TareaDTO>> obtenerTareasEscaladas() {
        Long usuarioId = authFacade.getCurrentUserId();
        List<TareaDTO> tareas = tareaService.obtenerTareasEscaladas(usuarioId);
        
        return ResponseEntity.ok(tareas);
    }
    
    /**
     * Obtiene una tarea específica
     */
    @Operation(summary = "(Obtiene una tarea especifica)", description = "Obtiene tareas por el Id de la tarea")
    @GetMapping("/{id}")
    public ResponseEntity<TareaDTO> obtenerTarea(@PathVariable Long id) {
        Long usuarioId = authFacade.getCurrentUserId();
        //Tarea tarea = tareaService.obtenerTarea(id, usuarioId);
        TareaDTO tDto = tareaService.obtenerTarea(id, usuarioId);
        return ResponseEntity.ok(tDto);
    }
    
    /**
     * Crea una nueva tarea
     */
    @Operation(summary = "(Crea una tarea para un usuario dado)", description = "Crea una tarea para un usuario dado a partir del json enviado")
    @PostMapping
    public ResponseEntity<TareaDTO> crearTarea(@RequestBody @Valid TareaCreateDTO dto) {
        Long usuarioId = authFacade.getCurrentUserId();
        TareaDTO tarea = tareaService.crearTarea(dto, usuarioId);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(tarea);
    }
    
    /**
     * Actualiza el estado de una tarea
     */
    @Operation(summary = "(Actualiza el estado de una tarea)", description = "Cambia el estado a: PENDIENTE, EN_PROGRESO, COMPLETADA, VENCIDA, ESCALADA")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<TareaDTO> actualizarEstado(
            @PathVariable Long id,
            @RequestBody EstadoTareaUpdateDTO dto) {
        
        Long usuarioId = authFacade.getCurrentUserId();
        TareaDTO tarea = tareaService.actualizarEstado(id, dto.getEstado(), usuarioId);
        
        return ResponseEntity.ok(tarea);
    }
    
    /**
     * Toma posesión de una tarea escalada
     */
    @Operation(summary = "(Toma posesión de una tarea escalada)", description = "El nuevo usuario toma posesion de la tarea que le fue escalada, debe ser superior jerarquico del usuario al que se escalo la tarea")
    @PostMapping("/{id}/tomar-posesion")
    public ResponseEntity<TareaDTO> tomarPosesion(@PathVariable Long id) {
        Long usuarioId = authFacade.getCurrentUserId();
        TareaDTO tarea = tareaService.tomarPosesionTareaEscalada(id, usuarioId);
        
        return ResponseEntity.ok(tarea);
    }
    
    /**
     * Reasigna una tarea a otro usuario
     */
    @Operation(summary = "(Reasignar una tarea a otro usuario)", description = "Debe ser superior jerarquico del usuario que recibe la tarea")
    @PostMapping("/{id}/reasignar")
    public ResponseEntity<TareaDTO> reasignarTarea(
            @PathVariable Long id,
            @RequestBody ReasignarTareaDTO dto) {
        
        Long usuarioId = authFacade.getCurrentUserId();
        TareaDTO tarea = tareaService.reasignarTarea(id, dto.getNuevoAsignadoId(), usuarioId);
        
        return ResponseEntity.ok(tarea);
    }
    
    /**
     * Obtiene estadísticas de tareas
     */
    @Operation(summary = "(Ver estados de la tareas)", description = "Obtiene estadisticas de sus subordinados")
    @GetMapping("/estadisticas")
    public ResponseEntity<TareaEstadisticasDTO> obtenerEstadisticas() {
        Long usuarioId = authFacade.getCurrentUserId();
        TareaEstadisticasDTO stats = tareaService.obtenerEstadisticas(usuarioId);
        
        return ResponseEntity.ok(stats);
    }
}