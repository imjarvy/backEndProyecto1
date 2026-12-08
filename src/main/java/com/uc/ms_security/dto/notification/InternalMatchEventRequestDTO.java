package com.uc.ms_security.dto.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
public class InternalMatchEventRequestDTO {

    @NotBlank
    private String eventType;

    @NotNull
    private Long matchId;

    @NotNull
    private List<Long> recipientUserIds;

    private Map<String, Object> context;
}
