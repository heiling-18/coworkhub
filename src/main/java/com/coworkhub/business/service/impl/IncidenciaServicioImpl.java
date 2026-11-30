package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.NoEncontradoException;
import com.coworkhub.business.exception.ReglaNegocioException;
import com.coworkhub.business.mapper.Mapeador;
import com.coworkhub.business.service.IncidenciaServicio;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.Incident;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.enums.BookingStatus;
import com.coworkhub.persistence.enums.IncidentType;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.IncidentRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.request.IncidenciaSolicitud;
import com.coworkhub.presentation.dto.response.IncidenciaRespuesta;
import com.coworkhub.presentation.dto.response.ResumenIncidenciasRespuesta;
import com.coworkhub.security.UsuarioActual;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class IncidenciaServicioImpl implements IncidenciaServicio {

    private final IncidentRepository incidentRepository;
    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final UsuarioActual usuarioActual;
    private final Clock reloj;

    public IncidenciaServicioImpl(IncidentRepository incidentRepository,
                                  BookingRepository bookingRepository,
                                  RoomRepository roomRepository,
                                  UsuarioActual usuarioActual,
                                  @Qualifier("relojNegocio") Clock reloj) {
        this.incidentRepository = incidentRepository;
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.usuarioActual = usuarioActual;
        this.reloj = reloj;
    }

    @Override
    @Transactional
    public IncidenciaRespuesta reportar(Long reservaId, IncidenciaSolicitud solicitud) {
        Booking reserva = bookingRepository.findDetailById(reservaId)
                .orElseThrow(() -> new NoEncontradoException("No existe la reserva " + reservaId));
        usuarioActual.verificarDueno(reserva.getMember().getId());

        if (reserva.getStatus() != BookingStatus.CONFIRMED && reserva.getStatus() != BookingStatus.COMPLETED) {
            throw new ReglaNegocioException("EX-01",
                    "Solo se puede reportar una incidencia sobre una reserva CONFIRMED o COMPLETED (estado actual: "
                            + reserva.getStatus() + ")");
        }
        if (incidentRepository.existsByBookingId(reserva.getId())) {
            throw new ReglaNegocioException("EX-02",
                    "La reserva " + reserva.getId() + " ya tiene una incidencia registrada");
        }

        Incident incidencia = new Incident();
        incidencia.setBooking(reserva);
        incidencia.setType(solicitud.tipo());
        incidencia.setDescription(solicitud.descripcion().trim());
        incidencia.setCreatedAt(LocalDateTime.now(reloj));
        return Mapeador.aIncidencia(incidentRepository.save(incidencia));
    }

    @Override
    public List<IncidenciaRespuesta> listarPorSala(Long salaId) {
        Room sala = buscarSala(salaId);
        return incidentRepository.findByBookingRoomIdOrderByCreatedAtDesc(sala.getId()).stream()
                .map(Mapeador::aIncidencia)
                .toList();
    }

    @Override
    public ResumenIncidenciasRespuesta resumenPorSala(Long salaId) {
        Room sala = buscarSala(salaId);
        Map<IncidentType, Long> porTipo = new EnumMap<>(IncidentType.class);
        long total = 0;
        for (Object[] fila : incidentRepository.countByTypeForRoom(sala.getId())) {
            IncidentType tipo = (IncidentType) fila[0];
            long cantidad = ((Number) fila[1]).longValue();
            porTipo.put(tipo, cantidad);
            total += cantidad;
        }
        return new ResumenIncidenciasRespuesta(sala.getId(), sala.getName(), total, porTipo);
    }

    private Room buscarSala(Long salaId) {
        return roomRepository.findById(salaId)
                .orElseThrow(() -> new NoEncontradoException("No existe la sala " + salaId));
    }
}
