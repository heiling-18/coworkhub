package com.coworkhub.business.service;

import com.coworkhub.presentation.dto.request.IncidenciaSolicitud;
import com.coworkhub.presentation.dto.response.IncidenciaRespuesta;
import com.coworkhub.presentation.dto.response.ResumenIncidenciasRespuesta;

import java.util.List;

public interface IncidenciaServicio {

    IncidenciaRespuesta reportar(Long reservaId, IncidenciaSolicitud solicitud);

    List<IncidenciaRespuesta> listarPorSala(Long salaId);

    ResumenIncidenciasRespuesta resumenPorSala(Long salaId);
}
