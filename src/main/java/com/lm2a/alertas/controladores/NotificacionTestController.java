package com.lm2a.alertas.controladores;

import com.lm2a.alertas.dtos.NotificacionDTO;
import com.lm2a.alertas.dtos.requests.NotificacionTestRequest;
import com.lm2a.alertas.entities.enums.TipoAlerta;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Controller para probar WebSocket desde el frontend
 * 
 * Endpoints:
 * - POST /api/notificaciones/test → Enviar notificación a un usuario
 * - POST /api/notificaciones/broadcast → Enviar notificación a todos
 */
@RestController
@RequestMapping("/api/notificaciones")
@CrossOrigin(origins = "*") // Permitir CORS para testing
@Slf4j
public class NotificacionTestController {
    
    @Autowired
    private WebSocketController webSocketController;
    
    /**
     * Endpoint para enviar notificación de prueba a un usuario específico
     * 
     * POST http://localhost:8080/api/notificaciones/test
     * 
     * Body JSON:
     * {
     *   "usuarioId": 7,
     *   "mensaje": "Mensaje de prueba",
     *   "tipo": "TAREA_ASIGNADA"
     * }
     */
    @PostMapping("/test")
    public ResponseEntity<Map<String, Object>> enviarNotificacionTest(
            @RequestBody NotificacionTestRequest request) {
        
        log.info("📤 Enviando notificación de prueba a usuario {}: {}", 
                 request.getUsuarioId(), request.getMensaje());
        
        try {
            // Construir DTO de notificación
            NotificacionDTO notificacion = NotificacionDTO.builder()
                .alertaId(null)
                .tipo(parseTipoAlerta(request.getTipo()))
                .mensaje(request.getMensaje())
                .tareaId(null)
                .tareaTitulo("Prueba WebSocket")
                .nivelEscalamiento(0)
                .fecha(LocalDateTime.now())
                .build();
            
            // Enviar por WebSocket
            webSocketController.enviarNotificacionAUsuario(
                request.getUsuarioId(), 
                notificacion
            );
            
            log.info("✅ Notificación enviada exitosamente");
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Notificación enviada al usuario " + request.getUsuarioId(),
                "timestamp", LocalDateTime.now(),
                "destinatario", request.getUsuarioId(),
                "tipo", request.getTipo()
            ));
            
        } catch (Exception e) {
            log.error("❌ Error enviando notificación: {}", e.getMessage(), e);
            
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage(),
                "timestamp", LocalDateTime.now()
            ));
        }
    }
    
    /**
     * Endpoint para enviar broadcast a todos los usuarios
     * 
     * POST http://localhost:8080/api/notificaciones/broadcast
     * 
     * Body JSON:
     * {
     *   "mensaje": "Mensaje para todos"
     * }
     */
    @PostMapping("/broadcast")
    public ResponseEntity<Map<String, Object>> enviarBroadcast(
            @RequestBody Map<String, String> request) {
        
        String mensaje = request.get("mensaje");
        
        log.info("📢 Enviando broadcast: {}", mensaje);
        
        try {
            NotificacionDTO notificacion = NotificacionDTO.builder()
                .alertaId(null)
                .tipo(TipoAlerta.TAREA_ASIGNADA)
                .mensaje(mensaje)
                .tareaId(null)
                .tareaTitulo("Anuncio Global")
                .nivelEscalamiento(0)
                .fecha(LocalDateTime.now())
                .build();
            
            webSocketController.enviarNotificacionGlobal(notificacion);
            
            log.info("✅ Broadcast enviado exitosamente");
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Broadcast enviado a todos los usuarios",
                "timestamp", LocalDateTime.now()
            ));
            
        } catch (Exception e) {
            log.error("❌ Error enviando broadcast: {}", e.getMessage(), e);
            
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage(),
                "timestamp", LocalDateTime.now()
            ));
        }
    }
    
    /**
     * Endpoint para probar la conexión
     * GET http://localhost:8080/api/notificaciones/ping
     */
    @GetMapping("/ping")
    public ResponseEntity<Map<String, Object>> ping() {
        return ResponseEntity.ok(Map.of(
            "status", "OK",
            "message", "Servidor WebSocket funcionando correctamente",
            "timestamp", LocalDateTime.now()
        ));
    }
    
    /**
     * Helper para convertir string a TipoAlerta
     */
    private TipoAlerta parseTipoAlerta(String tipo) {
        try {
            return tipo != null ? TipoAlerta.valueOf(tipo) : TipoAlerta.TAREA_ASIGNADA;
        } catch (IllegalArgumentException e) {
            log.warn("Tipo de alerta inválido: {}, usando TAREA_ASIGNADA por defecto", tipo);
            return TipoAlerta.TAREA_ASIGNADA;
        }
    }
}
