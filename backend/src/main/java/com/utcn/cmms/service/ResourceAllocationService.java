package com.utcn.cmms.service;

import com.utcn.cmms.dto.*;
import com.utcn.cmms.enums.ReservationStatus;
import com.utcn.cmms.exception.ResourceUnavailableException;
import com.utcn.cmms.model.AllocatableResource;
import com.utcn.cmms.model.InventoryItem;
import com.utcn.cmms.model.ResourceReservation;
import com.utcn.cmms.repository.AllocatableResourceRepository;
import com.utcn.cmms.repository.InventoryRepository;
import com.utcn.cmms.repository.ResourceReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ResourceAllocationService {

    private final AllocatableResourceRepository resourceRepository;
    private final ResourceReservationRepository reservationRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;

    public ResourceAllocationService(
            AllocatableResourceRepository resourceRepository,
            ResourceReservationRepository reservationRepository,
            InventoryRepository inventoryRepository,
            InventoryService inventoryService
    ) {
        this.resourceRepository = resourceRepository;
        this.reservationRepository = reservationRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryService = inventoryService;
    }

    @Transactional
    public AllocatableResourceResponseDTO createResource(AllocatableResourceRequestDTO request) {
        String serialNumber = request.serialNumber().trim();

        if (resourceRepository.existsBySerialNumber(serialNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Resource with serial number '" + serialNumber + "' already exists"
            );
        }

        AllocatableResource resource = new AllocatableResource();
        resource.setSerialNumber(serialNumber);
        resource.setName(request.name().trim());
        resource.setResourceType(request.resourceType().trim());

        return AllocatableResourceResponseDTO.fromEntity(resourceRepository.save(resource));
    }

    @Transactional(readOnly = true)
    public List<AllocatableResourceResponseDTO> getAllResources(String resourceType) {
        List<AllocatableResource> resources;
        if (resourceType != null && !resourceType.isBlank()) {
            resources = resourceRepository.findByResourceTypeIgnoreCase(resourceType.trim());
        } else {
            resources = resourceRepository.findAll();
        }
        return resources.stream()
                .map(AllocatableResourceResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AllocatableResourceResponseDTO> getAvailableResources(
            LocalDateTime startTime,
            LocalDateTime endTime,
            String resourceType
    ) {
        validateTimeInterval(startTime, endTime);

        Set<Integer> reservedIds = new HashSet<>(
                reservationRepository.findReservedResourceIds(
                        ReservationStatus.CONFIRMED,
                        startTime,
                        endTime
                )
        );

        List<AllocatableResource> candidates;
        if (resourceType != null && !resourceType.isBlank()) {
            candidates = resourceRepository.findByResourceTypeIgnoreCase(resourceType.trim());
        } else {
            candidates = resourceRepository.findAll();
        }

        return candidates.stream()
                .filter(resource -> !reservedIds.contains(resource.getId()))
                .map(AllocatableResourceResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isResourceAvailable(
            String serialNumber,
            LocalDateTime startTime,
            LocalDateTime endTime
    ) {
        validateTimeInterval(startTime, endTime);
        AllocatableResource resource = findResourceOrThrow(serialNumber);

        return reservationRepository.findOverlappingReservations(
                resource.getId(),
                startTime,
                endTime,
                ReservationStatus.CONFIRMED
        ).isEmpty();
    }

    @Transactional
    public List<ResourceReservationResponseDTO> validateAndReserveResources(
            Integer ticketId,
            List<String> resourceSerialNumbers,
            List<RequiredPartDTO> requiredParts,
            LocalDateTime startTime,
            LocalDateTime endTime
    ) {
        validateTimeInterval(startTime, endTime);

        if (ticketId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ticket ID is required");
        }
        if (resourceSerialNumbers == null || resourceSerialNumbers.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one resource is required");
        }

        // Eliminam duplicatele daca acelasi serial number a fost trimis de doua ori
        Set<String> uniqueSerials = new LinkedHashSet<>();
        for (String serial : resourceSerialNumbers) {
            if (serial == null || serial.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tool serial number cannot be blank");
            }
            uniqueSerials.add(serial.trim());
        }

        // 1. Validam existenta si disponibilitatea tuturor uneltelor
        List<AllocatableResource> resourcesToReserve = new ArrayList<>();
        for (String serial : uniqueSerials) {
            AllocatableResource resource = findResourceOrThrow(serial);

            List<ResourceReservation> conflicts = reservationRepository.findOverlappingReservations(
                    resource.getId(),
                    startTime,
                    endTime,
                    ReservationStatus.CONFIRMED
            );

            if (!conflicts.isEmpty()) {
                ResourceReservation conflict = conflicts.get(0);
                throw new ResourceUnavailableException(
                        "Resource '" + resource.getSerialNumber() + "' is already reserved between "
                                + conflict.getStartTime() + " and " + conflict.getEndTime()
                                + " (ticket #" + conflict.getTicketId() + ")",
                        "TOOL",
                        resource.getSerialNumber()
                );
            }

            resourcesToReserve.add(resource);
        }

        // 2. Agregam piesele duplicate si verificam stocul inainte sa facem orice scriere
        Map<String, Integer> aggregatedParts = aggregateParts(requiredParts);
        for (Map.Entry<String, Integer> entry : aggregatedParts.entrySet()) {
            String sku = entry.getKey();
            int requestedQty = entry.getValue();

            InventoryItem item = inventoryRepository.findBySku(sku)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Inventory item not found with SKU: " + sku
                    ));

            if (item.getStockQuantity() < requestedQty) {
                throw new ResourceUnavailableException(
                        "Insufficient stock for part '" + sku + "'. Available: "
                                + item.getStockQuantity() + ", requested: " + requestedQty,
                        "INVENTORY_PART",
                        sku
                );
            }
        }

        // 3. Deductam piesele prin InventoryService (cu @Version Optimistic Locking)
        for (Map.Entry<String, Integer> entry : aggregatedParts.entrySet()) {
            try {
                inventoryService.deductStock(entry.getKey(), entry.getValue());
            } catch (ResponseStatusException ex) {
                if (ex.getStatusCode() == HttpStatus.CONFLICT) {
                    throw new ResourceUnavailableException(
                            ex.getReason() != null ? ex.getReason() : "Inventory conflict for SKU: " + entry.getKey(),
                            "INVENTORY_PART",
                            entry.getKey(),
                            ex
                    );
                }
                throw ex;
            }
        }

        // 4. Salvam rezervarile confirmate
        List<ResourceReservation> savedReservations = new ArrayList<>();
        for (AllocatableResource resource : resourcesToReserve) {
            ResourceReservation reservation = new ResourceReservation();
            reservation.setResource(resource);
            reservation.setTicketId(ticketId);
            reservation.setStartTime(startTime);
            reservation.setEndTime(endTime);
            reservation.setStatus(ReservationStatus.CONFIRMED);
            savedReservations.add(reservationRepository.save(reservation));
        }

        return savedReservations.stream()
                .map(ResourceReservationResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ResourceReservationResponseDTO> getReservationsByTicket(Integer ticketId) {
        return reservationRepository.findByTicketId(ticketId).stream()
                .map(ResourceReservationResponseDTO::fromEntity)
                .toList();
    }

    @Transactional
    public ResourceReservationResponseDTO releaseReservation(Integer reservationId) {
        return transitionReservationStatus(reservationId, ReservationStatus.RELEASED);
    }

    @Transactional
    public ResourceReservationResponseDTO cancelReservation(Integer reservationId) {
        return transitionReservationStatus(reservationId, ReservationStatus.CANCELLED);
    }

    private ResourceReservationResponseDTO transitionReservationStatus(
            Integer reservationId,
            ReservationStatus targetStatus
    ) {
        ResourceReservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reservation not found with id: " + reservationId
                ));

        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only CONFIRMED reservations can be changed to " + targetStatus
                            + " (current status: " + reservation.getStatus() + ")"
            );
        }

        reservation.setStatus(targetStatus);
        return ResourceReservationResponseDTO.fromEntity(reservationRepository.save(reservation));
    }

    private Map<String, Integer> aggregateParts(List<RequiredPartDTO> requiredParts) {
        Map<String, Integer> aggregated = new LinkedHashMap<>();
        if (requiredParts == null) {
            return aggregated;
        }
        for (RequiredPartDTO part : requiredParts) {
            if (part.sku() == null || part.sku().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Part SKU cannot be blank");
            }
            if (part.quantity() == null || part.quantity() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Part quantity must be greater than zero");
            }
            aggregated.merge(part.sku().trim(), part.quantity(), Integer::sum);
        }
        return aggregated;
    }

    private AllocatableResource findResourceOrThrow(String serialNumber) {
        return resourceRepository.findBySerialNumber(serialNumber.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Resource not found with serial number: " + serialNumber
                ));
    }

    private void validateTimeInterval(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start time and end time are required");
        }
        if (!endTime.isAfter(startTime)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
    }
}
