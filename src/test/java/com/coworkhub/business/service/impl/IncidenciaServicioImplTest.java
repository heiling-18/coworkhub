package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.AccesoDenegadoException;
import com.coworkhub.business.exception.NoEncontradoException;
import com.coworkhub.business.exception.ReglaNegocioException;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.Incident;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.enums.BookingStatus;
import com.coworkhub.persistence.enums.IncidentType;
import com.coworkhub.persistence.enums.Role;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.IncidentRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.request.IncidenciaSolicitud;
import com.coworkhub.presentation.dto.response.IncidenciaRespuesta;
import com.coworkhub.presentation.dto.response.ResumenIncidenciasRespuesta;
import com.coworkhub.security.UsuarioActual;
import com.coworkhub.security.UsuarioAutenticado;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncidenciaServicioImplTest {

    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RoomRepository roomRepository;

    private final Clock relojFijo = Clock.fixed(
            Instant.parse("2030-06-03T15:30:00Z"),
            ZoneId.of("America/Bogota"));

    private IncidenciaServicioImpl servicio;

    @BeforeEach
    void setUp() {
        servicio = new IncidenciaServicioImpl(
                incidentRepository, bookingRepository, roomRepository, new UsuarioActual(), relojFijo);
        autenticar("ana", Role.MEMBER, 1L);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void reportarEnReservaCompletedPropiaCreaIncidenciaConClock() {
        Booking reserva = crearReserva(4L, 1L, "Ana Gómez", 3L, "Oficina 101", BookingStatus.COMPLETED);
        when(bookingRepository.findDetailById(4L)).thenReturn(Optional.of(reserva));
        when(incidentRepository.existsByBookingId(4L)).thenReturn(false);
        when(incidentRepository.save(any(Incident.class))).thenAnswer(inv -> {
            Incident inc = inv.getArgument(0);
            inc.setId(10L);
            return inc;
        });

        IncidenciaRespuesta resp = servicio.reportar(
                4L, new IncidenciaSolicitud(IncidentType.EQUIPMENT, "  Proyector sin señal  "));

        assertEquals(10L, resp.id());
        assertEquals(4L, resp.reservaId());
        assertEquals(3L, resp.salaId());
        assertEquals("Oficina 101", resp.salaNombre());
        assertEquals(1L, resp.miembroId());
        assertEquals("Ana Gómez", resp.miembroNombre());
        assertEquals(IncidentType.EQUIPMENT, resp.tipo());
        assertEquals("Proyector sin señal", resp.descripcion());
        assertEquals(LocalDateTime.now(relojFijo), resp.creadaEn());
    }

    @Test
    void reportarSegundaVezMismaReservaLanzaEx02() {
        Booking reserva = crearReserva(4L, 1L, "Ana Gómez", 3L, "Oficina 101", BookingStatus.CONFIRMED);
        when(bookingRepository.findDetailById(4L)).thenReturn(Optional.of(reserva));
        when(incidentRepository.existsByBookingId(4L)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> servicio.reportar(4L, new IncidenciaSolicitud(IncidentType.NOISE, "Mucho ruido")));

        assertEquals("EX-02", ex.getCodigo());
        verify(incidentRepository, never()).save(any());
    }

    @Test
    void reportarEnReservaCancelledLanzaEx01() {
        Booking reserva = crearReserva(11L, 1L, "Ana Gómez", 1L, "Sala Andes", BookingStatus.CANCELLED);
        when(bookingRepository.findDetailById(11L)).thenReturn(Optional.of(reserva));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> servicio.reportar(11L, new IncidenciaSolicitud(IncidentType.CLEANING, "Sucio")));

        assertEquals("EX-01", ex.getCodigo());
        verify(incidentRepository, never()).save(any());
    }

    @Test
    void reportarEnReservaDeOtroMiembroLanzaAccesoDenegado() {
        Booking reservaOtro = crearReserva(5L, 2L, "Luis Pérez", 5L, "Sala Pacífico", BookingStatus.COMPLETED);
        when(bookingRepository.findDetailById(5L)).thenReturn(Optional.of(reservaOtro));

        assertThrows(AccesoDenegadoException.class,
                () -> servicio.reportar(5L, new IncidenciaSolicitud(IncidentType.OTHER, "Problema")));
        verify(incidentRepository, never()).save(any());
    }

    @Test
    void resumenPorSalaConIncidenciasDevuelveTotalesSoloDeTiposPresentes() {
        Room sala = crearSala(1L, "Sala Andes");
        when(roomRepository.findById(1L)).thenReturn(Optional.of(sala));
        when(incidentRepository.countByTypeForRoom(1L)).thenReturn(List.of(
                new Object[]{IncidentType.EQUIPMENT, 2L},
                new Object[]{IncidentType.NOISE, 1L}
        ));

        ResumenIncidenciasRespuesta resumen = servicio.resumenPorSala(1L);

        assertEquals(1L, resumen.salaId());
        assertEquals("Sala Andes", resumen.salaNombre());
        assertEquals(3L, resumen.total());
        assertEquals(2, resumen.porTipo().size());
        assertEquals(2L, resumen.porTipo().get(IncidentType.EQUIPMENT));
        assertEquals(1L, resumen.porTipo().get(IncidentType.NOISE));
    }

    @Test
    void resumenPorSalaSinIncidenciasDevuelveTotalCeroYMapaVacio() {
        Room sala = crearSala(4L, "Escritorio A1");
        when(roomRepository.findById(4L)).thenReturn(Optional.of(sala));
        when(incidentRepository.countByTypeForRoom(4L)).thenReturn(List.of());

        ResumenIncidenciasRespuesta resumen = servicio.resumenPorSala(4L);

        assertEquals(0L, resumen.total());
        assertTrue(resumen.porTipo().isEmpty());
    }

    @Test
    void listarPorSalaInexistenteLanzaNoEncontrado() {
        when(roomRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> servicio.listarPorSala(999L));
    }

    private void autenticar(String usuario, Role rol, Long miembroId) {
        UsuarioAutenticado principal = new UsuarioAutenticado(usuario, rol, miembroId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    private Room crearSala(Long id, String nombre) {
        Room sala = new Room();
        sala.setId(id);
        sala.setName(nombre);
        return sala;
    }

    private Booking crearReserva(Long id, Long miembroId, String miembroNombre,
                                 Long salaId, String salaNombre, BookingStatus estado) {
        Member miembro = new Member();
        miembro.setId(miembroId);
        miembro.setFullName(miembroNombre);

        Room sala = crearSala(salaId, salaNombre);

        Booking reserva = new Booking();
        reserva.setId(id);
        reserva.setMember(miembro);
        reserva.setRoom(sala);
        reserva.setStatus(estado);
        return reserva;
    }
}
