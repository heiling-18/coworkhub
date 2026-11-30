package com.coworkhub.presentation.dto.response;

import com.coworkhub.persistence.enums.IncidentType;

import java.time.LocalDateTime;

public record IncidenciaRespuesta(
        Long id,
        Long reservaId,
        Long salaId,
        String salaNombre,
        Long miembroId,
        String miembroNombre,
        IncidentType tipo,
        String descripcion,
        LocalDateTime creadaEn) {
}
