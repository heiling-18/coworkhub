package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Incident;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IncidentRepository extends JpaRepository<Incident, Long> {

    boolean existsByBookingId(Long bookingId);

    @EntityGraph(attributePaths = {"booking", "booking.room", "booking.member"})
    List<Incident> findByBookingRoomIdOrderByCreatedAtDesc(Long roomId);

    @Query("select i.type, count(i) from Incident i where i.booking.room.id = :roomId group by i.type")
    List<Object[]> countByTypeForRoom(@Param("roomId") Long roomId);
}
