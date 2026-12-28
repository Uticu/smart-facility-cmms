package com.utcn.cmms.dto;

import com.utcn.cmms.enums.AssetStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AssetRequestDTO(
        @NotBlank(message = "Serial number is required")
        @Size(max = 100, message = "Serial number must not exceed 100 characters")
        String serialNumber,

        @NotBlank(message = "Asset name is required")
        @Size(max = 150, message = "Asset name must not exceed 150 characters")
        String name,

        @NotBlank(message = "Category is required")
        @Size(max = 50, message = "Category must not exceed 50 characters")
        String category,

        @NotBlank(message = "Location is required")
        @Size(max = 100, message = "Location must not exceed 100 characters")
        String location,

        AssetStatus status,

        LocalDateTime installationDate
) {}
