package com.coworkhub.presentation.dto.request;

import com.coworkhub.persistence.enums.IncidentType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para reportar una incidencia sobre una reserva")
public record IncidenciaSolicitud(
        @Schema(example = "EQUIPMENT")
        @NotNull(message = "el tipo es obligatorio")
        IncidentType tipo,

        @Schema(example = "El proyector no enciende al conectarlo por HDMI")
        @NotBlank(message = "la descripción es obligatoria")
        @Size(max = 500, message = "la descripción no puede superar los 500 caracteres")
        String descripcion) {
}
