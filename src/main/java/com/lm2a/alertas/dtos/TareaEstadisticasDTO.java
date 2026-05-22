package com.lm2a.alertas.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TareaEstadisticasDTO {
    private long totalTareas;
    private long tareasPendientes;
    private long tareasEnProgreso;
    private long tareasCompletadas;
    private long tareasVencidas;
    private long tareasEscaladas;
}