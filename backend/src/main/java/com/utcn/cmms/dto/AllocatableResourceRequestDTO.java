package com.utcn.cmms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AllocatableResourceRequestDTO(
        @NotBlank(message = "Serial number is required")
        @Size(max = 100, message = "Serial number must not exceed 100 characters")
        String serialNumber,

        @NotBlank(message = "Resource name is required")
        @Size(max = 100, message = "Resource name must not exceed 100 characters")
        String name,

        @NotBlank(message = "Resource type is required")
        @Size(max = 50, message = "Resource type must not exceed 50 characters")
        String resourceType
) {}
