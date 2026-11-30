package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.IncidenciaServicio;
import com.coworkhub.presentation.dto.request.IncidenciaSolicitud;
import com.coworkhub.presentation.dto.response.IncidenciaRespuesta;
import com.coworkhub.presentation.dto.response.ResumenIncidenciasRespuesta;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Incidencias", description = "Reporte de incidencias sobre reservas y consulta por sala.")
@RequiredArgsConstructor
public class IncidenciaControlador {

    private final IncidenciaServicio servicio;

    @PostMapping("/api/reservas/{id}/incidencia")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MEMBER')")
    @Operation(summary = "Reportar incidencia sobre una reserva propia CONFIRMED o COMPLETED (EX-01, EX-02)")
    public IncidenciaRespuesta reportar(@PathVariable Long id, @Valid @RequestBody IncidenciaSolicitud solicitud) {
        return servicio.reportar(id, solicitud);
    }

    @GetMapping("/api/salas/{id}/incidencias")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Listar incidencias de una sala (ADMIN y RECEPTIONIST)")
    public List<IncidenciaRespuesta> listarPorSala(@PathVariable Long id) {
        return servicio.listarPorSala(id);
    }

    @GetMapping("/api/salas/{id}/incidencias/resumen")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Resumen de incidencias de una sala: total y conteo por tipo (ADMIN y RECEPTIONIST)")
    public ResumenIncidenciasRespuesta resumenPorSala(@PathVariable Long id) {
        return servicio.resumenPorSala(id);
    }
}
