package com.lm2a.alertas.controladores;

import com.lm2a.alertas.controladores.facades.AuthenticationFacade;
import com.lm2a.alertas.dtos.AlertaDTO;
import com.lm2a.alertas.entities.Alerta;
import com.lm2a.alertas.entities.enums.EstadoAlerta;
import com.lm2a.alertas.repositories.AlertaRepository;
import com.lm2a.alertas.services.AlertaEscalamientoServiceInmediato;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/alertas")
@Slf4j
public class AlertaController {
    
    @Autowired
    private AlertaRepository alertaRepository;
    
    @Autowired
    private AlertaEscalamientoServiceInmediato alertaService;
    
    @Autowired
    private AuthenticationFacade authFacade;
    
    /**
     * Obtiene alertas del usuario actual
     */
    @Operation(summary = "(Ver alertas del usuario)", description = "Obtiene alertas del usuario actual")
    @GetMapping
    public ResponseEntity<List<AlertaDTO>> obtenerAlertas(
            @RequestParam(required = false) EstadoAlerta estado) {
        
        Long usuarioId = authFacade.getCurrentUserId();
        
        List<Alerta> alertas = estado != null?
                alertaRepository.findByDestinatarioIdAndEstadoOrderByFechaCreacionDesc(usuarioId, estado)
            : alertaRepository.findByDestinatarioIdOrderByFechaCreacionDesc(usuarioId);
        
        return ResponseEntity.ok(alertas.stream()
            .map(this::toDTO)
            .collect(Collectors.toList()));
    }
    
    /**
     * Obtiene alertas no leídas
     */
    @Operation(summary = "(Ver alertas no leidas)", description = "Obtiene alertas no leidas del usuario actual")
    @GetMapping("/no-leidas")
    public ResponseEntity<List<AlertaDTO>> obtenerAlertasNoLeidas() {
        Long usuarioId = authFacade.getCurrentUserId();
        
        List<Alerta> alertas = alertaRepository.findByDestinatarioIdAndEstadoIn(
            usuarioId,
            Arrays.asList(EstadoAlerta.PENDIENTE, EstadoAlerta.ENVIADA)
        );
        
        return ResponseEntity.ok(alertas.stream()
            .map(this::toDTO)
            .collect(Collectors.toList()));
    }
    
    /**
     * Marca una alerta como leída
     */
    @Operation(summary = "(Marcar alerta como leida)", description = "Permite dejar constancia de que el usuario vio la alerta")
    @PostMapping("/{id}/marcar-leida")
    public ResponseEntity<Void> marcarComoLeida(@PathVariable Long id) {
        Long usuarioId = authFacade.getCurrentUserId();
        alertaService.marcarAlertaComoLeida(id, usuarioId);
        
        return ResponseEntity.ok().build();
    }
    
    /**
     * Obtiene el conteo de alertas no leídas
     */
    @Operation(summary = "(Contar alertas no leidas)", description = "Permite ver las alertas no leidas que tiene un usuario")
    @GetMapping("/contador")
    public ResponseEntity<Map<String, Long>> obtenerContadorNoLeidas() {
        Long usuarioId = authFacade.getCurrentUserId();
        
        long count = alertaRepository.countByDestinatarioIdAndEstadoIn(
            usuarioId,
            Arrays.asList(EstadoAlerta.PENDIENTE, EstadoAlerta.ENVIADA)
        );
        
        return ResponseEntity.ok(Map.of("noLeidas", count));
    }
    
    private AlertaDTO toDTO(Alerta alerta) {
        return new AlertaDTO(
            alerta.getId(),
            alerta.getTarea().getId(),
            alerta.getTarea().getTitulo(),
            alerta.getTipo(),
            alerta.getEstado(),
            alerta.getMensaje(),
            alerta.getNivelEscalamiento(),
            alerta.getFechaCreacion(),
            alerta.getFechaLeida()
        );
    }
}