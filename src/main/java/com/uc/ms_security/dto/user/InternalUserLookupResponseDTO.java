package com.uc.ms_security.dto.user;

public record InternalUserLookupResponseDTO(
        Long userId,
        ProfileType profileType,
        String name) {
}
