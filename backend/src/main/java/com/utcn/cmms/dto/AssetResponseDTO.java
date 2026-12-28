package com.utcn.cmms.dto;

import com.utcn.cmms.model.Asset;
import com.utcn.cmms.enums.AssetStatus;

import java.time.LocalDateTime;

public record AssetResponseDTO(
        String serialNumber,
        String name,
        String category,
        String location,
        AssetStatus status,
        LocalDateTime installationDate
) {
    public static AssetResponseDTO fromEntity(Asset asset) {
        return new AssetResponseDTO(
                asset.getSerialNumber(),
                asset.getName(),
                asset.getCategory(),
                asset.getLocation(),
                asset.getStatus(),
                asset.getInstallationDate()
        );
    }
}

