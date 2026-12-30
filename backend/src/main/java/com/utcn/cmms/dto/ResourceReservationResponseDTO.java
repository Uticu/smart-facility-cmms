package com.utcn.cmms.dto;

import com.utcn.cmms.enums.ReservationStatus;
import com.utcn.cmms.model.ResourceReservation;

import java.time.LocalDateTime;

public record ResourceReservationResponseDTO(
        Integer reservationId,
        Integer ticketId,
        String resourceSerialNumber,
        String resourceName,
        String resourceType,
        LocalDateTime startTime,
        LocalDateTime endTime,
        ReservationStatus status
) {
    public static ResourceReservationResponseDTO fromEntity(ResourceReservation reservation) {
        return new ResourceReservationResponseDTO(
                reservation.getId(),
                reservation.getTicketId(),
                reservation.getResource().getSerialNumber(),
                reservation.getResource().getName(),
                reservation.getResource().getResourceType(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getStatus()
        );
    }
}
