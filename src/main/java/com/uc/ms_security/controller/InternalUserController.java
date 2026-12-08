package com.uc.ms_security.controller;

import com.uc.ms_security.dto.user.InternalUserLookupRequestDTO;
import com.uc.ms_security.dto.user.InternalUserLookupResponseDTO;
import com.uc.ms_security.dto.user.InternalChatUserResponseDTO;
import com.uc.ms_security.dto.user.InternalUserIdsLookupRequestDTO;
import com.uc.ms_security.service.InternalUserLookupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final InternalUserLookupService internalUserLookupService;

    @PostMapping("/lookup-by-email")
    public InternalUserLookupResponseDTO lookupByEmail(
            @Valid @RequestBody InternalUserLookupRequestDTO request) {
        return internalUserLookupService.lookupByEmail(request.getEmail());
    }

    @PostMapping("/lookup-by-ids")
    public List<InternalChatUserResponseDTO> lookupByIds(
            @Valid @RequestBody InternalUserIdsLookupRequestDTO request) {
        return internalUserLookupService.lookupChatUsersByIds(
                request.userIds()
        );
    }
}
