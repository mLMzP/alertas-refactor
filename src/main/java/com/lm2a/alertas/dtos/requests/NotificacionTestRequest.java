package com.lm2a.alertas.dtos.requests;

import lombok.Data;

/**
 * DTO para la request de notificación de prueba
 */
@Data
public class NotificacionTestRequest {
    private Long usuarioId;
    private String mensaje;
    private String tipo; // "TAREA_ASIGNADA", "TAREA_VENCIDA", etc.
}