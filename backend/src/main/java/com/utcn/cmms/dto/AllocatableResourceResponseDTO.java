package com.utcn.cmms.dto;

import com.utcn.cmms.model.AllocatableResource;

public record AllocatableResourceResponseDTO(
        String serialNumber,
        String name,
        String resourceType
) {
    public static AllocatableResourceResponseDTO fromEntity(AllocatableResource resource) {
        return new AllocatableResourceResponseDTO(
                resource.getSerialNumber(),
                resource.getName(),
                resource.getResourceType()
        );
    }
}
