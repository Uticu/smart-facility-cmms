package com.utcn.cmms.controller;

import com.utcn.cmms.dto.*;
import com.utcn.cmms.service.ResourceAllocationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/resources")
public class ResourceController {

    private final ResourceAllocationService allocationService;

    public ResourceController(ResourceAllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<AllocatableResourceResponseDTO> createResource(
            @Valid @RequestBody AllocatableResourceRequestDTO request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(allocationService.createResource(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<List<AllocatableResourceResponseDTO>> getAllResources(
            @RequestParam(required = false) String resourceType
    ) {
        return ResponseEntity.ok(allocationService.getAllResources(resourceType));
    }

    @GetMapping("/availability")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<List<AllocatableResourceResponseDTO>> getAvailableResources(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(required = false) String resourceType
    ) {
        return ResponseEntity.ok(allocationService.getAvailableResources(startTime, endTime, resourceType));
    }

    @GetMapping("/{serialNumber}/availability")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<Object> checkResourceAvailability(
            @PathVariable String serialNumber,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime
    ) {
        boolean available = allocationService.isResourceAvailable(serialNumber, startTime, endTime);
        return ResponseEntity.ok(Map.of(
                "serialNumber", serialNumber,
                "startTime", startTime,
                "endTime", endTime,
                "available", available
        ));
    }

    @PostMapping("/reserve")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<List<ResourceReservationResponseDTO>> reserveResources(
            @Valid @RequestBody ResourceReservationRequestDTO request
    ) {
        List<ResourceReservationResponseDTO> reservations = allocationService.validateAndReserveResources(
                request.ticketId(),
                request.resourceSerialNumbers(),
                request.requiredParts(),
                request.startTime(),
                request.endTime()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(reservations);
    }

    @GetMapping("/reservations/ticket/{ticketId}")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<List<ResourceReservationResponseDTO>> getReservationsByTicket(
            @PathVariable Integer ticketId
    ) {
        return ResponseEntity.ok(allocationService.getReservationsByTicket(ticketId));
    }

    @PatchMapping("/reservations/{reservationId}/release")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<ResourceReservationResponseDTO> releaseReservation(
            @PathVariable Integer reservationId
    ) {
        return ResponseEntity.ok(allocationService.releaseReservation(reservationId));
    }

    @PatchMapping("/reservations/{reservationId}/cancel")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<ResourceReservationResponseDTO> cancelReservation(
            @PathVariable Integer reservationId
    ) {
        return ResponseEntity.ok(allocationService.cancelReservation(reservationId));
    }
}
