package com.lm2a.alertas.entities;

import com.lm2a.alertas.entities.enums.Rol;
import jakarta.persistence.*;
import lombok.Data;
import lombok.ToString;

@Data
@Entity
@Table(name = "usuarios")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String nombre;
    private String email;
    
    @Enumerated(EnumType.STRING)
    private Rol rol;


    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "superior_id")
    private Usuario superior;
    
    // Path jerárquico materializado para consultas eficientes
    // Ejemplo: "/1/5/12/" representa la cadena de mando
    @Column(length = 1000)
    private String hierarchyPath;
    
    private Integer nivelJerarquico; // 0=A, 1=B, 2=C, 3=D

    private String password;

    // Getters, setters, constructores
}