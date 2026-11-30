package com.coworkhub.presentation.controller;

import com.coworkhub.business.exception.AccesoDenegadoException;
import com.coworkhub.business.exception.NoEncontradoException;
import com.coworkhub.business.exception.ReglaNegocioException;
import com.coworkhub.business.service.IncidenciaServicio;
import com.coworkhub.config.ConfiguracionBeans;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.UserAccount;
import com.coworkhub.persistence.enums.IncidentType;
import com.coworkhub.persistence.enums.Role;
import com.coworkhub.persistence.repository.UserAccountRepository;
import com.coworkhub.presentation.advice.ManejadorErrores;
import com.coworkhub.presentation.dto.response.IncidenciaRespuesta;
import com.coworkhub.presentation.dto.response.ResumenIncidenciasRespuesta;
import com.coworkhub.security.ConfiguracionSeguridad;
import com.coworkhub.security.JwtServicio;
import com.coworkhub.security.RespuestaErrorSeguridad;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(IncidenciaControlador.class)
@Import({ConfiguracionSeguridad.class, JwtServicio.class, RespuestaErrorSeguridad.class,
        ManejadorErrores.class, ConfiguracionBeans.class})
class IncidenciaControladorTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtServicio jwtServicio;

    @MockitoBean
    private IncidenciaServicio servicio;

    @MockitoBean
    private UserAccountRepository userAccountRepository;

    @Test
    void escenario1_miembroReportaEnReservaCompletedRetorna201() throws Exception {
        IncidenciaRespuesta respuesta = new IncidenciaRespuesta(
                1L, 4L, 3L, "Oficina 101", 1L, "Ana Gómez",
                IncidentType.EQUIPMENT, "Falla en el monitor", LocalDateTime.of(2030, 6, 3, 10, 30));
        when(servicio.reportar(eq(4L), any())).thenReturn(respuesta);

        mockMvc.perform(post("/api/reservas/4/incidencia")
                        .header("Authorization", "Bearer " + token("ana", Role.MEMBER, 1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo":"EQUIPMENT","descripcion":"Falla en el monitor"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.reservaId").value(4))
                .andExpect(jsonPath("$.tipo").value("EQUIPMENT"));
    }

    @Test
    void escenario2_reportarDosVecesMismaReservaRetorna409Ex02() throws Exception {
        when(servicio.reportar(eq(4L), any()))
                .thenThrow(new ReglaNegocioException("EX-02", "La reserva 4 ya tiene una incidencia registrada"));

        mockMvc.perform(post("/api/reservas/4/incidencia")
                        .header("Authorization", "Bearer " + token("ana", Role.MEMBER, 1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo":"NOISE","descripcion":"Ruido"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EX-02"));
    }

    @Test
    void escenario3_reportarEnReservaCancelledRetorna409Ex01() throws Exception {
        when(servicio.reportar(eq(11L), any()))
                .thenThrow(new ReglaNegocioException("EX-01", "Solo se puede reportar sobre CONFIRMED o COMPLETED"));

        mockMvc.perform(post("/api/reservas/11/incidencia")
                        .header("Authorization", "Bearer " + token("ana", Role.MEMBER, 1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo":"CLEANING","descripcion":"Sucio"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EX-01"));
    }

    @Test
    void escenario4_sinTipoODescripcionEnBlancoRetorna400() throws Exception {
        mockMvc.perform(post("/api/reservas/4/incidencia")
                        .header("Authorization", "Bearer " + token("ana", Role.MEMBER, 1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"descripcion":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"));
    }

    @Test
    void escenario5_miembroReportaReservaDeOtroRetorna403() throws Exception {
        when(servicio.reportar(eq(5L), any()))
                .thenThrow(new AccesoDenegadoException("Solo puede acceder a su propia información"));

        mockMvc.perform(post("/api/reservas/5/incidencia")
                        .header("Authorization", "Bearer " + token("ana", Role.MEMBER, 1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo":"OTHER","descripcion":"Otro"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    @Test
    void escenario6_postSinTokenRetorna401() throws Exception {
        mockMvc.perform(post("/api/reservas/4/incidencia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo":"EQUIPMENT","descripcion":"Falla"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @Test
    void escenario7_adminConsultaResumenDeSalaRetorna200ConTotales() throws Exception {
        ResumenIncidenciasRespuesta resumen = new ResumenIncidenciasRespuesta(
                1L, "Sala Andes", 2L, Map.of(IncidentType.EQUIPMENT, 2L));
        when(servicio.resumenPorSala(1L)).thenReturn(resumen);

        mockMvc.perform(get("/api/salas/1/incidencias/resumen")
                        .header("Authorization", "Bearer " + token("admin", Role.ADMIN, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salaId").value(1))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.porTipo.EQUIPMENT").value(2));
    }

    @Test
    void escenario8_adminConsultaIncidenciasDeSalaInexistenteRetorna404() throws Exception {
        when(servicio.listarPorSala(999L)).thenThrow(new NoEncontradoException("No existe la sala 999"));

        mockMvc.perform(get("/api/salas/999/incidencias")
                        .header("Authorization", "Bearer " + token("admin", Role.ADMIN, null)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
    }

    @Test
    void miembroNoPuedeListarIncidenciasDeSalaRetorna403() throws Exception {
        mockMvc.perform(get("/api/salas/1/incidencias")
                        .header("Authorization", "Bearer " + token("ana", Role.MEMBER, 1L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    @Test
    void recepcionistaPuedeListarIncidenciasDeSalaRetorna200() throws Exception {
        when(servicio.listarPorSala(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/salas/1/incidencias")
                        .header("Authorization", "Bearer " + token("recepcion", Role.RECEPTIONIST, null)))
                .andExpect(status().isOk());
    }

    private String token(String username, Role role, Long memberId) {
        UserAccount account = new UserAccount();
        account.setUsername(username);
        account.setRole(role);
        if (memberId != null) {
            Member member = new Member();
            member.setId(memberId);
            account.setMember(member);
        }
        return jwtServicio.generar(account);
    }
}
