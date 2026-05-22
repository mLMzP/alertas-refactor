package com.lm2a.alertas.dtos;

import com.lm2a.alertas.entities.enums.EstadoTarea;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class TareaDTO {
    private Long id;
    private String titulo;
    private String descripcion;
    private UsuarioSimpleDTO asignadoA;
    private EstadoTarea estado;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaLimite;
    private LocalDateTime fechaCompletada;
    private Boolean esCritica;
}
