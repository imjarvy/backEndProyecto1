package com.uc.ms_security.service;

import com.uc.ms_security.dto.user.InternalUserLookupResponseDTO;
import com.uc.ms_security.dto.user.ProfileType;
import com.uc.ms_security.entity.User;
import com.uc.ms_security.entity.UserRole;
import com.uc.ms_security.exception.ApplicationException;
import com.uc.ms_security.exception.ErrorCase;
import com.uc.ms_security.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InternalUserLookupService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public InternalUserLookupResponseDTO lookupByEmail(String email) {
        String normalizedEmail = email.trim();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(this::recipientNotFound);

        ProfileType profileType = resolveChatProfileType(user);
        return new InternalUserLookupResponseDTO(user.getId(), profileType);
    }

    private ProfileType resolveChatProfileType(User user) {
        ProfileType resolvedType = null;
        for (UserRole userRole : user.getUserRoles()) {
            String roleName = userRole.getRole().getName();
            ProfileType currentType = "FAN".equalsIgnoreCase(roleName)
                    ? ProfileType.FAN
                    : "PLAYER".equalsIgnoreCase(roleName)
                            ? ProfileType.PLAYER
                            : null;

            if (currentType == null) {
                continue;
            }
            if (resolvedType != null && resolvedType != currentType) {
                throw recipientNotFound();
            }
            resolvedType = currentType;
        }

        if (resolvedType == null) {
            throw recipientNotFound();
        }
        return resolvedType;
    }

    private ApplicationException recipientNotFound() {
        return new ApplicationException(
                ErrorCase.NOT_FOUND,
                "Destinatario de chat no encontrado"
        );
    }
}
