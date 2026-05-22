package com.lm2a.alertas.entities.enums;

public enum Rol {
    A(0), B(1), C(2), D(3), E(4);
    
    private final int nivel;
    
    Rol(int nivel) {
        this.nivel = nivel;
    }
    
    public int getNivel() {
        return nivel;
    }
}