package com.lm2a.alertas.dtos;

import com.lm2a.alertas.entities.enums.Rol;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UsuarioSimpleDTO {
    private Long id;
    private String nombre;
    private Rol rol;
}
