package com.lm2a.alertas.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// DTOs
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TareaCreateDTO {
    private String titulo;
    private String descripcion;
    private Long asignadoAId;
    private LocalDateTime fechaLimite;
    private Boolean esCritica;
}