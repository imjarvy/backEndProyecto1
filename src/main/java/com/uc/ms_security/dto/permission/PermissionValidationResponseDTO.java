package com.uc.ms_security.dto.permission;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PermissionValidationResponseDTO(boolean allowed, Long userId) {
}
