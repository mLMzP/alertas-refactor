package com.lm2a.alertas.entities;

import com.lm2a.alertas.entities.enums.Rol;
import com.lm2a.alertas.services.xdate.TipoEscalamiento;
import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "configuracion_escalamiento")
public class ConfiguracionEscalamiento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Enumerated(EnumType.STRING)
    private Rol rolAplicable;
    
//    // Tiempo en minutos antes de escalar
//    private Integer tiempoEscalamientoMinutos;
//
//    // Tiempo en minutos para alerta de proximidad
//    private Integer tiempoAlertaProximidadMinutos;
    
    private Boolean activo = true;

    /**
     * NUEVO CAMPO: Tipo de escalamiento
     */
    @Enumerated(EnumType.STRING)
    private TipoEscalamiento tipoEscalamiento;
    
    // Getters, setters
}