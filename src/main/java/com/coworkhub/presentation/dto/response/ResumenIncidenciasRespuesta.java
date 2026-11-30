package com.coworkhub.presentation.dto.response;

import com.coworkhub.persistence.enums.IncidentType;

import java.util.Map;

public record ResumenIncidenciasRespuesta(
        Long salaId,
        String salaNombre,
        long total,
        Map<IncidentType, Long> porTipo) {
}
