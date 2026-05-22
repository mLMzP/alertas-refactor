package com.lm2a.alertas.dtos;

import com.lm2a.alertas.entities.enums.EstadoAlerta;
import com.lm2a.alertas.entities.enums.TipoAlerta;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class AlertaDTO {
    private Long id;
    private Long tareaId;
    private String tareaTitulo;
    private TipoAlerta tipo;
    private EstadoAlerta estado;
    private String mensaje;
    private Integer nivelEscalamiento;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaLeida;
}