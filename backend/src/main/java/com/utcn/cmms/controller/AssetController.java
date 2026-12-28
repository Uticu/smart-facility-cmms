package com.utcn.cmms.controller;

import com.utcn.cmms.dto.AssetRequestDTO;
import com.utcn.cmms.dto.AssetResponseDTO;
import com.utcn.cmms.enums.AssetStatus;
import com.utcn.cmms.service.AssetService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/assets")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<AssetResponseDTO> createAsset(@Valid @RequestBody AssetRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assetService.createAsset(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CLIENT', 'TECHNICIAN', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<Page<AssetResponseDTO>> getAllAssets(
            @RequestParam(required = false) String location,
            @RequestParam(required = false) AssetStatus status,
            @RequestParam(required = false) String category,
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(assetService.getAllAssets(location, status, category, pageable));
    }

    @GetMapping("/{serialNumber}")
    @PreAuthorize("hasAnyRole('CLIENT', 'TECHNICIAN', 'DISPATCHER', 'ADMIN')")
    public ResponseEntity<AssetResponseDTO> getAssetBySerialNumber(@PathVariable String serialNumber) {
        return ResponseEntity.ok(assetService.getAssetBySerialNumber(serialNumber));
    }

    @PutMapping("/{serialNumber}")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<AssetResponseDTO> updateAsset(
            @PathVariable String serialNumber,
            @Valid @RequestBody AssetRequestDTO request
    ) {
        return ResponseEntity.ok(assetService.updateAsset(serialNumber, request));
    }

    @DeleteMapping("/{serialNumber}")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public ResponseEntity<AssetResponseDTO> decommissionAsset(@PathVariable String serialNumber) {
        return ResponseEntity.ok(assetService.decommissionAsset(serialNumber));
    }
}
