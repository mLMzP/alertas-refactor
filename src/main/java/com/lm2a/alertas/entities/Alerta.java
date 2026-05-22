package com.lm2a.alertas.entities;

import com.lm2a.alertas.entities.enums.EstadoAlerta;
import com.lm2a.alertas.entities.enums.TipoAlerta;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "alertas")
public class Alerta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tarea_id", nullable = false)
    private Tarea tarea;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destinatario_id", nullable = false)
    private Usuario destinatario; // A quién se le envía la alerta
    
    @Enumerated(EnumType.STRING)
    private TipoAlerta tipo;
    
    @Enumerated(EnumType.STRING)
    private EstadoAlerta estado;
    
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaEnviada;
    private LocalDateTime fechaLeida;
    
    private Integer nivelEscalamiento; // 0=original, 1=primera escalada, etc.
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "alerta_padre_id")
    private Alerta alertaPadre; // Referencia a la alerta que escaló
    
    private String mensaje;
    
    // Getters, setters
}