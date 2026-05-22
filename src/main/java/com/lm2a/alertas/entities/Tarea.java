package com.lm2a.alertas.entities;

import com.lm2a.alertas.entities.enums.EstadoTarea;
import jakarta.persistence.*;
import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "tareas")
public class Tarea {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String titulo;
    private String descripcion;


    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignado_a_id", nullable = false)
    private Usuario asignadoA; // El responsable original (normalmente rol D)
    
    @Enumerated(EnumType.STRING)
    private EstadoTarea estado;
    
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaLimite;
    private LocalDateTime fechaCompletada;
    
    @Column(name = "es_critica")
    private Boolean esCritica = false;
    
    // Getters, setters
}