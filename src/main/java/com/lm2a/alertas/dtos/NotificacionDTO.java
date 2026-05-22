package com.lm2a.alertas.dtos;

import com.lm2a.alertas.entities.enums.TipoAlerta;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

// DTO para notificaciones WebSocket
@Data
@AllArgsConstructor
@Builder
public class NotificacionDTO {
    private Long alertaId;
    private TipoAlerta tipo;
    private String mensaje;
    private Long tareaId;
    private String tareaTitulo;
    private Integer nivelEscalamiento;
    private LocalDateTime fecha;
}