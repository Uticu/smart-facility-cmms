package com.utcn.cmms.service;

import com.utcn.cmms.dto.AssetRequestDTO;
import com.utcn.cmms.dto.AssetResponseDTO;
import com.utcn.cmms.enums.AssetStatus;
import com.utcn.cmms.model.Asset;
import com.utcn.cmms.repository.AssetRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AssetService {

    private final AssetRepository assetRepository;

    public AssetService(AssetRepository assetRepository) {
        this.assetRepository = assetRepository;
    }

    @Transactional
    public AssetResponseDTO createAsset(AssetRequestDTO request) {
        String serialNumber = request.serialNumber().trim();

        if (assetRepository.existsBySerialNumber(serialNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Asset with serial number '" + serialNumber + "' already exists"
            );
        }

        Asset asset = new Asset();
        asset.setSerialNumber(serialNumber);
        asset.setName(request.name().trim());
        asset.setCategory(request.category().trim());
        asset.setLocation(request.location().trim());
        asset.setStatus(request.status() != null ? request.status() : AssetStatus.OPERATIONAL);
        asset.setInstallationDate(request.installationDate());

        return AssetResponseDTO.fromEntity(assetRepository.save(asset));
    }

    @Transactional(readOnly = true)
    public Page<AssetResponseDTO> getAllAssets(
            String location,
            AssetStatus status,
            String category,
            Pageable pageable
    ) {
        String loc = normalize(location);
        String cat = normalize(category);

        Page<Asset> page;
        if (loc != null) {
            page = assetRepository.findByLocationContainingIgnoreCase(loc, pageable);
        } else if (status != null) {
            page = assetRepository.findByStatus(status, pageable);
        } else if (cat != null) {
            page = assetRepository.findByCategoryIgnoreCase(cat, pageable);
        } else {
            page = assetRepository.findAll(pageable);
        }

        return page.map(AssetResponseDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public AssetResponseDTO getAssetBySerialNumber(String serialNumber) {
        return AssetResponseDTO.fromEntity(findAssetOrThrow(serialNumber));
    }

    @Transactional
    public AssetResponseDTO updateAsset(String serialNumber, AssetRequestDTO request) {
        Asset asset = findAssetOrThrow(serialNumber);
        String newSerialNumber = request.serialNumber().trim();

        if (!asset.getSerialNumber().equals(newSerialNumber)
                && assetRepository.existsBySerialNumber(newSerialNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another asset with serial number '" + newSerialNumber + "' already exists"
            );
        }

        asset.setSerialNumber(newSerialNumber);
        asset.setName(request.name().trim());
        asset.setCategory(request.category().trim());
        asset.setLocation(request.location().trim());
        if (request.status() != null) {
            asset.setStatus(request.status());
        }
        asset.setInstallationDate(request.installationDate());

        return AssetResponseDTO.fromEntity(assetRepository.save(asset));
    }

    @Transactional
    public AssetResponseDTO decommissionAsset(String serialNumber) {
        Asset asset = findAssetOrThrow(serialNumber);
        asset.setStatus(AssetStatus.DECOMMISSIONED);
        return AssetResponseDTO.fromEntity(assetRepository.save(asset));
    }

    private Asset findAssetOrThrow(String serialNumber) {
        return assetRepository.findBySerialNumber(serialNumber.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Asset not found with serial number: " + serialNumber
                ));
    }

    private String normalize(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
