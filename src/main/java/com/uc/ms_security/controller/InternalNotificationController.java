package com.uc.ms_security.controller;

import com.uc.ms_security.dto.notification.InternalMatchEventRequestDTO;
import com.uc.ms_security.service.InternalMatchNotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/notifications")
@RequiredArgsConstructor
public class InternalNotificationController {

    private final InternalMatchNotificationService internalMatchNotificationService;

    @PostMapping("/match-event")
    public ResponseEntity<Void> matchEvent(
            @Valid @RequestBody InternalMatchEventRequestDTO request) {
        internalMatchNotificationService.processMatchEvent(request);
        return ResponseEntity.accepted().build();
    }
}
