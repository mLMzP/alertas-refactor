package com.lm2a.alertas.services.xdate;

public enum TipoEscalamiento {
    INMEDIATO,        // Escala inmediatamente al vencer
    CON_TIEMPO,       // Espera el tiempo configurado
    HIBRIDO          // Primera escalada inmediata, resto con tiempo
}