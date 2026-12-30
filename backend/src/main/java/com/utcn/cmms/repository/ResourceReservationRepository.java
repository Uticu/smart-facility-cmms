package com.utcn.cmms.repository;

import com.utcn.cmms.enums.ReservationStatus;
import com.utcn.cmms.model.ResourceReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ResourceReservationRepository extends JpaRepository<ResourceReservation, Integer> {

    @Query("""
            SELECT r FROM ResourceReservation r
            WHERE r.resource.id = :resourceId
              AND r.status = :status
              AND r.startTime < :endTime
              AND r.endTime > :startTime
            """)
    List<ResourceReservation> findOverlappingReservations(
            @Param("resourceId") Integer resourceId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("status") ReservationStatus status
    );

    @Query("""
            SELECT DISTINCT r.resource.id FROM ResourceReservation r
            WHERE r.status = :status
              AND r.startTime < :endTime
              AND r.endTime > :startTime
            """)
    List<Integer> findReservedResourceIds(
            @Param("status") ReservationStatus status,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    List<ResourceReservation> findByTicketId(Integer ticketId);
}
