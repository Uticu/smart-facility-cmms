package com.utcn.cmms.dto;

import java.util.List;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        Integer userId,
        String username,
        List<String> roles
) {}