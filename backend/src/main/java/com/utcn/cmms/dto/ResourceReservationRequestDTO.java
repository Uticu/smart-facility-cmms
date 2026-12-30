package com.utcn.cmms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public record ResourceReservationRequestDTO(
        @NotNull(message = "Ticket ID is required")
        Integer ticketId,

        @NotEmpty(message = "At least one tool serial number is required")
        List<@NotBlank(message = "Tool serial number cannot be blank") String> resourceSerialNumbers,

        @Valid
        List<RequiredPartDTO> requiredParts,

        @NotNull(message = "Start time is required")
        LocalDateTime startTime,

        @NotNull(message = "End time is required")
        LocalDateTime endTime
) {}
