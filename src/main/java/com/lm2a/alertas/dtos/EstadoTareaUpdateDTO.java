package com.lm2a.alertas.dtos;

import com.lm2a.alertas.entities.enums.EstadoTarea;
import lombok.Data;

@Data
public class EstadoTareaUpdateDTO {
    private EstadoTarea estado;
}